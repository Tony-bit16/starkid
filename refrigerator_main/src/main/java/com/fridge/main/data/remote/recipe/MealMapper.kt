package com.fridge.main.data.remote.recipe

import com.fridge.main.data.repository.RecipeDraft
import com.fridge.main.data.repository.RecipeIngredientDraft

/**
 * 在线菜谱 → 本地 Room 写入 DTO。
 *
 * 把中文菜谱数据转换为本地保存格式，保留原始用量文本用于展示。
 */
internal fun OnlineRecipe.toRecipeDraft(): RecipeDraft = RecipeDraft(
    id = null,
    name = name.trim().take(MAX_RECIPE_NAME_LENGTH),
    steps = steps.toSaveSteps(),
    ingredients = ingredients
        .take(MAX_INGREDIENT_COUNT)
        .map { ingredient ->
            RecipeIngredientDraft(
                name = ingredient.name.trim().take(MAX_INGREDIENT_NAME_LENGTH),
                category = "未分类",
                quantity = ingredient.quantity,
                unit = ingredient.unit.trim().take(MAX_UNIT_LENGTH).ifBlank { "适量" },
            )
        },
)

/**
 * 保存到本地时限制步骤总长度。
 */
internal fun List<String>.toSaveSteps(): String {
    val builder = StringBuilder()
    for (step in take(MAX_STEP_COUNT)) {
        val clean = step.trim()
        if (clean.isEmpty()) continue

        val separator = if (builder.isEmpty()) "" else "\n"
        if (builder.length + separator.length + clean.length > MAX_STEPS_LENGTH) break
        builder.append(separator).append(clean)
    }
    return builder.toString()
}

private const val MAX_RECIPE_NAME_LENGTH = 40
private const val MAX_STEP_COUNT = 30
private const val MAX_STEPS_LENGTH = 4_000
private const val MAX_INGREDIENT_COUNT = 30
private const val MAX_INGREDIENT_NAME_LENGTH = 30
private const val MAX_UNIT_LENGTH = 10
