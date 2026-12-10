package com.example.data

import java.util.Locale
import kotlin.math.roundToInt

object ReportExporter {

    fun toCsv(dataset: Dataset, rows: List<Map<String, String?>> = dataset.rows): String {
        val sb = StringBuilder()
        sb.append(dataset.columns.joinToString(",") { csvCell(it) }).append('\n')
        for (row in rows) {
            sb.append(dataset.columns.joinToString(",") { col -> csvCell(row[col] ?: "") }).append('\n')
        }
        return sb.toString()
    }

    fun toJson(dataset: Dataset, rows: List<Map<String, String?>> = dataset.rows): String {
        val sb = StringBuilder("[\n")
        rows.forEachIndexed { rIdx, row ->
            sb.append("  {\n")
            dataset.columns.forEachIndexed { cIdx, col ->
                val raw = row[col]
                val num = DatasetParser.parseNumber(raw)
                val encodedVal = when {
                    raw == null -> "null"
                    col in dataset.numericColumns && num != null -> {
                        if (num % 1.0 == 0.0 && num >= Long.MIN_VALUE && num <= Long.MAX_VALUE) {
                            num.toLong().toString()
                        } else {
                            num.toString()
                        }
                    }
                    else -> jsonString(raw)
                }
                sb.append("    ").append(jsonString(col)).append(": ").append(encodedVal)
                if (cIdx < dataset.columns.lastIndex) sb.append(',')
                sb.append('\n')
            }
            sb.append("  }")
            if (rIdx < rows.lastIndex) sb.append(',')
            sb.append('\n')
        }
        sb.append(']')
        return sb.toString()
    }

