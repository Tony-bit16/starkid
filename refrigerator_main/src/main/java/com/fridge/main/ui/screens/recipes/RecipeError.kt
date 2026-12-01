package com.fridge.main.ui.screens.recipes

import android.content.Context
import com.fridge.core.error.toDataMessage
import com.fridge.main.R
import com.fridge.core.R as CoreR

/**
 * 菜谱页的异常文案适配。
 *
 * 通用 SQLite/校验/记录不存在规则来自 `:core`，菜谱只覆盖“重复食材”冲突文案。
 * `allowedStatePrefixes` 是与 Repository 抛出异常消息前缀对应的逻辑常量，不是界面文案。
 */
internal fun Throwable.toRecipeMessage(context: Context, fallback: String): String = toDataMessage(
    fallback = fallback,
    conflictMessage = context.getString(R.string.recipe_error_conflict),
    databaseMessage = context.getString(CoreR.string.error_database),
    allowedStatePrefixes = listOf("菜谱", "食材"),
)
