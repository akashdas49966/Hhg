package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.sqrt

object DatasetParser {

    fun parseCsv(content: String, datasetName: String): Dataset {
        val cleaned = content.removePrefix("\uFEFF")
        val records = parseCsvRecords(cleaned)
        require(records.isNotEmpty()) { "CSV file is empty" }

        val rawHeaders = records.first()
        val usedHeaders = mutableSetOf<String>()
        val columns = rawHeaders.mapIndexed { index, raw ->
            val base = raw.trim().ifEmpty { "Column_${index + 1}" }
            var candidate = base
            var suffix = 2
            while (!usedHeaders.add(candidate)) {
                candidate = "${base}_$suffix"
                suffix++
            }
            candidate
        }

        val rows = records.drop(1)
            .filter { row -> row.any { it.isNotBlank() } }
            .map { row ->
                val map = LinkedHashMap<String, String?>(columns.size)
                columns.forEachIndexed { idx, col ->
                    val cell = row.getOrNull(idx)?.trim()
                    map[col] = if (cell.isNullOrEmpty()) null else cell
                }
                map
            }

        require(rows.isNotEmpty()) { "CSV contains headers but no data rows" }
        return buildDataset(
            name = datasetName,
            subtitle = "Imported CSV · ${rows.size} rows · ${columns.size} columns",
            columns = columns,
            rows = rows,
            isSample = false
        )
    }

    fun parseJson(content: String, datasetName: String): Dataset {
        val trimmed = content.trim().removePrefix("\uFEFF")
        val array = when {
            trimmed.startsWith("[") -> JSONArray(trimmed)
            trimmed.startsWith("{") -> {
                val root = JSONObject(trimmed)
                val rowsKey = listOf("rows", "data", "records", "items").firstOrNull { root.has(it) && root.optJSONArray(it) != null }
                if (rowsKey != null) root.getJSONArray(rowsKey) else JSONArray().put(root)
            }
            else -> throw IllegalArgumentException("JSON must be an array of objects or contain a rows/data array")
        }

        require(array.length() > 0) { "JSON dataset contains no records" }

        val columnSet = linkedSetOf<String>()
        val rawObjects = mutableListOf<JSONObject>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            rawObjects.add(obj)
            val keys = obj.keys()
            while (keys.hasNext()) {
                columnSet.add(keys.next())
            }
        }

        require(rawObjects.isNotEmpty() && columnSet.isNotEmpty()) { "No valid JSON objects found" }
        val columns = columnSet.toList()
        val rows = rawObjects.map { obj ->
            val map = LinkedHashMap<String, String?>(columns.size)
            for (col in columns) {
                if (!obj.has(col) || obj.isNull(col)) {
                    map[col] = null
                } else {
                    val v = obj.opt(col)?.toString()?.trim()
                    map[col] = if (v.isNullOrEmpty()) null else v
                }
            }
            map
        }

