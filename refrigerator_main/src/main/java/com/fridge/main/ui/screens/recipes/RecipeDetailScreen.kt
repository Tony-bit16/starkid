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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.fridge.core.R as CoreR
import com.fridge.main.R
import com.fridge.main.domain.matching.RecipeMatchResult
import com.fridge.main.ui.common.ScreenStateContent
import com.fridge.main.ui.components.SectionCard
import com.fridge.main.ui.model.RecipeIngredientUiModel
import com.fridge.main.ui.model.RecipeUiModel

/**
 * 菜谱详情页。
 *
 * 展示所需食材与按顺序编号的做法；读取失败/不存在由 [RecipeDetailUiState.content]
 * 处理，保存/删除失败通过 Snackbar 提示，不会清空已加载的菜谱。
 */
@Composable
fun RecipeDetailScreen(
    uiState: RecipeDetailUiState,
    onRetry: () -> Unit,
    onStartEdit: () -> Unit,
    onCancelEdit: () -> Unit,
    onFormChange: (RecipeFormState) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onDeleted: () -> Unit,
    onClearError: () -> Unit,
    onConsumeUpdateSucceeded: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showDeleteDialog by remember { mutableStateOf(false) }
    val savedMessage = stringResource(R.string.detail_saved_snackbar)

    LaunchedEffect(uiState.deleted) {
        if (uiState.deleted) onDeleted()
    }
    LaunchedEffect(uiState.updateSucceeded) {
        if (uiState.updateSucceeded) {
            snackbarHostState.showSnackbar(savedMessage)
            onConsumeUpdateSucceeded()
        }
    }
    LaunchedEffect(uiState.errorMessage) {
        val message = uiState.errorMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            onClearError()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        ScreenStateContent(
            state = uiState.content,
            onRetry = onRetry,
            emptyTitle = stringResource(R.string.recipe_detail_empty_title),
            emptyMessage = stringResource(R.string.detail_not_found_message),
            modifier = Modifier.fillMaxSize(),
        ) { recipe ->
            if (uiState.isEditing) {
                RecipeForm(
                    form = uiState.form,
                    onFormChange = onFormChange,
                    onSubmit = onSave,
                    submitLabel = stringResource(R.string.detail_save_changes),
                    isSubmitting = uiState.isSaving,
                    onCancel = onCancelEdit,
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(dimensionResource(CoreR.dimen.fridge_screen_padding)),
                )
            } else {
                RecipeDetailContent(
                    recipe = recipe,
                    match = uiState.match,
                    availableTypeIds = uiState.availableTypeIds,
                    hasInventory = uiState.hasInventory,
                    isDeleting = uiState.isDeleting,
                    onEdit = onStartEdit,
                    onDelete = { showDeleteDialog = true },
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(dimensionResource(CoreR.dimen.fridge_screen_padding)),
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { if (!uiState.isDeleting) showDeleteDialog = false },
            title = { Text(stringResource(R.string.recipe_detail_delete_dialog_title)) },
            text = { Text(stringResource(R.string.recipe_detail_delete_dialog_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete()
                    },
                    enabled = !uiState.isDeleting,
                ) {
                    Text(
                        text = stringResource(
                            if (uiState.isDeleting) R.string.detail_deleting else R.string.detail_delete,
                        ),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteDialog = false },
                    enabled = !uiState.isDeleting,
                ) {
                    Text(stringResource(CoreR.string.common_cancel))
                }
            },
        )
    }
}

@Composable
private fun RecipeDetailContent(
    recipe: RecipeUiModel,
    match: RecipeMatchResult?,
    availableTypeIds: Set<Long>,
    hasInventory: Boolean,
    isDeleting: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(dimensionResource(CoreR.dimen.fridge_screen_padding)),
        verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreR.dimen.fridge_space_12)),
    ) {
        SectionCard(title = stringResource(R.string.recipe_detail_section_recipe)) {
            Text(
                text = recipe.name,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stringResource(
                    R.string.recipe_meta_counts,
                    recipe.ingredients.size,
                    recipe.stepCount,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(
                    top = dimensionResource(CoreR.dimen.fridge_shape_extra_small),
                ),
            )
            if (match != null && match.totalCount > 0) {
                Row(
                    modifier = Modifier.padding(
                        top = dimensionResource(CoreR.dimen.fridge_space_10),
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RecipeMatchBadge(level = match.level)
                    Spacer(modifier = Modifier.width(dimensionResource(CoreR.dimen.fridge_space_8)))
                    Text(
                        text = stringResource(
                            R.string.recipe_detail_match_ready_count,
                            match.availableCount,
                            match.totalCount,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        SectionCard(title = stringResource(R.string.recipe_section_ingredients)) {
            if (!hasInventory) {
                Text(
                    text = stringResource(R.string.recipe_detail_no_ingredients_in_fridge),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(
                        bottom = dimensionResource(CoreR.dimen.fridge_space_8),
                    ),
                )
            }
            if (recipe.ingredients.isEmpty()) {
                Text(
                    text = stringResource(R.string.recipe_detail_no_ingredients),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                recipe.ingredients.forEach { ingredient ->
                    IngredientLine(
                        ingredient = ingredient,
                        available = ingredient.typeId in availableTypeIds,
                    )
                }
            }
        }

        SectionCard(title = stringResource(R.string.recipe_section_steps)) {
            if (recipe.steps.isEmpty()) {
                Text(
                    text = stringResource(R.string.recipe_detail_no_steps),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                recipe.steps.forEachIndexed { index, step ->
                    Row(verticalAlignment = Alignment.Top) {
                        Surface(
                            modifier = Modifier.size(dimensionResource(R.dimen.main_step_number_size)),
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
                        Spacer(modifier = Modifier.width(dimensionResource(CoreR.dimen.fridge_space_10)))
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(dimensionResource(CoreR.dimen.fridge_space_12)),
        ) {
            Button(
                onClick = onEdit,
                enabled = !isDeleting,
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(R.string.detail_edit))
            }
            OutlinedButton(
                onClick = onDelete,
                enabled = !isDeleting,
                modifier = Modifier.weight(1f),
            ) {
                if (isDeleting) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .padding(end = dimensionResource(CoreR.dimen.fridge_space_8))
                            .size(dimensionResource(CoreR.dimen.fridge_space_16)),
                        strokeWidth = dimensionResource(CoreR.dimen.fridge_space_2),
                    )
                }
                Text(
                    stringResource(
                        if (isDeleting) R.string.detail_deleting else R.string.detail_delete,
                    ),
                )
            }
        }

        Text(
            text = stringResource(R.string.recipe_detail_match_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun IngredientLine(
    ingredient: RecipeIngredientUiModel,
    available: Boolean,
) {
    // 已有食材用主题绿，缺少食材用错误红，同时保留文字“已有/缺少”避免只靠颜色传达信息。
    val tint = if (available) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.error
    }
    val chipContainer = if (available) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.errorContainer
    }
    val chipContent = if (available) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onErrorContainer
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = dimensionResource(CoreR.dimen.fridge_space_4)),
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
                color = tint,
            )
            Spacer(modifier = Modifier.width(dimensionResource(CoreR.dimen.fridge_space_8)))
            Column {
                Text(
                    text = ingredient.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (available) FontWeight.Medium else FontWeight.SemiBold,
                    color = tint,
                )
                if (ingredient.category.isNotBlank()) {
                    Text(
                        text = ingredient.category,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = ingredient.quantityLabel,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
            Spacer(modifier = Modifier.size(dimensionResource(CoreR.dimen.fridge_space_4)))
            Surface(
                shape = RoundedCornerShape(dimensionResource(CoreR.dimen.fridge_space_8)),
                color = chipContainer,
                contentColor = chipContent,
            ) {
                Text(
                    text = stringResource(
                        if (available) {
                            R.string.recipe_detail_availability_have
                        } else {
                            R.string.recipe_detail_availability_missing
                        },
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(
                        horizontal = dimensionResource(CoreR.dimen.fridge_space_8),
                        vertical = dimensionResource(CoreR.dimen.fridge_space_2),
                    ),
                )
            }
        }
    }
}
