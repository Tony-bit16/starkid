package com.fridge.main.ui.screens.recipes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.fridge.core.R as CoreR
import com.fridge.main.R
import com.fridge.main.data.remote.recipe.OnlineIngredient
import com.fridge.main.data.remote.recipe.OnlineRecipe
import com.fridge.main.ui.common.ScreenStateContent
import com.fridge.main.ui.components.SectionCard

/**
 * 在线菜谱详情页。
 *
 * 数据来自 lookup 接口；保存按钮把在线数据转换为本地菜谱，保存成功后
 * 本地菜谱列表通过 Room Flow 自动刷新，本页只负责显示保存结果。
 */
@Composable
fun OnlineRecipeDetailScreen(
    uiState: OnlineRecipeDetailUiState,
    onRetry: () -> Unit,
    onSave: () -> Unit,
    onDismissErrorDialog: () -> Unit,
    onClearMessage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.message) {
        val message = uiState.message
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            onClearMessage()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        ScreenStateContent(
            state = uiState.content,
            onRetry = onRetry,
            emptyTitle = stringResource(R.string.online_recipe_detail_empty_title),
            emptyMessage = stringResource(R.string.online_recipe_detail_empty_message),
            modifier = Modifier.fillMaxSize(),
        ) { recipe ->
            OnlineRecipeDetailContent(
                recipe = recipe,
                isSaving = uiState.isSaving,
                saved = uiState.saved,
                onSave = onSave,
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(dimensionResource(CoreR.dimen.fridge_screen_padding)),
        )
    }

    val dialogMessage = uiState.errorDialogMessage
    if (dialogMessage != null) {
        AlertDialog(
            onDismissRequest = onDismissErrorDialog,
            title = { Text(stringResource(R.string.online_recipe_detail_dialog_title)) },
            text = {
                Text(
                    text = stringResource(
                        R.string.online_recipe_detail_dialog_message,
                        dialogMessage,
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = onDismissErrorDialog) {
                    Text(stringResource(CoreR.string.common_got_it))
                }
            },
        )
    }
}

@Composable
private fun OnlineRecipeDetailContent(
    recipe: OnlineRecipe,
    isSaving: Boolean,
    saved: Boolean,
    onSave: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(dimensionResource(CoreR.dimen.fridge_screen_padding)),
        verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreR.dimen.fridge_space_12)),
    ) {
        SectionCard(title = stringResource(R.string.online_recipe_detail_section)) {
            Text(
                text = recipe.name,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "${recipe.category} · ${recipe.area}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = dimensionResource(CoreR.dimen.fridge_space_4)),
            )
            Text(
                text = stringResource(R.string.online_recipe_detail_source),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = dimensionResource(CoreR.dimen.fridge_space_2)),
            )
        }

        SectionCard(title = stringResource(R.string.recipe_section_ingredients)) {
            if (recipe.ingredients.isEmpty()) {
                Text(
                    text = stringResource(R.string.online_recipe_detail_no_ingredients),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                recipe.ingredients.forEach { ingredient ->
                    OnlineIngredientLine(ingredient)
                }
            }
        }

        SectionCard(title = stringResource(R.string.recipe_section_steps)) {
            if (recipe.steps.isEmpty()) {
                Text(
                    text = stringResource(R.string.online_recipe_detail_no_steps),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                recipe.steps.forEachIndexed { index, step ->
                    Row(verticalAlignment = Alignment.Top) {
                        Surface(
                            modifier = Modifier.size(
                                dimensionResource(R.dimen.main_step_number_size),
                            ),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = (index + 1).toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                        Spacer(
                            modifier = Modifier.width(
                                dimensionResource(CoreR.dimen.fridge_space_10),
                            ),
                        )
                        Text(
                            text = step,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .weight(1f)
                                .padding(
                                    top = dimensionResource(R.dimen.main_step_text_top_padding),
                                ),
                        )
                    }
                }
            }
        }

        Button(
            onClick = onSave,
            enabled = !isSaving && !saved && recipe.ingredients.isNotEmpty() && recipe.steps.isNotEmpty(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .padding(end = dimensionResource(CoreR.dimen.fridge_space_8))
                        .size(dimensionResource(CoreR.dimen.fridge_space_16)),
                    strokeWidth = dimensionResource(CoreR.dimen.fridge_space_2),
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
            Text(
                text = stringResource(
                    when {
                        saved -> R.string.online_recipe_detail_saved
                        isSaving -> R.string.online_recipe_detail_saving
                        else -> R.string.online_recipe_detail_save
                    },
                ),
            )
        }

        Text(
            text = stringResource(R.string.online_recipe_detail_save_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun OnlineIngredientLine(ingredient: OnlineIngredient) {
    val defaultMeasure = stringResource(R.string.online_recipe_measure_default)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.recipe_ingredient_bullet),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(dimensionResource(CoreR.dimen.fridge_space_8)))
            Text(
                text = ingredient.name,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Text(
            text = ingredient.measure.ifBlank { defaultMeasure },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
        )
    }
}
