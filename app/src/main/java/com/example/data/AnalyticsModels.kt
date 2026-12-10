package com.example.data

enum class SortOrder {
    ASC,
    DESC
}

data class Dataset(
    val name: String,
    val subtitle: String,
    val columns: List<String>,
    val rows: List<Map<String, String?>>,
    val numericColumns: List<String>,
    val categoricalColumns: List<String>,
    val isSample: Boolean = false
)

data class ColumnStats(
    val column: String,
    val count: Int,
    val missing: Int,
    val mean: Double,
    val median: Double,
    val stdDev: Double,
    val min: Double,
    val max: Double
)

data class GroupAggregate(
    val label: String,
    val value: Double,
    val count: Int,
    val sharePercent: Double
)

data class DatasetSummary(
    val rowCount: Int,
    val columnCount: Int,
    val qualityScore: Int,
    val totalCells: Int,
    val missingCells: Int,
    val primaryMetricColumn: String?,
    val primaryMetricTotal: Double,
    val primaryMetricAverage: Double,
    val numericStats: List<ColumnStats>
)

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}
