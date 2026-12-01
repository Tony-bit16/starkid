package com.fridge.dashboard.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import com.fridge.core.ui.theme.FridgeBaseTheme

/**
 * 伴生看板主题。
 *
 * 看板是独立 APK，但主题入口与主 App 一样委托给 `:core` 的 [FridgeBaseTheme]，
 * 两边不会因为复制粘贴出现色值或圆角漂移。
 */
@Composable
fun DashboardTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    FridgeBaseTheme(darkTheme = darkTheme, content = content)
}
