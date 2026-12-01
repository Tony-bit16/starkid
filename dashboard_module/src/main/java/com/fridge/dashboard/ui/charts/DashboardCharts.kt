package com.fridge.dashboard.ui.charts

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.fridge.core.R as CoreR
import com.fridge.core.chart.ChartStyles
import com.fridge.dashboard.R
import com.fridge.dashboard.ui.model.CategoryStat
import com.fridge.dashboard.ui.model.TrendPoint
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry

/**
 * 食材分类占比饼图（MPAndroidChart）。
 *
 * 每个扇区直接标注“分类名称 + 库存条目数”，中心显示总条目数。
 * 基础样式统一走 core 的 [ChartStyles]，这里只组装看板自己的数据集与文案。
 */
@Composable
fun CategoryPieChart(
    stats: List<CategoryStat>,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
    AndroidView(
        modifier = modifier,
        factory = { context ->
            PieChart(context).also { chart ->
                bindPieChart(chart, stats, textColor)
            }
        },
        update = { chart ->
            bindPieChart(chart, stats, textColor)
        },
    )
}

/** 绑定饼图数据；无数据文案与色板分别来自 strings.xml 与 core colors。 */
private fun bindPieChart(chart: PieChart, stats: List<CategoryStat>, textColor: Int) {
    ChartStyles.applyPieBase(
        chart = chart,
        textColor = textColor,
        noDataText = chart.context.getString(R.string.dashboard_chart_no_category),
    )
    chart.centerText = chart.context.getString(
        R.string.dashboard_chart_center_total,
        stats.sumOf { it.count },
    )

    val entries = stats.map { PieEntry(it.count.toFloat(), "${it.name} ${it.count}") }
    val dataSet = PieDataSet(entries, "").apply {
        setColors(*ChartStyles.palette(chart.context))
        sliceSpace = 2f
        selectionShift = 5f
        // 扇区标签已经包含数量，不再在扇区内部重复绘制数值。
        setDrawValues(false)
    }
    chart.data = PieData(dataSet)
    chart.invalidate()
}

/**
 * 近 7 天临期食材数量折线图（MPAndroidChart）。
 *
 * 横轴标签由 [TrendPoint.label] 提供，纵轴从 0 开始（core 统一配置），避免视觉上夸大波动。
 */
@Composable
fun ExpiringTrendChart(
    points: List<TrendPoint>,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
    AndroidView(
        modifier = modifier,
        factory = { context ->
            LineChart(context).also { chart ->
                bindTrendChart(chart, points, textColor)
            }
        },
        update = { chart ->
            bindTrendChart(chart, points, textColor)
        },
    )
}

/** 绑定折线数据；坐标轴/格式化器由 core 统一配置并返回复用。 */
private fun bindTrendChart(chart: LineChart, points: List<TrendPoint>, textColor: Int) {
    val intFormatter = ChartStyles.applyLineBase(
        chart = chart,
        textColor = textColor,
        noDataText = chart.context.getString(R.string.dashboard_chart_no_trend),
        labels = points.map { it.label },
    )

    val lineColor = ContextCompat.getColor(chart.context, CoreR.color.chart_orange)
    val entries = points.mapIndexed { index, point ->
        Entry(index.toFloat(), point.count.toFloat())
    }
    val dataSet = LineDataSet(entries, chart.context.getString(R.string.dashboard_chart_series_expiry)).apply {
        color = lineColor
        setCircleColor(lineColor)
        lineWidth = ChartStyles.LINE_WIDTH
        circleRadius = ChartStyles.CIRCLE_RADIUS
        setDrawCircleHole(true)
        circleHoleColor = ContextCompat.getColor(chart.context, CoreR.color.fridge_white)
        // 每个数据点直接显示具体数值，满足“标注每日具体数值”。
        setDrawValues(true)
        valueTextColor = textColor
        valueTextSize = ChartStyles.TEXT_SIZE_LABEL
        valueFormatter = intFormatter
        // 线性连接避免贝塞尔曲线在 0 附近产生负值视觉误导。
        mode = LineDataSet.Mode.LINEAR
        setDrawFilled(true)
        fillColor = lineColor
        fillAlpha = ChartStyles.FILL_ALPHA
    }
    chart.data = LineData(dataSet).apply {
        setValueTextColor(textColor)
        setValueTextSize(ChartStyles.TEXT_SIZE_LABEL)
    }
    chart.invalidate()
}
