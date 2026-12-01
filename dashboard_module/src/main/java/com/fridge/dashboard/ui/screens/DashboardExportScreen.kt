package com.fridge.dashboard.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import com.fridge.core.R as CoreR
import com.fridge.dashboard.R
import com.fridge.dashboard.ui.components.DashboardDemoBanner
import com.fridge.dashboard.ui.components.DashboardInfoRow

/**
 * 导出说明页。
 *
 * 实际导出入口在主页（顶栏“导出”或底部“导出数据（CSV）”按钮）；
 * 本页只说明导出内容、字段、编码和保存位置，避免重复放一个容易误解的禁用按钮。
 */
@Composable
fun DashboardExportScreen(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize()) {
        DashboardDemoBanner(
            text = stringResource(R.string.dashboard_export_screen_banner),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(dimensionResource(CoreR.dimen.fridge_space_16)),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreR.dimen.fridge_space_12)),
        ) {
            ExportCard(title = stringResource(R.string.dashboard_export_card_contents)) {
                ExportItem(
                    title = stringResource(R.string.dashboard_export_item_inventory),
                    description = stringResource(R.string.dashboard_export_item_inventory_desc),
                )
                ExportItem(
                    title = stringResource(R.string.dashboard_export_item_status),
                    description = stringResource(R.string.dashboard_export_item_status_desc),
                )
            }

            // CSV 列名属于数据契约（与 DashboardCsvFormatter 保持一致），不做本地化。
            ExportCard(title = stringResource(R.string.dashboard_export_card_fields)) {
                DashboardInfoRow(label = stringResource(R.string.dashboard_export_field_name), value = "name")
                DashboardInfoRow(label = stringResource(R.string.dashboard_export_field_category), value = "category")
                DashboardInfoRow(label = stringResource(R.string.dashboard_export_field_quantity), value = "quantity")
                DashboardInfoRow(label = stringResource(R.string.dashboard_export_field_unit), value = "unit")
                DashboardInfoRow(label = stringResource(R.string.dashboard_export_field_stored), value = "stored_at")
                DashboardInfoRow(
                    label = stringResource(R.string.dashboard_export_field_days),
                    value = stringResource(R.string.dashboard_export_field_days_value),
                )
                DashboardInfoRow(label = stringResource(R.string.dashboard_export_field_status), value = "status")
            }

            ExportCard(title = stringResource(R.string.dashboard_export_card_file)) {
                DashboardInfoRow(
                    label = stringResource(R.string.dashboard_export_file_format),
                    value = stringResource(R.string.dashboard_export_file_format_value),
                )
                DashboardInfoRow(
                    label = stringResource(R.string.dashboard_export_file_name),
                    value = stringResource(R.string.dashboard_export_file_name_value),
                )
                DashboardInfoRow(
                    label = stringResource(R.string.dashboard_export_file_location),
                    value = stringResource(R.string.dashboard_export_file_location_value),
                )
            }

            Text(
                text = stringResource(R.string.dashboard_export_permission_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ExportCard(
    title: String,
    content: @Composable () -> Unit,
) {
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
            verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreR.dimen.fridge_space_8)),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun ExportItem(title: String, description: String) {
    Column(verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreR.dimen.fridge_space_2))) {
        Text(text = title, style = MaterialTheme.typography.bodyMedium)
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
