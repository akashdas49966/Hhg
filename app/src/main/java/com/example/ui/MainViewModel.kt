package com.example.ui

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Dataset
import com.example.data.DatasetParser
import com.example.data.DatasetSummary
import com.example.data.GroupAggregate
import com.example.data.ReportExporter
import com.example.data.SampleRetailDataset
import com.example.data.SortOrder
import com.example.data.SqlQueryEngine
import com.example.data.SqlResult
import com.example.data.ThemeMode
import com.example.data.ThemePreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ExportFormat(val extension: String, val mimeType: String) {
    HTML("html", "text/html"),
    CSV("csv", "text/csv"),
    JSON("json", "application/json")
}

data class ExplorerState(
    val searchInput: String = "",
    val debouncedQuery: String = "",
    val sortColumn: String? = null,
    val sortOrder: SortOrder = SortOrder.ASC,
    val page: Int = 0,
    val pageSize: Int = 25,
    val filteredRows: List<Map<String, String?>> = emptyList(),
    val pageRows: List<Map<String, String?>> = emptyList(),
    val totalPages: Int = 1,
    val startIndex: Int = 0,
    val endIndex: Int = 0
)

data class StudioUiState(
    val dataset: Dataset,
    val summary: DatasetSummary,
    val selectedGroupColumn: String?,
    val selectedMetricColumn: String?,
    val aggregates: List<GroupAggregate>,
    val explorer: ExplorerState,
    val isLoading: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

@OptIn(FlowPreview::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val themePrefs = ThemePreferences(application)

    val themeMode: StateFlow<ThemeMode> = themePrefs.themeMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ThemeMode.SYSTEM
    )

    private val initialDataset = SampleRetailDataset.create()
    private val initialSummary = DatasetParser.computeSummary(initialDataset)
    private val initialGroup = initialDataset.categoricalColumns.firstOrNull { it.equals("Region", true) }
        ?: initialDataset.categoricalColumns.firstOrNull()
    private val initialMetric = initialSummary.primaryMetricColumn

    private val _dataset = MutableStateFlow(initialDataset)
    private val _summary = MutableStateFlow(initialSummary)
    private val _selectedGroup = MutableStateFlow(initialGroup)
    private val _selectedMetric = MutableStateFlow(initialMetric)

    private val _searchInput = MutableStateFlow("")
    private val _debouncedQuery = MutableStateFlow("")
    private val _sortColumn = MutableStateFlow<String?>(null)
    private val _sortOrder = MutableStateFlow(SortOrder.ASC)
    private val _page = MutableStateFlow(0)

    private val _isLoading = MutableStateFlow(false)
    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _errorMessage = MutableStateFlow<String?>(null)

    private val _selectedRowForSheet = MutableStateFlow<Map<String, String?>?>(null)
    val selectedRowForSheet: StateFlow<Map<String, String?>?> = _selectedRowForSheet.asStateFlow()

    private val _sqlQuery = MutableStateFlow("SELECT Region, COUNT(*) AS Orders, SUM(Revenue) AS TotalRevenue FROM data GROUP BY Region ORDER BY TotalRevenue DESC")
    val sqlQuery: StateFlow<String> = _sqlQuery.asStateFlow()

    private val _sqlResult = MutableStateFlow<SqlResult?>(
        runCatching { SqlQueryEngine.execute(initialDataset, _sqlQuery.value) }.getOrNull()
    )
    val sqlResult: StateFlow<SqlResult?> = _sqlResult.asStateFlow()

    private val _sqlError = MutableStateFlow<String?>(null)
    val sqlError: StateFlow<String?> = _sqlError.asStateFlow()

    init {
        viewModelScope.launch {
            _searchInput
                .debounce(150)
                .collect { q ->
                    _debouncedQuery.value = q
                    _page.value = 0
                }
        }
    }

    private val explorerFlow = combine(
        _dataset,
        _searchInput,
        _debouncedQuery,
        _sortColumn,
        _sortOrder,
        _page
    ) { values ->
        val dataset = values[0] as Dataset
        val rawSearch = values[1] as String
        val query = (values[2] as String).trim().lowercase()
        val sortCol = values[3] as String?
        val sortOrd = values[4] as SortOrder
        val page = values[5] as Int
        buildExplorerState(dataset, rawSearch, query, sortCol, sortOrd, page)
    }

    private val aggregatesFlow = combine(_dataset, _selectedGroup, _selectedMetric) { dataset, group, metric ->
        if (group != null) DatasetParser.aggregateBy(dataset, group, metric) else emptyList()
    }

    val uiState: StateFlow<StudioUiState> = combine(
        _dataset,
        _summary,
        _selectedGroup,
        _selectedMetric,
        aggregatesFlow,
        explorerFlow,
        _isLoading,
        _statusMessage,
        _errorMessage
    ) { values ->
        StudioUiState(
            dataset = values[0] as Dataset,
            summary = values[1] as DatasetSummary,
            selectedGroupColumn = values[2] as String?,
            selectedMetricColumn = values[3] as String?,
            aggregates = @Suppress("UNCHECKED_CAST") (values[4] as List<GroupAggregate>),
            explorer = values[5] as ExplorerState,
            isLoading = values[6] as Boolean,
            statusMessage = values[7] as String?,
            errorMessage = values[8] as String?
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StudioUiState(
            dataset = initialDataset,
            summary = initialSummary,
            selectedGroupColumn = initialGroup,
            selectedMetricColumn = initialMetric,
            aggregates = if (initialGroup != null) DatasetParser.aggregateBy(initialDataset, initialGroup, initialMetric) else emptyList(),
            explorer = buildExplorerState(initialDataset, "", "", null, SortOrder.ASC, 0)
        )
    )

    fun toggleTheme(currentlyDark: Boolean) {
        viewModelScope.launch {
            themePrefs.setThemeMode(if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK)
        }
    }

    fun selectGroupColumn(column: String) {
        _selectedGroup.value = column
    }

    fun selectMetricColumn(column: String?) {
        _selectedMetric.value = column
    }

    fun updateSearch(query: String) {
        _searchInput.value = query
    }

    fun toggleSort(column: String) {
        if (_sortColumn.value == column) {
            _sortOrder.value = if (_sortOrder.value == SortOrder.ASC) SortOrder.DESC else SortOrder.ASC
        } else {
            _sortColumn.value = column
            _sortOrder.value = SortOrder.ASC
        }
        _page.value = 0
    }

    fun prevPage() {
        if (_page.value > 0) _page.value -= 1
    }

    fun nextPage() {
        val totalPages = uiState.value.explorer.totalPages
        if (_page.value < totalPages - 1) _page.value += 1
    }

    fun openRowSheet(row: Map<String, String?>) {
        _selectedRowForSheet.value = row
    }

    fun closeRowSheet() {
        _selectedRowForSheet.value = null
    }

    fun updateSqlQuery(query: String) {
        _sqlQuery.value = query
        _sqlError.value = null
    }

    fun runSqlQuery() {
        try {
            val result = SqlQueryEngine.execute(_dataset.value, _sqlQuery.value)
            _sqlResult.value = result
            _sqlError.value = null
        } catch (e: Exception) {
            _sqlError.value = e.localizedMessage ?: "Invalid SQL query"
        }
    }

    fun clearMessages() {
        _statusMessage.value = null
        _errorMessage.value = null
    }

    fun resetToSampleDataset() {
        applyDataset(SampleRetailDataset.create())
        _statusMessage.value = "Loaded Global_Retail_Sales_2026 sample"
    }

    fun importFromUri(uri: Uri) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                val parsed = withContext(Dispatchers.IO) {
                    val resolver = getApplication<Application>().contentResolver
                    val fileName = resolveFileName(uri) ?: "Imported_Dataset"
                    val rawText = resolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: throw IllegalStateException("Could not open selected file")
                    val cleanName = fileName.substringBeforeLast('.').ifBlank { "Imported_Dataset" }
                    val trimmed = rawText.trimStart()
                    if (fileName.endsWith(".json", ignoreCase = true) || trimmed.startsWith("[") || trimmed.startsWith("{")) {
                        DatasetParser.parseJson(rawText, cleanName)
                    } else {
                        DatasetParser.parseCsv(rawText, cleanName)
                    }
                }
                applyDataset(parsed)
                _statusMessage.value = "Imported ${parsed.name} (${parsed.rows.size} rows)"
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to import dataset"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun buildExportContent(format: ExportFormat, isDark: Boolean): String {
        val state = uiState.value
        val rowsToExport = state.explorer.filteredRows.ifEmpty { state.dataset.rows }
        return when (format) {
            ExportFormat.CSV -> ReportExporter.toCsv(state.dataset, rowsToExport)
            ExportFormat.JSON -> ReportExporter.toJson(state.dataset, rowsToExport)
            ExportFormat.HTML -> ReportExporter.toStandaloneHtml(
                dataset = state.dataset,
                summary = state.summary,
                groupColumn = state.selectedGroupColumn,
                metricColumn = state.selectedMetricColumn,
                darkDefault = isDark
            )
        }
    }

    fun writeExportToUri(uri: Uri, content: String, format: ExportFormat) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                        it.write(content)
                    } ?: throw IllegalStateException("Unable to write to destination")
                }
                _statusMessage.value = "Exported ${format.name} report successfully"
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Export failed"
            }
        }
    }

    fun suggestedExportFileName(format: ExportFormat): String {
        val safeBase = uiState.value.dataset.name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return "${safeBase}_report.${format.extension}"
    }

    private fun applyDataset(dataset: Dataset) {
        val summary = DatasetParser.computeSummary(dataset)
        _dataset.value = dataset
        _summary.value = summary
        _selectedGroup.value = dataset.categoricalColumns.firstOrNull {
            !it.contains("id", ignoreCase = true) && !it.contains("date", ignoreCase = true)
        } ?: dataset.categoricalColumns.firstOrNull()
        _selectedMetric.value = summary.primaryMetricColumn
        _searchInput.value = ""
        _debouncedQuery.value = ""
        _sortColumn.value = null
        _sortOrder.value = SortOrder.ASC
        _page.value = 0
        val defaultGroup = dataset.categoricalColumns.firstOrNull()
        val defaultMetric = summary.primaryMetricColumn
        val defaultQuery = if (defaultGroup != null && defaultMetric != null) {
            "SELECT $defaultGroup, COUNT(*) AS Rows, SUM($defaultMetric) AS Total FROM data GROUP BY $defaultGroup ORDER BY Total DESC"
        } else {
            "SELECT * FROM data LIMIT 25"
        }
        _sqlQuery.value = defaultQuery
        _sqlResult.value = runCatching { SqlQueryEngine.execute(dataset, defaultQuery) }.getOrNull()
        _sqlError.value = null
    }

    private fun buildExplorerState(
        dataset: Dataset,
        rawSearch: String,
        query: String,
        sortCol: String?,
        sortOrd: SortOrder,
        requestedPage: Int
    ): ExplorerState {
        val filtered = if (query.isEmpty()) {
            dataset.rows
        } else {
            dataset.rows.filter { row ->
                dataset.columns.any { col ->
                    row[col]?.lowercase()?.contains(query) == true
                }
            }
        }

        val sorted = if (sortCol != null) {
            val isNumericCol = sortCol in dataset.numericColumns
            val comparator = Comparator<Map<String, String?>> { a, b ->
                val va = a[sortCol]
                val vb = b[sortCol]
                if (va == null && vb == null) return@Comparator 0
                if (va == null) return@Comparator 1
                if (vb == null) return@Comparator -1
                val cmp = if (isNumericCol) {
                    val na = DatasetParser.parseNumber(va)
                    val nb = DatasetParser.parseNumber(vb)
                    if (na != null && nb != null) na.compareTo(nb) else va.compareTo(vb, ignoreCase = true)
                } else {
                    va.compareTo(vb, ignoreCase = true)
                }
                if (sortOrd == SortOrder.ASC) cmp else -cmp
            }
            filtered.sortedWith(comparator)
        } else {
            filtered
        }

        val pageSize = 25
        val totalPages = ((sorted.size + pageSize - 1) / pageSize).coerceAtLeast(1)
        val clampedPage = requestedPage.coerceIn(0, totalPages - 1)
        val start = clampedPage * pageSize
        val end = (start + pageSize).coerceAtMost(sorted.size)
        val slice = if (sorted.isEmpty()) emptyList() else sorted.subList(start, end)

        return ExplorerState(
            searchInput = rawSearch,
            debouncedQuery = query,
            sortColumn = sortCol,
            sortOrder = sortOrd,
            page = clampedPage,
            pageSize = pageSize,
            filteredRows = sorted,
            pageRows = slice,
            totalPages = totalPages,
            startIndex = if (sorted.isEmpty()) 0 else start + 1,
            endIndex = end
        )
    }

    private fun resolveFileName(uri: Uri): String? {
        val cursor = getApplication<Application>().contentResolver.query(uri, null, null, null, null)
        cursor?.use {
            val nameIdx = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIdx >= 0 && it.moveToFirst()) {
                return it.getString(nameIdx)
            }
        }
        return uri.lastPathSegment
    }
}
