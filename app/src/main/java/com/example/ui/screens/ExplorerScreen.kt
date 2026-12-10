package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.SortOrder
import com.example.data.SqlResult
import com.example.ui.StudioUiState
import com.example.ui.theme.JetBrainsMonoFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExplorerScreen(
    state: StudioUiState,
    selectedRow: Map<String, String?>?,
    sqlQuery: String,
    sqlResult: SqlResult?,
    sqlError: String?,
    onSearchChange: (String) -> Unit,
    onSortColumn: (String) -> Unit,
    onPrevPage: () -> Unit,
    onNextPage: () -> Unit,
    onRowClick: (Map<String, String?>) -> Unit,
    onDismissRowSheet: () -> Unit,
    onSqlQueryChange: (String) -> Unit,
    onRunSql: () -> Unit,
    modifier: Modifier = Modifier
) {
    var mode by rememberSaveable { mutableIntStateOf(0) } // 0 = Table, 1 = SQL

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = mode == 0,
                    onClick = { mode = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = { Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("explorer_mode_table")
                ) {
                    Text("Dataset Table")
                }
                SegmentedButton(
                    selected = mode == 1,
                    onClick = { mode = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = { Icon(Icons.Rounded.Terminal, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("explorer_mode_sql")
                ) {
                    Text("SQL Query")
                }
            }

            if (mode == 0) {
                TableExplorerContent(
                    state = state,
                    onSearchChange = onSearchChange,
                    onSortColumn = onSortColumn,
                    onPrevPage = onPrevPage,
                    onNextPage = onNextPage,
                    onRowClick = onRowClick,
                    modifier = Modifier.weight(1f)
                )
            } else {
                SqlExplorerContent(
                    sqlQuery = sqlQuery,
                    sqlResult = sqlResult,
                    sqlError = sqlError,
                    onSqlQueryChange = onSqlQueryChange,
                    onRunSql = onRunSql,
                    onRowClick = onRowClick,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (selectedRow != null) {
        ModalBottomSheet(onDismissRequest = onDismissRowSheet) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Record Inspector",
                    style = MaterialTheme.typography.titleLarge
                )
                HorizontalDivider()
                selectedRow.entries.forEach { (col, value) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = col,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = value ?: "(Missing)",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TableExplorerContent(
    state: StudioUiState,
    onSearchChange: (String) -> Unit,
    onSortColumn: (String) -> Unit,
    onPrevPage: () -> Unit,
    onNextPage: () -> Unit,
    onRowClick: (Map<String, String?>) -> Unit,
    modifier: Modifier = Modifier
) {
    val dataset = state.dataset
    val explorer = state.explorer
    val horizontalScroll = rememberScrollState()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = explorer.searchInput,
            onValueChange = onSearchChange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("explorer_search_input"),
            placeholder = { Text(stringResource(R.string.search_hint)) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (explorer.searchInput.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "Clear filter")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Sort:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 4.dp)
            )
            dataset.columns.forEach { col ->
                val isSorted = explorer.sortColumn == col
                FilterChip(
                    selected = isSorted,
                    onClick = { onSortColumn(col) },
                    label = { Text(col) },
                    trailingIcon = if (isSorted) {
                        {
                            Icon(
                                imageVector = if (explorer.sortOrder == SortOrder.ASC) {
                                    Icons.Rounded.ArrowUpward
                                } else {
                                    Icons.Rounded.ArrowDownward
                                },
                                contentDescription = if (explorer.sortOrder == SortOrder.ASC) "Ascending" else "Descending",
                                modifier = Modifier.height(14.dp)
                            )
                        }
                    } else null,
                    modifier = Modifier.testTag("sort_chip_$col")
                )
            }
        }

        DataTableCard(
            columns = dataset.columns,
            numericColumns = dataset.numericColumns.toSet(),
            rows = explorer.pageRows,
            sortColumn = explorer.sortColumn,
            sortOrder = explorer.sortOrder,
            emptyText = stringResource(R.string.no_matching_rows),
            horizontalScroll = horizontalScroll,
            onHeaderClick = onSortColumn,
            onRowClick = onRowClick,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Showing ${explorer.startIndex}–${explorer.endIndex} of ${explorer.filteredRows.size} (${explorer.page + 1}/${explorer.totalPages})",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onPrevPage,
                    enabled = explorer.page > 0,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("explorer_prev_page")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous page")
                    Text("Prev")
                }
                OutlinedButton(
                    onClick = onNextPage,
                    enabled = explorer.page < explorer.totalPages - 1,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("explorer_next_page")
                ) {
                    Text("Next")
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next page")
                }
            }
        }
    }
}

@Composable
private fun SqlExplorerContent(
    sqlQuery: String,
    sqlResult: SqlResult?,
    sqlError: String?,
    onSqlQueryChange: (String) -> Unit,
    onRunSql: () -> Unit,
    onRowClick: (Map<String, String?>) -> Unit,
    modifier: Modifier = Modifier
) {
    val horizontalScroll = rememberScrollState()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = sqlQuery,
            onValueChange = onSqlQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("sql_query_input"),
            label = { Text("Offline SQL Query (table: data)") },
            textStyle = TextStyle(fontFamily = JetBrainsMonoFamily, fontSize = 13.sp),
            minLines = 2,
            maxLines = 4,
            shape = RoundedCornerShape(12.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = sqlError ?: "${sqlResult?.rows?.size ?: 0} rows returned",
                style = MaterialTheme.typography.bodySmall,
                color = if (sqlError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = onRunSql,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("sql_run_button")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(4.dp))
                Text("Run SQL")
            }
        }

        DataTableCard(
            columns = sqlResult?.columns ?: emptyList(),
            numericColumns = sqlResult?.numericColumns ?: emptySet(),
            rows = sqlResult?.rows ?: emptyList(),
            sortColumn = null,
            sortOrder = SortOrder.ASC,
            emptyText = "Run a SELECT query to view results",
            horizontalScroll = horizontalScroll,
            onHeaderClick = {},
            onRowClick = onRowClick,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )
    }
}

