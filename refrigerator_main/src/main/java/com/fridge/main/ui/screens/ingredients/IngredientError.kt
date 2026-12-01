package com.fridge.main.ui.screens.ingredients

import android.content.Context
import com.fridge.core.error.toDataMessage
import com.fridge.main.R
import com.fridge.core.R as CoreR

/**
 * 食材页的异常文案适配。
 *
 * SQLite 细节与“记录不存在”的通用规则已下沉到 `:core`，
 * 这里只保留食材业务特有的冲突提示和状态前缀。
 * `allowedStatePrefixes` 是与 Repository 抛出异常消息前缀对应的逻辑常量，不是界面文案。
 */
internal fun Throwable.toIngredientMessage(context: Context, fallback: String): String = toDataMessage(
    fallback = fallback,
    conflictMessage = context.getString(R.string.ingredient_error_conflict),
    databaseMessage = context.getString(CoreR.string.error_database),
    allowedStatePrefixes = listOf("食材", "品类"),
)
