package com.fridge.main.ui.screens.ingredients

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import com.fridge.core.R as CoreR
import com.fridge.main.R
import com.fridge.main.ui.common.ScreenStateContent
import com.fridge.main.ui.components.FreshnessPill
import com.fridge.main.ui.components.LabeledValue
import com.fridge.main.ui.components.SectionCard
import com.fridge.main.ui.model.IngredientUiModel

/**
 * 食材详情页。
 *
 * 读取失败/不存在由 [IngredientDetailUiState.content] 处理；
 * 保存/删除失败通过 Snackbar 提示，不清空已展示的详情。
 */
@Composable
fun IngredientDetailScreen(
    uiState: IngredientDetailUiState,
    onRetry: () -> Unit,
    onStartEdit: () -> Unit,
    onCancelEdit: () -> Unit,
    onFormChange: (IngredientFormState) -> Unit,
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
            emptyTitle = stringResource(R.string.ingredient_detail_empty_title),
            emptyMessage = stringResource(R.string.detail_not_found_message),
            modifier = Modifier.fillMaxSize(),
        ) { item ->
            if (uiState.isEditing) {
                IngredientForm(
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
                IngredientDetailContent(
                    item = item,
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
            title = { Text(stringResource(R.string.ingredient_detail_delete_dialog_title)) },
            text = { Text(stringResource(R.string.ingredient_detail_delete_dialog_message)) },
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
private fun IngredientDetailContent(
    item: IngredientUiModel,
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
        SectionCard(title = stringResource(R.string.form_section_basic_info)) {
            LabeledValue(label = stringResource(R.string.ingredient_form_name_label), value = item.name)
            LabeledValue(label = stringResource(R.string.ingredient_form_category_label), value = item.category)
            LabeledValue(label = stringResource(R.string.ingredient_form_quantity_label), value = item.quantityLabel)
            LabeledValue(label = stringResource(R.string.ingredient_form_stored_at_label), value = item.storedAtLabel)
        }

        SectionCard(title = stringResource(R.string.ingredient_detail_section_expiry)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.ingredient_detail_freshness_label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FreshnessPill(status = item.status)
            }
            LabeledValue(
                label = stringResource(R.string.ingredient_form_shelf_life_label),
                value = stringResource(R.string.ingredient_detail_shelf_life_value, item.shelfLifeDays),
            )
            LabeledValue(label = stringResource(R.string.ingredient_detail_expiry_date_label), value = item.expiryDateLabel)
            LabeledValue(
                label = stringResource(R.string.ingredient_detail_time_left_label),
                value = stringResource(item.expiryLabelRes, item.expiryLabelDays),
            )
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
                Text(stringResource(if (isDeleting) R.string.detail_deleting else R.string.detail_delete))
            }
        }

        Text(
            text = stringResource(R.string.ingredient_detail_reminder_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
