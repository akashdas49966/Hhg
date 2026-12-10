package com.example.data

import java.util.Locale

data class SqlResult(
    val columns: List<String>,
    val rows: List<Map<String, String?>>,
    val numericColumns: Set<String>
)

object SqlQueryEngine {

    private data class SelectExpr(
        val raw: String,
        val func: String?, // null, COUNT, SUM, AVG, MIN, MAX
        val arg: String,   // column name or *
        val alias: String
    )

    private data class Condition(
        val col: String,
        val op: String,
        val value: String
    )

    fun execute(dataset: Dataset, rawSql: String): SqlResult {
        val sql = rawSql.trim().trimEnd(';').replace(Regex("\\s+"), " ")
        require(sql.isNotBlank()) { "Enter a SQL SELECT query" }

        val match = Regex(
            "^SELECT\\s+(.+?)\\s+FROM\\s+\\S+(?:\\s+WHERE\\s+(.+?))?(?:\\s+GROUP\\s+BY\\s+(.+?))?(?:\\s+ORDER\\s+BY\\s+(.+?))?(?:\\s+LIMIT\\s+(\\d+))?$",
            RegexOption.IGNORE_CASE
        ).matchEntire(sql)
            ?: throw IllegalArgumentException("Supported syntax: SELECT ... FROM data [WHERE ...] [GROUP BY ...] [ORDER BY ...] [LIMIT n]")

        val selectClause = match.groupValues[1].trim()
        val whereClause = match.groupValues[2].trim().ifEmpty { null }
        val groupByClause = match.groupValues[3].trim().ifEmpty { null }
        val orderByClause = match.groupValues[4].trim().ifEmpty { null }
        val limitVal = match.groupValues[5].trim().toIntOrNull()

        val selectExprs = parseSelect(selectClause, dataset)
        val conditions = whereClause?.let { parseWhere(it, dataset) } ?: emptyList()

        val filteredRows = if (conditions.isEmpty()) {
            dataset.rows
        } else {
            dataset.rows.filter { row -> conditions.all { cond -> matches(row, cond) } }
        }

        val hasAggregates = selectExprs.any { it.func != null }
        val groupCols = groupByClause?.split(',')?.map { resolveColumn(it.trim(), dataset.columns) } ?: emptyList()

        val outputRows: List<Map<String, String?>> = if (hasAggregates || groupCols.isNotEmpty()) {
            val groups = if (groupCols.isEmpty()) {
                listOf(emptyList<String>() to filteredRows)
            } else {
                filteredRows.groupBy { row -> groupCols.map { col -> row[col] ?: "" } }.entries.map { it.key to it.value }
            }

            groups.map { (_, groupRows) ->
                val out = LinkedHashMap<String, String?>(selectExprs.size)
                for (expr in selectExprs) {
                    out[expr.alias] = evaluateAggregate(expr, groupRows)
                }
                out
            }
        } else {
            filteredRows.map { row ->
                val out = LinkedHashMap<String, String?>(selectExprs.size)
                for (expr in selectExprs) {
                    out[expr.alias] = row[expr.arg]
                }
                out
            }
        }

        val outCols = selectExprs.map { it.alias }
        val numericOutCols = selectExprs.filter { expr ->
            expr.func != null || expr.arg in dataset.numericColumns
        }.map { it.alias }.toSet()

        val ordered = if (orderByClause != null) {
            val parts = orderByClause.split(Regex("\\s+"))
            val orderCol = resolveColumn(parts[0].trim(), outCols)
            val desc = parts.getOrNull(1)?.equals("DESC", ignoreCase = true) == true
            val isNum = orderCol in numericOutCols
            val cmp = Comparator<Map<String, String?>> { a, b ->
                val va = a[orderCol]
                val vb = b[orderCol]
                if (va == null && vb == null) return@Comparator 0
                if (va == null) return@Comparator 1
                if (vb == null) return@Comparator -1
                val c = if (isNum) {
                    val na = DatasetParser.parseNumber(va)
                    val nb = DatasetParser.parseNumber(vb)
                    if (na != null && nb != null) na.compareTo(nb) else va.compareTo(vb, true)
                } else {
                    va.compareTo(vb, true)
                }
                if (desc) -c else c
            }
            outputRows.sortedWith(cmp)
        } else {
            outputRows
        }

        val limited = if (limitVal != null) ordered.take(limitVal) else ordered
        return SqlResult(columns = outCols, rows = limited, numericColumns = numericOutCols)
    }

