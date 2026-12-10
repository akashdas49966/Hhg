package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TableRows
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.StudioUiState
import com.example.ui.components.Formatters
import com.example.ui.components.GroupBreakdownCard
import com.example.ui.components.InteractiveBarChartCard
import com.example.ui.components.KpiCard
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun OverviewScreen(
    state: StudioUiState,
    onSelectGroup: (String) -> Unit,
    onSelectMetric: (String?) -> Unit,
    onImportClick: () -> Unit,
    onResetSample: () -> Unit,
    modifier: Modifier = Modifier
) {
    val summary = state.summary
    val dataset = state.dataset

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                        MaterialTheme.colorScheme.surface
                                    )
                                )
                            )
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = dataset.name,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = dataset.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${summary.qualityScore}/100",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = onImportClick,
                                modifier = Modifier.testTag("overview_import_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FileOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(stringResource(R.string.action_import))
                            }
                            if (!dataset.isSample) {
                                OutlinedButton(
                                    onClick = onResetSample,
                                    modifier = Modifier.testTag("overview_reset_sample_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(stringResource(R.string.action_reset_sample))
                                }
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        KpiCard(
                            label = "Total Records",
                            value = Formatters.int(summary.rowCount),
                            caption = "${summary.columnCount} columns",
                            icon = Icons.Rounded.TableRows,
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        val metricLabel = summary.primaryMetricColumn ?: "Columns"
                        KpiCard(
                            label = "Total $metricLabel",
                            value = if (summary.primaryMetricColumn != null) {
                                Formatters.metric(summary.primaryMetricTotal)
                            } else {
                                summary.columnCount.toString()
                            },
                            caption = "${dataset.numericColumns.size} numeric fields",
                            icon = Icons.Rounded.Payments,
                            accentColor = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val avgLabel = summary.primaryMetricColumn ?: "Completeness"
                        KpiCard(
                            label = "Average $avgLabel",
                            value = if (summary.primaryMetricColumn != null) {
                                Formatters.metric(summary.primaryMetricAverage)
                            } else {
                                "${summary.qualityScore}%"
                            },
                            caption = "Per record mean",
                            icon = Icons.Rounded.Functions,
                            accentColor = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            label = "Data Quality",
                            value = "${summary.qualityScore}/100",
                            caption = "${summary.missingCells} missing cells",
                            icon = Icons.Rounded.Assessment,
                            accentColor = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (dataset.categoricalColumns.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Group By",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            dataset.categoricalColumns.forEach { col ->
                                FilterChip(
                                    selected = col == state.selectedGroupColumn,
                                    onClick = { onSelectGroup(col) },
                                    label = { Text(col) },
                                    modifier = Modifier.testTag("group_chip_$col")
                                )
                            }
                        }

                        if (dataset.numericColumns.isNotEmpty()) {
                            Text(
                                text = "Metric",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                dataset.numericColumns.forEach { col ->
                                    FilterChip(
                                        selected = col == state.selectedMetricColumn,
                                        onClick = { onSelectMetric(col) },
                                        label = { Text(col) },
                                        modifier = Modifier.testTag("metric_chip_$col")
                                    )
                                }
                                FilterChip(
                                    selected = state.selectedMetricColumn == null,
                                    onClick = { onSelectMetric(null) },
                                    label = { Text("Row Count") },
                                    modifier = Modifier.testTag("metric_chip_count")
                                )
                            }
                        }
                    }
                }

                item {
                    val metricTitle = state.selectedMetricColumn ?: "Record Count"
                    val groupTitle = state.selectedGroupColumn ?: "Group"
                    InteractiveBarChartCard(
                        title = "$metricTitle by $groupTitle",
                        subtitle = "Tap any bar to inspect exact contribution",
                        aggregates = state.aggregates
                    )
                }

                item {
                    GroupBreakdownCard(
                        title = "Top Segments (${state.selectedGroupColumn ?: "Group"})",
                        aggregates = state.aggregates
                    )
                }
            }
        }
    }
}
