package com.fridge.core.domain.date

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * 全项目唯一的保质期日期口径。
 *
 * 入库时间保存为“当地日期 00:00”的时间戳。展示、通知巡检和看板统计都必须：
 * 1. 先还原为设备时区的日历日；
 * 2. 到期日 = 入库日 + 保质期天数；
 * 3. 剩余天数 = 到期日 - 今天。
 *
 * 禁止用 `(expiry - now) / 86_400_000` 直接算天数：夏令时切换日只有 23 小时，
 * 直接除会少算一天。这里统一使用 [ChronoUnit.DAYS] 的日历日差。
 */
object ExpiryDates {

    /** 产品默认在到期前 3 天进入提醒窗口。 */
    const val DEFAULT_WARNING_DAYS = 3

    /** 仅用于展示的日期格式，避免各页面各自 new SimpleDateFormat。 */
    private val ISO_FORMATTER: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val MONTH_DAY_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("M/d")

    /** 把时间戳还原成设备时区下的本地日历日。 */
    fun localDate(
        epochMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): LocalDate = Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate()

    /** 到期日（本地日历日）。 */
    fun expiryDate(
        storedAt: Long,
        shelfLifeDays: Int,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): LocalDate = localDate(storedAt, zoneId).plusDays(shelfLifeDays.toLong())

    /** 剩余天数；负数表示已过期，0 表示今天到期。 */
    fun daysLeft(
        storedAt: Long,
        shelfLifeDays: Int,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Int = ChronoUnit.DAYS.between(
        today,
        expiryDate(storedAt, shelfLifeDays, zoneId),
    ).toInt()

    /** 是否在“提前 warningDays 天”的提醒窗口内；过期不返回 true。 */
    fun isExpiringSoon(
        daysLeft: Int,
        warningDays: Int = DEFAULT_WARNING_DAYS,
    ): Boolean = daysLeft in 0..warningDays.coerceAtLeast(0)

    fun isExpired(daysLeft: Int): Boolean = daysLeft < 0

    /** 两个时间戳是否落在同一个本地日历日；夏令时 23/25 小时日也成立。 */
    fun isSameLocalDay(
        firstMillis: Long,
        secondMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Boolean = localDate(firstMillis, zoneId) == localDate(secondMillis, zoneId)

    /** yyyy-MM-dd，用于表单、CSV 和数据明细。 */
    fun formatIsoDate(
        epochMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): String = formatIsoDate(localDate(epochMillis, zoneId))

    /** 已还原成本地日期的 yyyy-MM-dd。 */
    fun formatIsoDate(date: LocalDate): String = date.format(ISO_FORMATTER)

    /** M/d，用于趋势图横轴等紧凑场景。 */
    fun formatMonthDay(
        date: LocalDate,
    ): String = date.format(MONTH_DAY_FORMATTER)
}
