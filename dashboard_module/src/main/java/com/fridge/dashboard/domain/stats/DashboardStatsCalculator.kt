package com.fridge.dashboard.domain.stats

import com.fridge.core.domain.date.ExpiryDates
import com.fridge.dashboard.data.model.DashboardIngredient
import com.fridge.dashboard.ui.model.CategoryStat
import com.fridge.dashboard.ui.model.DashboardStats
import com.fridge.dashboard.ui.model.TrendPoint
import java.time.LocalDate
import java.time.ZoneId

/**
 * 看板统计口径。
 *
 * 日期计算复用 `:core` 的 [ExpiryDates]，与主 App/Worker 保持同一套本地日历日算法。
 * 不把 quantity 直接相加：不同食材单位不同（kg、L、个、包），相加没有业务意义。
 */
object DashboardStatsCalculator {

    const val EXPIRING_SOON_DAYS = ExpiryDates.DEFAULT_WARNING_DAYS

    /** 趋势图统计今天起未来 7 天（含今天）。 */
    const val TREND_DAYS = 7

    fun calculate(
        ingredients: List<DashboardIngredient>,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): DashboardStats {
        val daysLeftList = ingredients.map { daysLeft(it, today, zoneId) }
        val categoryCounts = ingredients
            .groupingBy { it.category.ifBlank { "未分类" } }
            .eachCount()

        // 先按到期日聚合，再映射到今天起 7 个连续日期；没有食材的日期补 0。
        val expiryCounts = ingredients
            .groupingBy { expiryDate(it, zoneId) }
            .eachCount()
        val trend = (0 until TREND_DAYS).map { offset ->
            val date = today.plusDays(offset.toLong())
            TrendPoint(
                label = ExpiryDates.formatMonthDay(date),
                count = expiryCounts[date] ?: 0,
            )
        }

        return DashboardStats(
            totalCount = ingredients.size,
            expiringCount = daysLeftList.count { it in 0..EXPIRING_SOON_DAYS },
            expiredCount = daysLeftList.count { it < 0 },
            categories = categoryCounts
                .map { (category, count) -> CategoryStat(name = category, count = count) }
                .sortedWith(compareByDescending<CategoryStat> { it.count }.thenBy { it.name }),
            trend = trend,
        )
    }

    /** 返回剩余天数；负数表示已经过期。 */
    fun daysLeft(
        ingredient: DashboardIngredient,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Int = ExpiryDates.daysLeft(
        storedAt = ingredient.storedAt,
        shelfLifeDays = ingredient.shelfLifeDays,
        today = today,
        zoneId = zoneId,
    )

    /** 返回到期日的本地日期，便于后续导出或详情展示复用。 */
    fun expiryDate(
        ingredient: DashboardIngredient,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): LocalDate = ExpiryDates.expiryDate(
        storedAt = ingredient.storedAt,
        shelfLifeDays = ingredient.shelfLifeDays,
        zoneId = zoneId,
    )
}