    fun toStandaloneHtml(
        dataset: Dataset,
        summary: DatasetSummary,
        groupColumn: String?,
        metricColumn: String?,
        darkDefault: Boolean = false
    ): String {
        val aggregates = if (groupColumn != null) {
            DatasetParser.aggregateBy(dataset, groupColumn, metricColumn).take(8)
        } else emptyList()

        val chartSvg = buildSvgBarChart(aggregates, groupColumn ?: "Category", metricColumn ?: "Count")
        val statsRowsHtml = summary.numericStats.joinToString("") { st ->
            "<tr><td>${esc(st.column)}</td>" +
                "<td class='num'>${st.count}</td>" +
                "<td class='num'>${fmt(st.mean)}</td>" +
                "<td class='num'>${fmt(st.median)}</td>" +
                "<td class='num'>${fmt(st.stdDev)}</td>" +
                "<td class='num'>${fmtNum(st.min)}</td>" +
                "<td class='num'>${fmtNum(st.max)}</td></tr>"
        }

        val colsJson = dataset.columns.joinToString(prefix = "[", postfix = "]") { jsonString(it) }
        val rowsJson = toCompactRowsJson(dataset)
        val bodyClass = if (darkDefault) " class=\"dark\"" else ""

        return """<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0, viewport-fit=cover" />
  <meta http-equiv="Content-Security-Policy" content="default-src 'self' 'unsafe-inline' https://appassets.androidplatform.net; img-src 'self' data: blob:; style-src 'self' 'unsafe-inline'; script-src 'self' 'unsafe-inline';" />
  <title>${esc(dataset.name)} — Analytics Report</title>
  <style>
    :root { --bg: #f8fafc; --card: #ffffff; --ink: #0f172a; --muted: #475569; --border: #e2e8f0; --accent: #1D4ED8; }
    body.dark { --bg: #0b1120; --card: #111827; --ink: #f1f5f9; --muted: #94a3b8; --border: #1e293b; --accent: #3b82f6; }
    * { box-sizing: border-box; }
    html, body { max-width: 100%; overflow-x: hidden; }
    body {
      margin: 0;
      font-family: system-ui, -apple-system, "Segoe UI", Roboto, sans-serif;
      background: var(--bg);
      color: var(--ink);
      line-height: 1.5;
      padding: env(safe-area-inset-top) env(safe-area-inset-right) env(safe-area-inset-bottom) env(safe-area-inset-left);
    }
    .container { max-width: 1180px; margin: 0 auto; padding: 16px; }
    .header { display: flex; flex-wrap: wrap; justify-content: space-between; align-items: center; gap: 12px; border-bottom: 1px solid var(--border); padding-bottom: 14px; margin-bottom: 18px; }
    .title { font-size: clamp(18px, 4vw, 22px); font-weight: 700; margin: 0; }
    .meta { font-size: 12.5px; color: var(--muted); margin-top: 4px; }
    .btn {
      background: var(--card); color: var(--ink); border: 1px solid var(--border);
      min-height: 44px; padding: 8px 14px; border-radius: 8px;
      font-size: 13px; font-weight: 600; cursor: pointer; touch-action: manipulation;
    }
    .btn:disabled { opacity: 0.45; cursor: not-allowed; }
    .kpi-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(150px, 1fr)); gap: 12px; margin-bottom: 18px; }
    .card { background: var(--card); border: 1px solid var(--border); border-radius: 10px; padding: 14px; margin-bottom: 16px; }
    .kpi-label { font-size: 12px; color: var(--muted); margin-bottom: 4px; }
    .kpi-value { font-size: clamp(18px, 4vw, 24px); font-weight: 700; font-variant-numeric: tabular-nums; }
    .section-title { font-size: 15.5px; font-weight: 700; margin: 0 0 10px; }
    table { width: 100%; border-collapse: collapse; font-size: 13px; }
    th, td { text-align: left; padding: 10px; border-bottom: 1px solid var(--border); white-space: nowrap; }
    th { font-weight: 600; color: var(--muted); cursor: pointer; user-select: none; min-height: 44px; }
    .num { text-align: right; font-variant-numeric: tabular-nums; }
    .toolbar { display: flex; justify-content: space-between; align-items: center; gap: 10px; margin-bottom: 12px; flex-wrap: wrap; }
    input[type="search"] {
      min-height: 44px; padding: 8px 12px; border: 1px solid var(--border);
      border-radius: 8px; background: var(--bg); color: var(--ink);
      font-size: 14px; width: 100%; max-width: 320px;
    }
    .table-wrap { overflow-x: auto; -webkit-overflow-scrolling: touch; }
    .pager { display: flex; justify-content: space-between; align-items: center; gap: 8px; margin-top: 12px; flex-wrap: wrap; font-size: 12.5px; color: var(--muted); }
    .pager-btns { display: flex; gap: 8px; }
  </style>
</head>
<body$bodyClass>
  <div class="container">
    <div class="header">
      <div>
        <h1 class="title">${esc(dataset.name)} — Analytics Report</h1>
        <div class="meta">${esc(dataset.subtitle)} · Quality ${summary.qualityScore}/100 · Offline Standalone HTML</div>
      </div>
      <button class="btn" id="themeBtn" type="button">Toggle Light / Dark</button>
    </div>

    <div class="kpi-grid" aria-label="Key Metrics">
      <div class="card"><div class="kpi-label">Total Records</div><div class="kpi-value">${fmtInt(summary.rowCount)}</div></div>
      <div class="card"><div class="kpi-label">Total ${esc(summary.primaryMetricColumn ?: "Columns")}</div><div class="kpi-value">${if (summary.primaryMetricColumn != null) fmtInt(summary.primaryMetricTotal.roundToInt()) else summary.columnCount}</div></div>
      <div class="card"><div class="kpi-label">Average ${esc(summary.primaryMetricColumn ?: "Density")}</div><div class="kpi-value">${if (summary.primaryMetricColumn != null) fmtCompact(summary.primaryMetricAverage) else "${summary.qualityScore}%"}</div></div>
      <div class="card"><div class="kpi-label">Data Quality Score</div><div class="kpi-value">${summary.qualityScore}/100</div></div>
    </div>

    ${if (aggregates.isNotEmpty()) """
    <div class="card">
      <h2 class="section-title">${esc(metricColumn ?: "Records")} by ${esc(groupColumn ?: "Group")}</h2>
      $chartSvg
    </div>
    """ else ""}

    ${if (summary.numericStats.isNotEmpty()) """
    <div class="card">
      <h2 class="section-title">Statistical Summary</h2>
      <div class="table-wrap">
        <table>
          <thead><tr><th>Column</th><th class="num">Count</th><th class="num">Mean</th><th class="num">Median</th><th class="num">Std Dev</th><th class="num">Min</th><th class="num">Max</th></tr></thead>
          <tbody>$statsRowsHtml</tbody>
        </table>
      </div>
    </div>
    """ else ""}

    <div class="card">
      <div class="toolbar">
        <h2 class="section-title" style="margin:0;">Dataset Explorer</h2>
        <input id="searchBox" type="search" placeholder="Filter records..." aria-label="Filter records" />
      </div>
      <div class="table-wrap">
        <table id="dataTable"><thead></thead><tbody></tbody></table>
      </div>
      <div class="pager">
        <span id="pageInfo"></span>
        <div class="pager-btns">
          <button type="button" class="btn" id="prevPage">Prev</button>
          <button type="button" class="btn" id="nextPage">Next</button>
        </div>
      </div>
    </div>
  </div>

  <script>
    (function(){
      var cols = $colsJson;
      var rows = $rowsJson;
      var filterText = "";
      var sortCol = null;
      var sortAsc = true;
      var page = 0;
      var pageSize = 25;
      var debounceTimer = null;

      var themeBtn = document.getElementById("themeBtn");
      var searchEl = document.getElementById("searchBox");
      var thead = document.querySelector("#dataTable thead");
      var tbody = document.querySelector("#dataTable tbody");
      var pageInfo = document.getElementById("pageInfo");
      var prevBtn = document.getElementById("prevPage");
      var nextBtn = document.getElementById("nextPage");

      themeBtn.addEventListener("click", function(){
        document.body.classList.toggle("dark");
      });

      if (searchEl) {
        searchEl.addEventListener("input", function(e){
          clearTimeout(debounceTimer);
          var val = (e.target.value || "").toLowerCase();
          debounceTimer = setTimeout(function(){
            filterText = val;
            page = 0;
            renderTable();
          }, 120);
        });
      }

      thead.addEventListener("click", function(e){
        var th = e.target.closest("th[data-col]");
        if (!th) return;
        var c = th.getAttribute("data-col");
        if (sortCol === c) sortAsc = !sortAsc; else { sortCol = c; sortAsc = true; }
        page = 0;
        renderTable();
      });

      prevBtn.addEventListener("click", function(){ if (page > 0) { page--; renderTable(); } });
      nextBtn.addEventListener("click", function(){ page++; renderTable(); });

      function esc(s){
        return String(s == null ? "" : s)
          .replace(/&/g,"&amp;").replace(/</g,"&lt;").replace(/>/g,"&gt;")
          .replace(/"/g,"&quot;").replace(/'/g,"&#39;");
      }

      function renderTable(){
        thead.innerHTML = "<tr>" + cols.map(function(c){
          return "<th data-col='" + esc(c) + "'>" + esc(c) + (sortCol === c ? (sortAsc ? " ▲" : " ▼") : "") + "</th>";
        }).join("") + "</tr>";

        var filtered = filterText
          ? rows.filter(function(r){ return cols.some(function(c){ return String(r[c] == null ? "" : r[c]).toLowerCase().indexOf(filterText) !== -1; }); })
          : rows.slice();

        if (sortCol) {
          filtered.sort(function(a,b){
            var va = a[sortCol], vb = b[sortCol];
            if (va == null && vb == null) return 0;
            if (va == null) return 1;
            if (vb == null) return -1;
            if (typeof va === "number" && typeof vb === "number") return sortAsc ? va - vb : vb - va;
            return sortAsc ? String(va).localeCompare(String(vb)) : String(vb).localeCompare(String(va));
          });
        }

        var totalPages = Math.max(1, Math.ceil(filtered.length / pageSize));
        if (page >= totalPages) page = totalPages - 1;
        var start = page * pageSize;
        var slice = filtered.slice(start, start + pageSize);

        var frag = document.createDocumentFragment();
        for (var i = 0; i < slice.length; i++) {
          var r = slice[i];
          var tr = document.createElement("tr");
          for (var j = 0; j < cols.length; j++) {
            var v = r[cols[j]];
            var td = document.createElement("td");
            if (typeof v === "number") td.className = "num";
            td.textContent = v == null ? "" : String(v);
            tr.appendChild(td);
          }
          frag.appendChild(tr);
        }
        tbody.textContent = "";
        tbody.appendChild(frag);

        pageInfo.textContent = "Showing " + (filtered.length ? start + 1 : 0) + "–" + Math.min(start + pageSize, filtered.length) + " of " + filtered.length + " rows (Page " + (page + 1) + "/" + totalPages + ")";
        prevBtn.disabled = page === 0;
        nextBtn.disabled = page >= totalPages - 1;
      }

      renderTable();
    })();
  </script>
</body>
</html>"""
    }