    private fun parseSelect(clause: String, dataset: Dataset): List<SelectExpr> {
        if (clause == "*") {
            return dataset.columns.map { col -> SelectExpr(col, null, col, col) }
        }
        return clause.split(',').map { token ->
            val trimmed = token.trim()
            val aliasParts = Regex("^(.+?)\\s+AS\\s+([A-Za-z0-9_]+)$", RegexOption.IGNORE_CASE).matchEntire(trimmed)
            val core = aliasParts?.groupValues?.get(1)?.trim() ?: trimmed
            val explicitAlias = aliasParts?.groupValues?.get(2)?.trim()

            val aggMatch = Regex("^(COUNT|SUM|AVG|MIN|MAX)\\(\\s*([^)]+?)\\s*\\)$", RegexOption.IGNORE_CASE).matchEntire(core)
            if (aggMatch != null) {
                val func = aggMatch.groupValues[1].uppercase(Locale.US)
                val rawArg = aggMatch.groupValues[2].trim()
                val arg = if (rawArg == "*") "*" else resolveColumn(rawArg, dataset.columns)
                val alias = explicitAlias ?: "${func}_$arg".replace("*", "ALL")
                SelectExpr(trimmed, func, arg, alias)
            } else {
                val col = resolveColumn(core, dataset.columns)
                SelectExpr(trimmed, null, col, explicitAlias ?: col)
            }
        }
    }

    private fun parseWhere(clause: String, dataset: Dataset): List<Condition> {
        return clause.split(Regex("\\s+AND\\s+", RegexOption.IGNORE_CASE)).map { part ->
            val m = Regex("^([A-Za-z0-9_]+)\\s*(!=|>=|<=|=|>|<|LIKE)\\s*(.+)$", RegexOption.IGNORE_CASE).matchEntire(part.trim())
                ?: throw IllegalArgumentException("Invalid WHERE condition: $part")
            val col = resolveColumn(m.groupValues[1].trim(), dataset.columns)
            val op = m.groupValues[2].uppercase(Locale.US)
            val rawVal = m.groupValues[3].trim().trim('\'', '"')
            Condition(col, op, rawVal)
        }
    }

    private fun matches(row: Map<String, String?>, cond: Condition): Boolean {
        val raw = row[cond.col] ?: return false
        val numCell = DatasetParser.parseNumber(raw)
        val numTarget = DatasetParser.parseNumber(cond.value)
        return when (cond.op) {
            "=" -> if (numCell != null && numTarget != null) numCell == numTarget else raw.equals(cond.value, true)
            "!=" -> if (numCell != null && numTarget != null) numCell != numTarget else !raw.equals(cond.value, true)
            ">" -> numCell != null && numTarget != null && numCell > numTarget
            ">=" -> numCell != null && numTarget != null && numCell >= numTarget
            "<" -> numCell != null && numTarget != null && numCell < numTarget
            "<=" -> numCell != null && numTarget != null && numCell <= numTarget
            "LIKE" -> {
                val needle = cond.value.trim('%')
                raw.contains(needle, ignoreCase = true)
            }
            else -> false
        }
    }

    private fun evaluateAggregate(expr: SelectExpr, rows: List<Map<String, String?>>): String? {
        if (expr.func == null) return rows.firstOrNull()?.get(expr.arg)
        if (expr.func == "COUNT") {
            val count = if (expr.arg == "*") rows.size else rows.count { !it[expr.arg].isNullOrBlank() }
            return count.toString()
        }
        val nums = rows.mapNotNull { DatasetParser.parseNumber(it[expr.arg]) }
        if (nums.isEmpty()) return null
        val res = when (expr.func) {
            "SUM" -> nums.sum()
            "AVG" -> nums.sum() / nums.size
            "MIN" -> nums.min()
            "MAX" -> nums.max()
            else -> 0.0
        }
        return if (res % 1.0 == 0.0) res.toLong().toString() else String.format(Locale.US, "%.2f", res)
    }

    private fun resolveColumn(input: String, columns: List<String>): String {
        return columns.firstOrNull { it.equals(input, ignoreCase = true) }
            ?: throw IllegalArgumentException("Unknown column: $input")
    }
}
