package com.fridge.dashboard.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fridge.core.R as CoreR
import com.fridge.dashboard.R
import com.fridge.dashboard.ui.model.DashboardHomeContent
import com.fridge.dashboard.ui.model.DashboardUiState

/** 页面顶部说明条，用于区分数据通道已接通与后续图表/导出能力。 */
@Composable
fun DashboardDemoBanner(
    text: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = RoundedCornerShape(0.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(
                horizontal = dimensionResource(CoreR.dimen.fridge_space_16),
                vertical = dimensionResource(CoreR.dimen.fridge_space_10),
            ),
        )
    }
}

/** 图表卡片：标题 + 说明 + 图表内容。 */
@Composable
fun ChartCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(
            defaultElevation = dimensionResource(CoreR.dimen.fridge_card_elevation),
        ),
    ) {
        Column(
            modifier = Modifier.padding(dimensionResource(CoreR.dimen.fridge_space_16)),
            verticalArrangement = Arrangement.spacedBy(
                dimensionResource(CoreR.dimen.fridge_space_4),
            ),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Box(
                modifier = Modifier.padding(
                    top = dimensionResource(CoreR.dimen.fridge_space_8),
                ),
            ) {
                content()
            }
        }
    }
}

/** 顶部指标卡：一个数字 + 一个标签。 */
@Composable
fun MetricCard(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(
            defaultElevation = dimensionResource(CoreR.dimen.fridge_card_elevation),
        ),
    ) {
        Column(modifier = Modifier.padding(dimensionResource(CoreR.dimen.fridge_space_16))) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = accent,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(
                    top = dimensionResource(CoreR.dimen.fridge_space_2),
                ),
            )
        }
    }
}

/** 键值信息行。 */
@Composable
fun DashboardInfoRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    androidx.compose.foundation.layout.Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
}

/** 四态渲染：加载 / 空 / 错误 / 成功。 */
@Composable
fun DashboardStateContent(
    state: DashboardUiState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (DashboardHomeContent) -> Unit,
) {
    Box(modifier = modifier.fillMaxSize()) {
        when (state) {
            DashboardUiState.Loading -> DashboardLoading()
            DashboardUiState.Empty -> DashboardEmpty(onRetry)
            is DashboardUiState.Error -> DashboardError(state.titleRes, state.messageRes, onRetry)
            is DashboardUiState.Success -> content(state.content)
        }
    }
}

@Composable
private fun DashboardLoading() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator()
        Text(
            text = stringResource(R.string.dashboard_loading),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(
                top = dimensionResource(CoreR.dimen.fridge_space_16),
            ),
        )
    }
}

@Composable
private fun DashboardEmpty(onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = dimensionResource(CoreR.dimen.fridge_space_32)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.dashboard_glyph_empty),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = stringResource(R.string.dashboard_empty_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = dimensionResource(CoreR.dimen.fridge_space_12)),
        )
        Text(
            text = stringResource(R.string.dashboard_empty_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = dimensionResource(CoreR.dimen.fridge_space_8)),
        )
        Button(
            onClick = onRetry,
            modifier = Modifier.padding(top = dimensionResource(CoreR.dimen.fridge_space_20)),
        ) {
            Text(stringResource(R.string.dashboard_reread))
        }
    }
}

/** 错误态：标题/正文均为字符串资源 id，由 ViewModel/数据层映射而来。 */
@Composable
private fun DashboardError(
    @androidx.annotation.StringRes titleRes: Int,
    @androidx.annotation.StringRes messageRes: Int,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = dimensionResource(CoreR.dimen.fridge_space_32)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.dashboard_glyph_error),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.error,
        )
        Text(
            text = stringResource(titleRes),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = dimensionResource(CoreR.dimen.fridge_space_12)),
        )
        Text(
            text = stringResource(messageRes),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = dimensionResource(CoreR.dimen.fridge_space_8)),
        )
        Button(
            onClick = onRetry,
            modifier = Modifier.padding(top = dimensionResource(CoreR.dimen.fridge_space_20)),
        ) {
            Text(stringResource(CoreR.string.common_retry))
        }
    }
}