@Composable
private fun DataTableCard(
    columns: List<String>,
    numericColumns: Set<String>,
    rows: List<Map<String, String?>>,
    sortColumn: String?,
    sortOrder: SortOrder,
    emptyText: String,
    horizontalScroll: androidx.compose.foundation.ScrollState,
    onHeaderClick: (String) -> Unit,
    onRowClick: (Map<String, String?>) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        if (rows.isEmpty() || columns.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = emptyText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        .horizontalScroll(horizontalScroll)
                ) {
                    columns.forEach { col ->
                        val isNum = col in numericColumns
                        val isSorted = sortColumn == col
                        Box(
                            modifier = Modifier
                                .width(columnWidth(col))
                                .heightIn(min = 48.dp)
                                .clickable { onHeaderClick(col) }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            contentAlignment = if (isNum) Alignment.CenterEnd else Alignment.CenterStart
                        ) {
                            Text(
                                text = if (isSorted) {
                                    "$col ${if (sortOrder == SortOrder.ASC) "▲" else "▼"}"
                                } else col,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isSorted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    itemsIndexed(rows) { idx, row ->
                        val rowBg = if (idx % 2 == 1) {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(rowBg)
                                .horizontalScroll(horizontalScroll)
                                .clickable { onRowClick(row) }
                        ) {
                            columns.forEach { col ->
                                val isNum = col in numericColumns
                                val value = row[col] ?: "—"
                                Box(
                                    modifier = Modifier
                                        .width(columnWidth(col))
                                        .heightIn(min = 48.dp)
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    contentAlignment = if (isNum) Alignment.CenterEnd else Alignment.CenterStart
                                ) {
                                    Text(
                                        text = value,
                                        fontFamily = if (isNum) JetBrainsMonoFamily else MaterialTheme.typography.bodyMedium.fontFamily,
                                        fontSize = 13.sp,
                                        color = if (row[col] == null) {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        textAlign = if (isNum) TextAlign.End else TextAlign.Start,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    }
                }
            }
        }
    }
}

private fun columnWidth(col: String) = when {
    col.equals("Product", true) -> 170.dp
    col.contains("Date", true) || col.contains("Region", true) || col.contains("Category", true) -> 124.dp
    col.contains("ID", true) || col.contains("Segment", true) -> 108.dp
    else -> 114.dp
}
