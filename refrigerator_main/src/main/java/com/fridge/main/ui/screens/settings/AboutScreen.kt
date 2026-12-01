package com.fridge.main.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import com.fridge.core.R as CoreR
import com.fridge.main.R
import com.fridge.main.ui.components.SectionCard

/**
 * 关于页。
 *
 * 只展示产品信息与能力边界，不读取用户数据；版本号来自安装包，避免手写后忘记同步。
 */
@Composable
fun AboutScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val versionName = remember(context) {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0"
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(dimensionResource(CoreR.dimen.fridge_screen_padding)),
        verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreR.dimen.fridge_space_12)),
    ) {
        item {
            SectionCard(title = stringResource(R.string.app_name)) {
                Text(
                    text = stringResource(R.string.about_version, versionName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.about_tagline),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }

        item {
            SectionCard(title = stringResource(R.string.about_section_features)) {
                Text(stringResource(R.string.about_feature_inventory))
                Text(stringResource(R.string.about_feature_recipes))
                Text(stringResource(R.string.about_feature_recommend))
                Text(stringResource(R.string.about_feature_reminder))
                Text(stringResource(R.string.about_feature_dashboard))
            }
        }

        item {
            SectionCard(title = stringResource(R.string.about_section_privacy)) {
                Text(
                    text = stringResource(R.string.about_privacy_storage),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(R.string.about_privacy_dashboard),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            Text(
                text = stringResource(R.string.about_health_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
