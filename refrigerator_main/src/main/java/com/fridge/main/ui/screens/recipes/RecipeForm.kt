package com.fridge.main.ui.screens.recipes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.fridge.core.R as CoreR
import com.fridge.main.R
import com.fridge.main.ui.components.SectionCard

/**
 * 新增/编辑菜谱共用的表单。
 *
 * 只处理输入和字段级错误，不直接访问数据库；保存动作由调用方注入。
 * 食材清单支持动态增加/移除，完全空白的行在提交时会被忽略。
 */
@Composable
fun RecipeForm(
    form: RecipeFormState,
    onFormChange: (RecipeFormState) -> Unit,
    onSubmit: () -> Unit,
    submitLabel: String,
    isSubmitting: Boolean,
    modifier: Modifier = Modifier,
    onCancel: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreR.dimen.fridge_space_12)),
    ) {
        SectionCard(title = stringResource(R.string.form_section_basic_info)) {
            OutlinedTextField(
                value = form.name,
                onValueChange = { value ->
                    onFormChange(form.copy(name = value, nameError = null))
                },
                label = { Text(stringResource(R.string.recipe_form_name_label)) },
                placeholder = { Text(stringResource(R.string.recipe_form_name_placeholder)) },
                singleLine = true,
                isError = form.nameError != null,
                supportingText = form.nameError?.let { { Text(it) } },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        SectionCard(title = stringResource(R.string.recipe_section_ingredients)) {
            if (form.ingredientsError != null) {
                Text(
                    text = form.ingredientsError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            form.ingredients.forEachIndexed { index, ingredient ->
                IngredientRow(
                    index = index,
                    ingredient = ingredient,
                    canRemove = form.ingredients.size > 1,
                    onNameChange = { value ->
                        onFormChange(
                            form.updateIngredient(index) {
                                it.copy(name = value, nameError = null)
                            },
                        )
                    },
                    onQuantityChange = { value ->
                        // 只保留数字与一个小数点，非法字符不会进入校验流程。
                        val filtered = value.filter { it.isDigit() || it == '.' }
                        if (filtered.count { it == '.' } <= 1) {
                            onFormChange(
                                form.updateIngredient(index) {
                                    it.copy(quantity = filtered, quantityError = null)
                                },
                            )
                        }
                    },
                    onUnitChange = { value ->
                        onFormChange(
                            form.updateIngredient(index) {
                                it.copy(unit = value, unitError = null)
                            },
                        )
                    },
                    onRemove = { onFormChange(form.removeIngredient(index)) },
                )
            }

            OutlinedButton(
                onClick = { onFormChange(form.addIngredient()) },
                enabled = form.ingredients.size < MAX_INGREDIENT_ROWS,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.recipe_form_add_ingredient))
            }

            Text(
                text = stringResource(R.string.recipe_form_ingredients_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SectionCard(title = stringResource(R.string.recipe_section_steps)) {
            OutlinedTextField(
                value = form.steps,
                onValueChange = { value ->
                    onFormChange(form.copy(steps = value, stepsError = null))
                },
                label = { Text(stringResource(R.string.recipe_form_steps_label)) },
                placeholder = { Text(stringResource(R.string.recipe_form_steps_placeholder)) },
                minLines = 5,
                maxLines = 10,
                isError = form.stepsError != null,
                supportingText = form.stepsError?.let { { Text(it) } },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = stringResource(R.string.recipe_form_steps_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Button(
            onClick = onSubmit,
            enabled = !isSubmitting,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (isSubmitting) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .padding(end = dimensionResource(CoreR.dimen.fridge_space_8))
                        .size(dimensionResource(CoreR.dimen.fridge_space_16)),
                    strokeWidth = dimensionResource(CoreR.dimen.fridge_space_2),
                )
            }
            Text(submitLabel)
        }

        if (onCancel != null) {
            TextButton(
                onClick = onCancel,
                enabled = !isSubmitting,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(CoreR.string.common_cancel))
            }
        }
    }
}

@Composable
private fun IngredientRow(
    index: Int,
    ingredient: RecipeIngredientForm,
    canRemove: Boolean,
    onNameChange: (String) -> Unit,
    onQuantityChange: (String) -> Unit,
    onUnitChange: (String) -> Unit,
    onRemove: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(dimensionResource(CoreR.dimen.fridge_space_12)),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(CoreR.dimen.fridge_space_8)),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.recipe_form_ingredient_index, index + 1),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onRemove, enabled = canRemove) {
                    Text(stringResource(R.string.recipe_form_remove))
                }
            }

            OutlinedTextField(
                value = ingredient.name,
                onValueChange = onNameChange,
                label = { Text(stringResource(R.string.recipe_form_ingredient_name_label)) },
                placeholder = { Text(stringResource(R.string.recipe_form_ingredient_name_placeholder)) },
                singleLine = true,
                isError = ingredient.nameError != null,
                supportingText = ingredient.nameError?.let { { Text(it) } },
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(dimensionResource(CoreR.dimen.fridge_space_12)),
            ) {
                OutlinedTextField(
                    value = ingredient.quantity,
                    onValueChange = onQuantityChange,
                    label = { Text(stringResource(R.string.recipe_form_quantity_label)) },
                    placeholder = { Text(stringResource(R.string.recipe_form_quantity_placeholder)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = ingredient.quantityError != null,
                    supportingText = ingredient.quantityError?.let { { Text(it) } },
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = ingredient.unit,
                    onValueChange = onUnitChange,
                    label = { Text(stringResource(R.string.recipe_form_unit_label)) },
                    placeholder = { Text(stringResource(R.string.recipe_form_unit_placeholder)) },
                    singleLine = true,
                    isError = ingredient.unitError != null,
                    supportingText = ingredient.unitError?.let { { Text(it) } },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private const val MAX_INGREDIENT_ROWS = 30
