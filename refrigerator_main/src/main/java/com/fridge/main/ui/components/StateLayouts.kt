package com.fridge.main.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import com.fridge.main.R
import com.fridge.core.R as CoreR

/**
 * 通用加载态布局。
 *
 * 列表、详情等数据页面统一复用，避免每个页面各写一套进度指示器。
 * 文案可由调用方覆盖，默认用于首次加载或刷新。
 */
@Composable
fun LoadingStateLayout(
    modifier: Modifier = Modifier,
    message: String? = null,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(
                horizontal = dimensionResource(CoreR.dimen.fridge_space_32),
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator()
        Text(
            text = message ?: stringResource(CoreR.string.common_loading),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(
                top = dimensionResource(CoreR.dimen.fridge_space_16),
            ),
        )
    }
}

/**
 * 通用空态布局。
 *
 * 空态必须说明“为什么为空”和“下一步能做什么”，不能只显示一张空白页。
 * 图标暂用文字符号，后续可统一替换为矢量插画，不影响调用方。
 */
@Composable
fun EmptyStateLayout(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(
                horizontal = dimensionResource(CoreR.dimen.fridge_space_32),
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            // 装饰符号不进入无障碍朗读，标题与说明才是有效信息。
            text = stringResource(R.string.state_empty_glyph),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clearAndSetSemantics {},
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(
                top = dimensionResource(CoreR.dimen.fridge_space_12),
            ),
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(
                top = dimensionResource(CoreR.dimen.fridge_space_8),
            ),
        )
        if (actionLabel != null && onAction != null) {
            OutlinedButton(
                onClick = onAction,
                modifier = Modifier.padding(
                    top = dimensionResource(CoreR.dimen.fridge_space_20),
                ),
            ) {
                Text(actionLabel)
            }
        }
    }
}

/**
 * 通用错误态布局。
 *
 * 错误信息必须是可直接展示给用户的中文文案；保留“重试”作为唯一恢复动作。
 */
@Composable
fun ErrorStateLayout(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(
                horizontal = dimensionResource(CoreR.dimen.fridge_space_32),
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.state_error_glyph),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.clearAndSetSemantics {},
        )
        Text(
            text = title ?: stringResource(CoreR.string.error_load_failed),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(
                top = dimensionResource(CoreR.dimen.fridge_space_12),
            ),
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(
                top = dimensionResource(CoreR.dimen.fridge_space_8),
            ),
        )
        Button(
            onClick = onRetry,
            modifier = Modifier.padding(
                top = dimensionResource(CoreR.dimen.fridge_space_20),
            ),
        ) {
            Text(stringResource(CoreR.string.common_retry))
        }
    }
}