        return buildDataset(
            name = datasetName,
            subtitle = "Imported JSON · ${rows.size} rows · ${columns.size} columns",
            columns = columns,
            rows = rows,
            isSample = false
        )
    }

    fun buildDataset(
        name: String,
        subtitle: String,
        columns: List<String>,
        rows: List<Map<String, String?>>,
        isSample: Boolean = false
    ): Dataset {
        val numericColumns = mutableListOf<String>()
        val categoricalColumns = mutableListOf<String>()

        for (col in columns) {
            val nonNullValues = rows.mapNotNull { it[col] }
            if (nonNullValues.isNotEmpty()) {
                val numericMatches = nonNullValues.count { parseNumber(it) != null }
                if (numericMatches >= (nonNullValues.size * 0.8)) {
                    numericColumns.add(col)
                } else {
                    categoricalColumns.add(col)
                }
            } else {
                categoricalColumns.add(col)
            }
        }

        return Dataset(
            name = name,
            subtitle = subtitle,
            columns = columns,
            rows = rows,
            numericColumns = numericColumns,
            categoricalColumns = categoricalColumns,
            isSample = isSample
        )
    }

    fun computeSummary(dataset: Dataset): DatasetSummary {
        val rowCount = dataset.rows.size
        val colCount = dataset.columns.size
        val totalCells = rowCount * colCount
        var missingCells = 0
        for (row in dataset.rows) {
            for (col in dataset.columns) {
                if (row[col].isNullOrBlank()) missingCells++
            }
        }
        val qualityScore = if (totalCells == 0) 100 else (((totalCells - missingCells) * 100.0) / totalCells).toInt().coerceIn(0, 100)

        val numericStats = dataset.numericColumns.mapNotNull { col ->
            val values = dataset.rows.mapNotNull { parseNumber(it[col]) }
            if (values.isEmpty()) return@mapNotNull null
            val sorted = values.sorted()
            val n = sorted.size
            val mean = sorted.sum() / n
            val median = if (n % 2 == 1) sorted[n / 2] else (sorted[n / 2 - 1] + sorted[n / 2]) / 2.0
            val variance = if (n > 1) sorted.sumOf { (it - mean) * (it - mean) } / (n - 1) else 0.0
            ColumnStats(
                column = col,
                count = n,
                missing = rowCount - n,
                mean = mean,
                median = median,
                stdDev = sqrt(variance),
                min = sorted.first(),
                max = sorted.last()
            )
        }

        val preferredMetric = dataset.numericColumns.firstOrNull {
            it.equals("Revenue", ignoreCase = true) ||
                it.equals("Sales", ignoreCase = true) ||
                it.equals("Amount", ignoreCase = true) ||
                it.equals("Total", ignoreCase = true)
        } ?: dataset.numericColumns.firstOrNull()

        val primaryStat = numericStats.firstOrNull { it.column == preferredMetric }
        val primaryTotal = if (preferredMetric != null) {
            dataset.rows.mapNotNull { parseNumber(it[preferredMetric]) }.sum()
        } else 0.0

        return DatasetSummary(
            rowCount = rowCount,
            columnCount = colCount,
            qualityScore = qualityScore,
            totalCells = totalCells,
            missingCells = missingCells,
            primaryMetricColumn = preferredMetric,
            primaryMetricTotal = primaryTotal,
            primaryMetricAverage = primaryStat?.mean ?: 0.0,
            numericStats = numericStats
        )
    }

    fun aggregateBy(
        dataset: Dataset,
        groupColumn: String,
        metricColumn: String?
    ): List<GroupAggregate> {
        if (dataset.rows.isEmpty()) return emptyList()

        val grouped = LinkedHashMap<String, Pair<Double, Int>>()
        for (row in dataset.rows) {
            val key = row[groupColumn]?.takeIf { it.isNotBlank() } ?: "(Missing)"
            val increment = if (metricColumn != null) parseNumber(row[metricColumn]) ?: 0.0 else 1.0
            val prev = grouped[key] ?: (0.0 to 0)
            grouped[key] = (prev.first + increment) to (prev.second + 1)
        }

        val grandTotal = grouped.values.sumOf { it.first }.takeIf { it > 0.0 } ?: 1.0
        return grouped.entries
            .map { (label, pair) ->
                GroupAggregate(
                    label = label,
                    value = pair.first,
                    count = pair.second,
                    sharePercent = (pair.first * 100.0) / grandTotal
                )
            }
            .sortedByDescending { it.value }
    }

    fun parseNumber(raw: String?): Double? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim().replace(",", "").removePrefix("$")
        return cleaned.toDoubleOrNull()
    }

    private fun parseCsvRecords(input: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < input.length) {
            val c = input[i]
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < input.length && input[i + 1] == '"') {
                        field.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    field.append(c)
                }
            } else {
                when (c) {
                    '"' -> inQuotes = true
                    ',' -> {
                        currentRow.add(field.toString())
                        field.clear()
                    }
                    '\r' -> {
                        if (i + 1 < input.length && input[i + 1] == '\n') i++
                        currentRow.add(field.toString())
                        rows.add(currentRow.toList())
                        currentRow.clear()
                        field.clear()
                    }
                    '\n' -> {
                        currentRow.add(field.toString())
                        rows.add(currentRow.toList())
                        currentRow.clear()
                        field.clear()
                    }
                    else -> field.append(c)
                }
            }
            i++
        }
        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(field.toString())
            rows.add(currentRow.toList())
        }
        return rows
    }
}