    private fun toCompactRowsJson(dataset: Dataset): String {
        val sb = StringBuilder("[")
        dataset.rows.forEachIndexed { rIdx, row ->
            sb.append('{')
            dataset.columns.forEachIndexed { cIdx, col ->
                val raw = row[col]
                val num = DatasetParser.parseNumber(raw)
                val encodedVal = when {
                    raw == null -> "null"
                    col in dataset.numericColumns && num != null -> {
                        if (num % 1.0 == 0.0) num.toLong().toString() else num.toString()
                    }
                    else -> jsonString(raw)
                }
                sb.append(jsonString(col)).append(':').append(encodedVal)
                if (cIdx < dataset.columns.lastIndex) sb.append(',')
            }
            sb.append('}')
            if (rIdx < dataset.rows.lastIndex) sb.append(',')
        }
        sb.append(']')
        return sb.toString().replace("</", "<\\/")
    }

    private fun jsonString(s: String): String {
        val sb = StringBuilder("\"")
        for (ch in s) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\b' -> sb.append("\\b")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '<' -> sb.append("\\u003c")
                '>' -> sb.append("\\u003e")
                '&' -> sb.append("\\u0026")
                else -> if (ch.code < 0x20) {
                    sb.append(String.format(Locale.US, "\\u%04x", ch.code))
                } else {
                    sb.append(ch)
                }
            }
        }
        sb.append('"')
        return sb.toString()
    }

    private fun buildSvgBarChart(aggregates: List<GroupAggregate>, groupLabel: String, metricLabel: String): String {
        if (aggregates.isEmpty()) return ""
        val maxVal = aggregates.maxOf { it.value }.coerceAtLeast(1.0)
        val width = 640.0
        val barAreaHeight = 180.0
        val topPad = 30.0
        val step = (width - 40.0) / aggregates.size
        val barWidth = (step * 0.56).coerceAtMost(64.0)
        val groups = aggregates.mapIndexed { idx, item ->
            val h = (item.value / maxVal) * barAreaHeight
            val x = 20.0 + idx * step + (step - barWidth) / 2.0
            val y = topPad + (barAreaHeight - h)
            val cx = x + barWidth / 2.0
            val labelText = if (item.label.length > 14) item.label.take(12) + "…" else item.label
            val valText = fmtInt(item.value.roundToInt())
            """<g><rect x="${fmt1(x)}" y="${fmt1(y)}" width="${fmt1(barWidth)}" height="${fmt1(h)}" rx="4" fill="#1D4ED8"></rect><text x="${fmt1(cx)}" y="${fmt1(y - 6)}" text-anchor="middle" font-size="10" fill="currentColor">$valText</text><text x="${fmt1(cx)}" y="232" text-anchor="middle" font-size="10" fill="currentColor" opacity="0.75">${esc(labelText)}</text></g>"""
        }.joinToString("")
        return """<svg viewBox="0 0 640 260" width="100%" height="auto" role="img" aria-label="${esc(metricLabel)} by ${esc(groupLabel)}">$groups</svg>"""
    }

    private fun csvCell(raw: String): String {
        val needsQuote = raw.contains(',') || raw.contains('"') || raw.contains('\n') || raw.contains('\r')
        return if (needsQuote) "\"${raw.replace("\"", "\"\"")}\"" else raw
    }

    private fun esc(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;")

    private fun fmt(v: Double): String = String.format(Locale.US, "%.2f", v)
    private fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)
    private fun fmtNum(v: Double): String = if (v % 1.0 == 0.0) v.toLong().toString() else String.format(Locale.US, "%.2f", v)
    private fun fmtInt(v: Int): String = String.format(Locale.US, "%,d", v)
    private fun fmtCompact(v: Double): String = String.format(Locale.US, "%,.1f", v)
}
