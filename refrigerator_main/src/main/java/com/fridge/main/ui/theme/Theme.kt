package com.fridge.main.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import com.fridge.core.ui.theme.FridgeBaseTheme

/**
 * 主 App 主题。
 *
 * 具体色板、明暗方案和 Shapes 已下沉到 `:core`；主 App 只保留入口函数，
 * 保证与伴生看板的视觉 token 永远来自同一份资源。
 */
@Composable
fun FridgeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    FridgeBaseTheme(darkTheme = darkTheme, content = content)
}
