package com.fridge.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import com.fridge.core.R

/**
 * 主 App 与伴生看板共用的视觉基线。
 *
 * 两个 APK 仍然独立打包、独立运行，但主题 token 来自同一个 library，
 * 因此调色、圆角和字号不会在后续迭代中各自漂移。
 *
 * 这里不启用 Material You 动态取色：食材新鲜度依赖固定的绿/橙语义色。
 */
@Composable
fun FridgeBaseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) darkScheme() else lightScheme(),
        shapes = fridgeShapes(),
        content = content,
    )
}

@Composable
private fun lightScheme() = lightColorScheme(
    primary = colorResource(R.color.fridge_green),
    onPrimary = colorResource(R.color.fridge_white),
    primaryContainer = colorResource(R.color.fridge_green_container),
    onPrimaryContainer = colorResource(R.color.fridge_on_green_container),
    secondary = colorResource(R.color.fridge_orange),
    onSecondary = colorResource(R.color.fridge_white),
    secondaryContainer = colorResource(R.color.fridge_orange_container),
    onSecondaryContainer = colorResource(R.color.fridge_on_orange_container),
    background = colorResource(R.color.fridge_background),
    onBackground = colorResource(R.color.fridge_text_primary),
    surface = colorResource(R.color.fridge_surface),
    onSurface = colorResource(R.color.fridge_text_primary),
    surfaceVariant = colorResource(R.color.fridge_surface_variant),
    onSurfaceVariant = colorResource(R.color.fridge_text_secondary),
    error = colorResource(R.color.fridge_error),
    onError = colorResource(R.color.fridge_white),
)

@Composable
private fun darkScheme() = darkColorScheme(
    primary = colorResource(R.color.fridge_dark_primary),
    onPrimary = colorResource(R.color.fridge_on_green_container),
    primaryContainer = colorResource(R.color.fridge_green_dark),
    onPrimaryContainer = colorResource(R.color.fridge_green_container),
    secondary = colorResource(R.color.fridge_dark_secondary),
    onSecondary = colorResource(R.color.fridge_on_orange_container),
    background = colorResource(R.color.fridge_dark_background),
    onBackground = colorResource(R.color.fridge_dark_text_primary),
    surface = colorResource(R.color.fridge_dark_surface),
    onSurface = colorResource(R.color.fridge_dark_text_primary),
    surfaceVariant = colorResource(R.color.fridge_dark_surface_variant),
    onSurfaceVariant = colorResource(R.color.fridge_dark_text_secondary),
)

@Composable
private fun fridgeShapes() = Shapes(
    extraSmall = RoundedCornerShape(dimensionResource(R.dimen.fridge_shape_extra_small)),
    small = RoundedCornerShape(dimensionResource(R.dimen.fridge_shape_small)),
    medium = RoundedCornerShape(dimensionResource(R.dimen.fridge_shape_medium)),
    large = RoundedCornerShape(dimensionResource(R.dimen.fridge_shape_large)),
    extraLarge = RoundedCornerShape(dimensionResource(R.dimen.fridge_shape_extra_large)),
)
