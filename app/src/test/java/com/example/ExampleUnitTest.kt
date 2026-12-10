package com.example

import com.example.data.DatasetParser
import com.example.data.ReportExporter
import com.example.data.SampleRetailDataset
import com.example.data.SqlQueryEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun sampleDataset_matchesExpectedAggregatesAndStats() {
        val dataset = SampleRetailDataset.create()
        val summary = DatasetParser.computeSummary(dataset)

        assertEquals(60, summary.rowCount)
        assertEquals(11, summary.columnCount)
        assertEquals(99, summary.qualityScore)
        assertEquals(2, summary.missingCells)
        assertEquals("Revenue", summary.primaryMetricColumn)
        assertEquals(295326.0, summary.primaryMetricTotal, 0.01)
        assertEquals(4922.1, summary.primaryMetricAverage, 0.01)

        val revenueStats = summary.numericStats.first { it.column == "Revenue" }
        assertEquals(60, revenueStats.count)
        assertEquals(1425.0, revenueStats.min, 0.01)
        assertEquals(16120.0, revenueStats.max, 0.01)

        val ratingStats = summary.numericStats.first { it.column == "Rating" }
        assertEquals(58, ratingStats.count)
        assertEquals(2, ratingStats.missing)
    }

    @Test
    fun chartAggregation_sumsAndComputesSharesCorrectly() {
        val dataset = SampleRetailDataset.create()
        val byRegion = DatasetParser.aggregateBy(dataset, "Region", "Revenue")
        val map = byRegion.associate { it.label to it.value }

        assertEquals(5, byRegion.size)
        assertEquals(153385.0, map["Dhaka"] ?: 0.0, 0.01)
        assertEquals(68429.0, map["Chattogram"] ?: 0.0, 0.01)
        assertEquals(29687.0, map["Sylhet"] ?: 0.0, 0.01)
        assertEquals(23835.0, map["Rajshahi"] ?: 0.0, 0.01)
        assertEquals(19990.0, map["Khulna"] ?: 0.0, 0.01)
        assertEquals(100.0, byRegion.sumOf { it.sharePercent }, 0.01)
    }

    @Test
    fun csvParser_handlesQuotedCommasAndEscapedQuotes() {
        val csv = "Order,Note,Amount\n\"A-1\",\"Hello, \"\"World\"\"\",120.50\n\"A-2\",\"Plain\",79.50"

        val ds = DatasetParser.parseCsv(csv, "Test")
        assertEquals(2, ds.rows.size)
        assertEquals("Hello, \"World\"", ds.rows[0]["Note"])
        assertEquals(listOf("Amount"), ds.numericColumns)
        val summary = DatasetParser.computeSummary(ds)
        assertEquals(200.0, summary.primaryMetricTotal, 0.01)
    }

    @Test
    fun jsonExport_producesValidEscapedJsonArray() {
        val csv = "Item,Qty,Price\n\"Widget, X\",3,12.5"
        val ds = DatasetParser.parseCsv(csv, "JsonExportTest")
        val json = ReportExporter.toJson(ds)

        assertTrue(json.trimStart().startsWith("["))
        assertTrue(json.trimEnd().endsWith("]"))
        assertTrue(json.contains("\"Item\": \"Widget, X\""))
        assertTrue(json.contains("\"Qty\": 3"))
        assertTrue(json.contains("\"Price\": 12.5"))
    }

    @Test
    fun csvExport_escapesQuotesAndCommas() {
        val csv = "Name,Note\n\"Alpha\",\"One, \"\"Two\"\"\""
        val ds = DatasetParser.parseCsv(csv, "CsvExportTest")
        val exported = ReportExporter.toCsv(ds)

        assertTrue(exported.contains("\"One, \"\"Two\"\"\""))
    }

    @Test
    fun htmlExporter_escapesDangerousMarkupAndIncludesPagination() {
        val csv = "Title,Value\n\"<script>alert(1)</script>\",42"
        val ds = DatasetParser.parseCsv(csv, "XSS_Test")
        val summary = DatasetParser.computeSummary(ds)
        val html = ReportExporter.toStandaloneHtml(ds, summary, "Title", "Value")

        assertTrue(html.contains("&lt;script&gt;aler"))
        assertTrue(html.contains("\\u003cscript\\u003ealert(1)\\u003c/script\\u003e"))
        assertTrue(!html.contains("<script>alert(1)</script>"))
        assertTrue(html.contains("var pageSize = 25;"))
    }

    @Test
    fun sqlEngine_executesGroupByWhereAndLimitQueries() {
        val dataset = SampleRetailDataset.create()
        val result = SqlQueryEngine.execute(
            dataset,
            "SELECT Region, COUNT(*) AS Orders, SUM(Revenue) AS Total FROM data WHERE Segment = 'Enterprise' GROUP BY Region ORDER BY Total DESC LIMIT 3"
        )
        assertEquals(listOf("Region", "Orders", "Total"), result.columns)
        assertEquals(3, result.rows.size)
        assertEquals("Dhaka", result.rows.first()["Region"])
    }
}
