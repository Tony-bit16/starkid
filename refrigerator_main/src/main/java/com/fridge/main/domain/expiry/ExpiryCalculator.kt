package com.fridge.main.domain.expiry

import com.fridge.core.domain.date.ExpiryDates
import java.time.LocalDate
import java.time.ZoneId

/**
 * 主 App 的保质期入口。
 *
 * 真正的日历日算法已移动到 `:core` 的 [ExpiryDates]，看板统计复用同一口径；
 * 这里保留原对象名与常量，避免调用方大范围改名，同时作为主 App 的语义收口。
 */
object ExpiryCalculator {

    /** 剩余 0～3 天（含今天到期）统一视为“临期”。 */
    const val EXPIRING_SOON_DAYS = ExpiryDates.DEFAULT_WARNING_DAYS

    fun expiryDate(
        storedAt: Long,
        shelfLifeDays: Int,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): LocalDate = ExpiryDates.expiryDate(storedAt, shelfLifeDays, zoneId)

    fun daysLeft(
        storedAt: Long,
        shelfLifeDays: Int,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Int = ExpiryDates.daysLeft(storedAt, shelfLifeDays, today, zoneId)

    /** 默认 3 天；设置页可传入用户选择的提前天数。 */
    fun isExpiringSoon(
        daysLeft: Int,
        warningDays: Int = EXPIRING_SOON_DAYS,
    ): Boolean = ExpiryDates.isExpiringSoon(daysLeft, warningDays)

    fun isExpired(daysLeft: Int): Boolean = ExpiryDates.isExpired(daysLeft)
}
