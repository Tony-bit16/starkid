package com.fridge.core.chart

import android.content.Context
import androidx.core.content.ContextCompat
import com.fridge.core.R
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.formatter.ValueFormatter
import kotlin.math.roundToInt

/**
 * MPAndroidChart 统一渲染工具。
 *
 * 主 App 与伴生看板的图表在这里共享同一套样式配置：色板、坐标轴与图例开关、
 * 无数据文案位置等，避免各页面各自配置导致风格漂移；业务方只负责组装数据集。
 * 文案一律由调用方从 strings.xml 传入，工具类本身不持有用户可见字符串。
 */
object ChartStyles {

    /** 图表标签 / 数值 / 坐标轴统一字号（MPAndroidChart 内部单位为 dp）。 */
    const val TEXT_SIZE_LABEL = 10f

    /** 饼图中心汇总文案字号。 */
    const val TEXT_SIZE_CENTER = 15f

    /** 折线线宽与数据点半径。 */
    const val LINE_WIDTH = 2.5f
    const val CIRCLE_RADIUS = 4f

    /** 折线填充透明度（0-255）：浅色填充只用于增强趋势可读性。 */
    const val FILL_ALPHA = 36

    /** 饼图环心半径百分比（外环与透明圈）。 */
    const val PIE_HOLE_RADIUS = 52f
    const val PIE_TRANSPARENT_CIRCLE_RADIUS = 58f

    /**
     * 图表色板：按 core colors 顺序读取，保证两个 App 的图表颜色语义一致。
     * 分类超过色板长度时由 MPAndroidChart 循环取色。
     */
    fun palette(context: Context): IntArray = intArrayOf(
        ContextCompat.getColor(context, R.color.chart_green),
        ContextCompat.getColor(context, R.color.chart_orange),
        ContextCompat.getColor(context, R.color.chart_blue),
        ContextCompat.getColor(context, R.color.chart_red),
        ContextCompat.getColor(context, R.color.chart_gray),
        ContextCompat.getColor(context, R.color.chart_teal),
        ContextCompat.getColor(context, R.color.chart_purple),
        ContextCompat.getColor(context, R.color.chart_brown),
        ContextCompat.getColor(context, R.color.chart_yellow),
    )

    /** 整数值格式化器：图表数据均为“条目数”，不显示小数。 */
    fun intFormatter(): ValueFormatter = object : ValueFormatter() {
        override fun getFormattedValue(value: Float): String = value.roundToInt().toString()
    }

    /**
     * 饼图基础配置：无描述、无图例、无交互、空心环样式。
     *
     * @param textColor 标签与中心文案颜色，调用方从 MaterialTheme 取；
     * @param noDataText 无数据文案，调用方用 `context.getString(R.string.…)` 传入。
     */
    fun applyPieBase(chart: PieChart, textColor: Int, noDataText: String) {
        chart.description.isEnabled = false
        chart.setUsePercentValues(false)
        chart.setDrawEntryLabels(true)
        chart.setEntryLabelColor(textColor)
        chart.setEntryLabelTextSize(TEXT_SIZE_LABEL)
        chart.setHoleColor(ContextCompat.getColor(chart.context, R.color.chart_hole_transparent))
        chart.setHoleRadius(PIE_HOLE_RADIUS)
        chart.setTransparentCircleRadius(PIE_TRANSPARENT_CIRCLE_RADIUS)
        chart.setCenterTextSize(TEXT_SIZE_CENTER)
        chart.setCenterTextColor(textColor)
        // 扇区文字已带分类名与数量，关闭图例避免重复信息挤占空间。
        chart.legend.isEnabled = false
        chart.setTouchEnabled(false)
        chart.setRotationEnabled(false)
        chart.isHighlightPerTapEnabled = false
        chart.setExtraOffsets(6f, 6f, 6f, 6f)
        chart.setNoDataText(noDataText)
    }

    /**
     * 折线图基础配置：只保留从 0 开始的左轴、底部类目标签轴，关闭全部交互。
     *
     * 纵轴从 0 开始是刻意设计，避免视觉上夸大波动；
     * 返回整数格式化器供数据集复用，保证坐标轴与数据点标注口径一致。
     */
    fun applyLineBase(
        chart: LineChart,
        textColor: Int,
        noDataText: String,
        labels: List<String>,
    ): ValueFormatter {
        chart.description.isEnabled = false
        chart.legend.isEnabled = false
        chart.setTouchEnabled(false)
        chart.setScaleEnabled(false)
        chart.setPinchZoom(false)
        chart.isDoubleTapToZoomEnabled = false
        chart.setNoDataText(noDataText)
        chart.setExtraOffsets(4f, 8f, 12f, 8f)

        val formatter = intFormatter()
        chart.axisRight.isEnabled = false
        chart.axisLeft.axisMinimum = 0f
        chart.axisLeft.granularity = 1f
        chart.axisLeft.textColor = textColor
        chart.axisLeft.textSize = TEXT_SIZE_LABEL
        chart.axisLeft.setDrawAxisLine(false)
        chart.axisLeft.gridColor = ContextCompat.getColor(chart.context, R.color.chart_grid)
        chart.axisLeft.valueFormatter = formatter

        chart.xAxis.position = XAxis.XAxisPosition.BOTTOM
        chart.xAxis.setDrawGridLines(false)
        chart.xAxis.setDrawAxisLine(false)
        chart.xAxis.granularity = 1f
        chart.xAxis.labelCount = labels.size
        chart.xAxis.textColor = textColor
        chart.xAxis.textSize = TEXT_SIZE_LABEL
        chart.xAxis.setAvoidFirstLastClipping(true)
        chart.xAxis.valueFormatter = IndexAxisValueFormatter(labels)
        return formatter
    }
}
