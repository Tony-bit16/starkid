package com.fridge.main.ui.model

import androidx.annotation.StringRes
import com.fridge.core.domain.date.ExpiryDates
import com.fridge.core.format.formatQuantity as formatCoreQuantity
import com.fridge.main.R
import com.fridge.main.data.local.entity.Ingredient
import com.fridge.main.domain.expiry.ExpiryCalculator
import java.time.LocalDate
import java.time.ZoneId

/**
 * 食材列表/详情页的展示模型。
 *
 * 与 Room 的 [Ingredient] 分开：
 * - Entity 只保存原始字段，保质期天数由入库时间派生；
 * - 本模型承载格式化后的日期、数量、剩余天数和新鲜度状态，UI 不直接做时间/数值计算。
 */
data class IngredientUiModel(
    val id: Long,
    val typeId: Long,
    val name: String,
    val category: String,
    val storedAtMillis: Long,
    val storedAtLabel: String,
    val shelfLifeDays: Int,
    val quantity: Double,
    val unit: String,
    val expiryDateLabel: String,
    val daysLeft: Int,
) {
    val quantityLabel: String get() = "${formatQuantity(quantity)} $unit"

    val status: FreshnessStatus
        get() = when {
            ExpiryCalculator.isExpired(daysLeft) -> FreshnessStatus.EXPIRED
            ExpiryCalculator.isExpiringSoon(daysLeft) -> FreshnessStatus.EXPIRING
            else -> FreshnessStatus.FRESH
        }

    /** 到期文案的资源 id；UI 层用 `stringResource(expiryLabelRes, expiryLabelDays)` 渲染。 */
    @get:StringRes
    val expiryLabelRes: Int
        get() = when {
            daysLeft > 1 -> R.string.ingredient_expiry_days_left
            daysLeft == 1 -> R.string.ingredient_expiry_tomorrow
            daysLeft == 0 -> R.string.ingredient_expiry_today
            else -> R.string.ingredient_expiry_overdue
        }

    /** [expiryLabelRes] 对应的天数参数；“明天/今天到期”没有占位符，多余参数会被格式化器忽略。 */
    val expiryLabelDays: Int
        get() = if (daysLeft > 1) daysLeft else -daysLeft
}

/**
 * Entity → UI 模型。
 *
 * 日期按设备本地时区解释；剩余天数用“本地日历日”相减，避免直接除以
 * 86400000 在夏令时切换日出现 ±1 天误差。
 */
fun Ingredient.toUiModel(today: LocalDate = LocalDate.now()): IngredientUiModel {
    val zoneId = ZoneId.systemDefault()
    val expiryDate = ExpiryCalculator.expiryDate(
        storedAt = storedAt,
        shelfLifeDays = shelfLifeDays,
        zoneId = zoneId,
    )
    val daysLeft = ExpiryCalculator.daysLeft(
        storedAt = storedAt,
        shelfLifeDays = shelfLifeDays,
        today = today,
        zoneId = zoneId,
    )

    return IngredientUiModel(
        id = id,
        typeId = typeId,
        name = name,
        category = category,
        storedAtMillis = storedAt,
        storedAtLabel = ExpiryDates.formatIsoDate(storedAt, zoneId),
        shelfLifeDays = shelfLifeDays,
        quantity = quantity,
        unit = unit,
        expiryDateLabel = ExpiryDates.formatIsoDate(expiryDate),
        daysLeft = daysLeft,
    )
}

/** 数量展示：兼容旧调用，实际格式化规则由 `:core` 统一维护。 */
fun formatQuantity(value: Double): String = formatCoreQuantity(value)
