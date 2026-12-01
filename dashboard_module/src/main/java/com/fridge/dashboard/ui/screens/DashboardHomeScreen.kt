package com.fridge.dashboard.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.fridge.core.R as CoreR
import com.fridge.dashboard.R
import com.fridge.dashboard.data.model.DashboardIngredient
import com.fridge.dashboard.data.provider.IngredientProviderContract
import com.fridge.dashboard.ui.charts.CategoryPieChart
import com.fridge.dashboard.ui.charts.ExpiringTrendChart
import com.fridge.dashboard.ui.components.ChartCard
import com.fridge.dashboard.ui.components.DashboardDemoBanner
import com.fridge.dashboard.ui.components.DashboardStateContent
import com.fridge.dashboard.ui.components.MetricCard
import com.fridge.dashboard.ui.model.DashboardHomeContent
import com.fridge.dashboard.ui.model.DashboardStats
import com.fridge.dashboard.ui.model.DashboardUiState

/**
 * 统计看板主页。
 *
 * 顶部三张指标卡展示总条目、临期、已过期；
 * 下方饼图按分类展示库存条目占比，再保留数据来源与明细，便于核对统计结果。
 */
@Composable
fun DashboardHomeScreen(
    state: DashboardUiState,
    onRetry: () -> Unit,
    isRefreshing: Boolean,
    isExporting: Boolean,
    onExportClick: () -> Unit,
    onOpenExportPage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        DashboardDemoBanner(
            text = stringResource(R.string.dashboard_banner),
        )
        if (isRefreshing) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        DashboardStateContent(
            state = state,
            onRetry = onRetry,
            modifier = Modifier.weight(1f),
        ) { content ->
            DashboardContent(
                content = content,
                isExporting = isExporting,
                onExportClick = onExportClick,
                onOpenExportPage = onOpenExportPage,
            )
        }
    }
}

@Composable
private fun DashboardContent(
    content: DashboardHomeContent,
    isExporting: Boolean,
    onExportClick: () -> Unit,
    onOpenExportPage: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(dimensionResource(CoreR.dimen.fridge_space_16)),
        verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreR.dimen.fridge_space_12)),
    ) {
        item { StatsRow(stats = content.stats) }
        item { StatsNote() }
        item { CategoryChartCard(stats = content.stats) }
        item { ExpiryTrendCard(stats = content.stats) }
        item { DataSourceCard() }
        item { SectionTitle(stringResource(R.string.dashboard_section_ingredients)) }

        items(content.ingredients, key = { it.id }) { ingredient ->
            IngredientCard(ingredient = ingredient)
        }

        item {
            Button(
                onClick = onExportClick,
                enabled = !isExporting,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (isExporting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(dimensionResource(CoreR.dimen.fridge_shape_large)),
                        strokeWidth = dimensionResource(CoreR.dimen.fridge_space_2),
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.size(dimensionResource(CoreR.dimen.fridge_space_8)))
                    Text(stringResource(R.string.dashboard_refreshing))
                } else {
                    Text(stringResource(R.string.dashboard_export_button))
                }
            }
        }

        item {
            TextButton(
                onClick = onOpenExportPage,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.dashboard_export_fields_link))
            }
        }

        item {
            Text(
                text = stringResource(R.string.dashboard_export_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatsRow(stats: DashboardStats) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(CoreR.dimen.fridge_space_8)),
    ) {
        MetricCard(
            value = stats.totalCount.toString(),
            label = stringResource(R.string.dashboard_metric_total),
            accent = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
        MetricCard(
            value = stats.expiringCount.toString(),
            label = stringResource(R.string.dashboard_metric_expiring),
            accent = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.weight(1f),
        )
        MetricCard(
            value = stats.expiredCount.toString(),
            label = stringResource(R.string.dashboard_metric_expired),
            accent = MaterialTheme.colorScheme.error,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun StatsNote() {
    Text(
        text = stringResource(R.string.dashboard_stats_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun CategoryChartCard(stats: DashboardStats) {
    ChartCard(
        title = stringResource(R.string.dashboard_category_title),
        subtitle = stringResource(R.string.dashboard_category_subtitle, stats.totalCount),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            // 图表高度随屏宽变化，窄屏不挤压卡片，平板不显得过矮。
            val chartHeight = (maxWidth * 0.72f).coerceIn(
                dimensionResource(R.dimen.dashboard_pie_height_min),
                dimensionResource(R.dimen.dashboard_pie_height_max),
            )
            CategoryPieChart(
                stats = stats.categories,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(chartHeight),
            )
        }
    }
}

@Composable
private fun ExpiryTrendCard(stats: DashboardStats) {
    val total = stats.trend.sumOf { it.count }
    ChartCard(
        title = stringResource(R.string.dashboard_trend_title),
        subtitle = if (total > 0) {
            stringResource(R.string.dashboard_trend_subtitle_count, total)
        } else {
            stringResource(R.string.dashboard_trend_subtitle_empty)
        },
    ) {
        if (total == 0) {
            // 有库存但未来 7 天没有到期项时，不画空坐标系，直接给出明确空态。
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(dimensionResource(R.dimen.dashboard_trend_empty_height)),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.dashboard_glyph_empty),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(R.string.dashboard_trend_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = dimensionResource(CoreR.dimen.fridge_space_8)),
                    )
                }
            }
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                // 横屏/平板时限制最大高度，避免折线图把首屏撑得过长。
                val chartHeight = (maxWidth * 0.46f).coerceIn(
                    dimensionResource(R.dimen.dashboard_trend_height_min),
                    dimensionResource(R.dimen.dashboard_trend_height_max),
                )
                ExpiringTrendChart(
                    points = stats.trend,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(chartHeight),
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = dimensionResource(CoreR.dimen.fridge_space_4)),
    )
}

@Composable
private fun IngredientCard(ingredient: DashboardIngredient) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(
            defaultElevation = dimensionResource(CoreR.dimen.fridge_card_elevation),
        ),
    ) {
        Column(
            modifier = Modifier.padding(dimensionResource(CoreR.dimen.fridge_space_16)),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreR.dimen.fridge_space_4)),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = ingredient.name,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "${ingredient.quantityLabel} ${ingredient.unit}".trim(),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Text(
                text = stringResource(
                    R.string.dashboard_ingredient_meta,
                    ingredient.category,
                    ingredient.storedAtLabel,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.dashboard_ingredient_shelf, ingredient.shelfLifeDays),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DataSourceCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(
            defaultElevation = dimensionResource(CoreR.dimen.fridge_card_elevation),
        ),
    ) {
        Column(
            modifier = Modifier.padding(dimensionResource(CoreR.dimen.fridge_space_16)),
            verticalArrangement = Arrangement.spacedBy(
                dimensionResource(CoreR.dimen.fridge_shape_extra_small),
            ),
        ) {
            Text(
                text = stringResource(R.string.dashboard_data_source_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = IngredientProviderContract.CONTENT_URI.toString(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = stringResource(R.string.dashboard_data_source_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider(
                modifier = Modifier.padding(vertical = dimensionResource(CoreR.dimen.fridge_space_4)),
            )
            Text(
                text = stringResource(R.string.dashboard_data_source_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
