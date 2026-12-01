package com.fridge.main.ui.model

import androidx.annotation.StringRes
import com.fridge.main.R

/**
 * 食材新鲜度，用于界面状态色与筛选展示。
 *
 * 剩余天数由 `IngredientUiModel` 根据入库日期与保质期计算。
 */
enum class FreshnessStatus(@StringRes val labelRes: Int) {
    FRESH(R.string.freshness_fresh),
    EXPIRING(R.string.freshness_expiring),
    EXPIRED(R.string.freshness_expired),
}
