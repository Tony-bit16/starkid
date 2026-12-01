package com.fridge.core.format

import java.util.Locale

/**
 * 数量展示统一格式。
 *
 * 食材数量允许小数；展示和 CSV 都去掉无意义尾零，
 * 避免同一份库存在列表、详情和导出里出现 1 / 1.00 / 1.0 三种写法。
 */
fun formatQuantity(value: Double): String {
    return String.format(Locale.US, "%.2f", value)
        .trimEnd('0')
        .trimEnd('.')
}
