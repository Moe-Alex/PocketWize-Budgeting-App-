package com.example.pocketwize

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.example.pocketwize.model.CategoryTotal
import kotlin.math.max

class SpendingGoalsGraphView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var categoryTotals: List<CategoryTotal> = emptyList()
    private var minimumGoal = 0.0
    private var maximumGoal = 0.0
    private var selectedPeriod = ""
    private var selectedIndex = -1

    private val barRects = mutableListOf<RectF>()
    private var onCategoryClick: ((CategoryTotal) -> Unit)? = null

    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(20, 43, 85)
        textSize = 25f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    private val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(90, 90, 90)
        textSize = 18f
        textAlign = Paint.Align.CENTER
    }

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(225, 225, 225)
        strokeWidth = 1.4f
    }

    private val axisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(175, 175, 175)
        strokeWidth = 2f
    }

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(53, 163, 148)
    }

    private val selectedBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(20, 43, 85)
    }

    private val minGoalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(255, 152, 0)
        strokeWidth = 4f
        pathEffect = DashPathEffect(floatArrayOf(14f, 10f), 0f)
    }

    private val maxGoalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(221, 44, 44)
        strokeWidth = 4f
        pathEffect = DashPathEffect(floatArrayOf(14f, 10f), 0f)
    }

    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(45, 45, 45)
        textSize = 22f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    private val categoryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(45, 45, 45)
        textSize = 19f
        textAlign = Paint.Align.CENTER
    }

    private val goalTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(45, 45, 45)
        textSize = 18f
        textAlign = Paint.Align.LEFT
        isFakeBoldText = true
    }

    private val legendTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(60, 60, 60)
        textSize = 18f
        textAlign = Paint.Align.LEFT
    }

    private val noDataPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(90, 90, 90)
        textSize = 23f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    fun setOnCategoryClickListener(listener: (CategoryTotal) -> Unit) {
        onCategoryClick = listener
    }

    fun setGraphData(
        totals: List<CategoryTotal>,
        minGoal: Double,
        maxGoal: Double,
        period: String
    ) {
        categoryTotals = totals.sortedByDescending { it.totalAmount }
        minimumGoal = minGoal
        maximumGoal = maxGoal
        selectedPeriod = period
        selectedIndex = -1
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        barRects.clear()

        if (categoryTotals.isEmpty()) {
            canvas.drawText(
                "No spending data for selected period",
                width / 2f,
                height / 2f,
                noDataPaint
            )
            return
        }

        drawHeader(canvas)

        val left = 65f
        val top = 125f
        val right = width - 35f
        val bottom = height - 115f

        val graphHeight = bottom - top
        val graphWidth = right - left

        val highestCategoryAmount = categoryTotals.maxOfOrNull { it.totalAmount } ?: 0.0
        val highestValue = max(
            max(highestCategoryAmount, maximumGoal),
            minimumGoal
        ).coerceAtLeast(1.0) * 1.15

        drawGrid(canvas, left, top, right, bottom, graphHeight)
        drawGoalLine(canvas, minimumGoal, highestValue, left, right, bottom, graphHeight, "Min", minGoalPaint)
        drawGoalLine(canvas, maximumGoal, highestValue, left, right, bottom, graphHeight, "Max", maxGoalPaint)
        drawBars(canvas, left, bottom, graphHeight, graphWidth, highestValue)
        drawLegend(canvas, left, height - 45f)
    }

    private fun drawHeader(canvas: Canvas) {
        canvas.drawText(
            "Amount spent per category",
            width / 2f,
            36f,
            titlePaint
        )

        canvas.drawText(
            "Period: $selectedPeriod",
            width / 2f,
            62f,
            subtitlePaint
        )

        canvas.drawText(
            "Min: R${String.format("%.0f", minimumGoal)}   |   Max: R${String.format("%.0f", maximumGoal)}",
            width / 2f,
            88f,
            subtitlePaint
        )
    }

    private fun drawGrid(
        canvas: Canvas,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        graphHeight: Float
    ) {
        for (i in 0..4) {
            val y = top + (graphHeight / 4f) * i
            canvas.drawLine(left, y, right, y, gridPaint)
        }

        canvas.drawLine(left, bottom, right, bottom, axisPaint)
    }

    private fun drawGoalLine(
        canvas: Canvas,
        goal: Double,
        highestValue: Double,
        left: Float,
        right: Float,
        bottom: Float,
        graphHeight: Float,
        label: String,
        paint: Paint
    ) {
        if (goal <= 0.0) return

        val y = bottom - ((goal / highestValue) * graphHeight).toFloat()

        canvas.drawLine(left, y, right, y, paint)

        canvas.drawText(
            "$label goal: R${String.format("%.0f", goal)}",
            left + 8f,
            y - 8f,
            goalTextPaint
        )
    }

    private fun drawBars(
        canvas: Canvas,
        left: Float,
        bottom: Float,
        graphHeight: Float,
        graphWidth: Float,
        highestValue: Double
    ) {
        val barWidth = 65f
        val barGap = 45f

        val totalBarsWidth = (categoryTotals.size * barWidth) +
                ((categoryTotals.size - 1) * barGap)

        val startX = left + (graphWidth - totalBarsWidth) / 2f

        categoryTotals.forEachIndexed { index, item ->
            val barHeight = ((item.totalAmount / highestValue) * graphHeight).toFloat()

            val barLeft = startX + index * (barWidth + barGap)
            val barRight = barLeft + barWidth
            val centerX = barLeft + barWidth / 2f
            val barTop = bottom - barHeight

            val rect = RectF(barLeft, barTop, barRight, bottom)
            barRects.add(rect)

            val paint = if (index == selectedIndex) selectedBarPaint else barPaint

            canvas.drawRoundRect(rect, 18f, 18f, paint)

            canvas.drawText(
                "R${String.format("%.0f", item.totalAmount)}",
                centerX,
                barTop - 12f,
                valuePaint
            )

            val categoryName = if (item.categoryName.length > 10) {
                item.categoryName.take(10) + "…"
            } else {
                item.categoryName
            }

            canvas.drawText(
                categoryName,
                centerX,
                bottom + 32f,
                categoryPaint
            )
        }
    }

    private fun drawLegend(
        canvas: Canvas,
        startX: Float,
        y: Float
    ) {
        val itemGap = 145f

        drawLegendItem(canvas, startX, y, Color.rgb(53, 163, 148), "Spending")
        drawLegendItem(canvas, startX + itemGap, y, Color.rgb(255, 152, 0), "Min goal")
        drawLegendItem(canvas, startX + itemGap * 2, y, Color.rgb(221, 44, 44), "Max goal")
    }

    private fun drawLegendItem(
        canvas: Canvas,
        x: Float,
        y: Float,
        color: Int,
        label: String
    ) {
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
        }

        canvas.drawCircle(x, y - 6f, 8f, dotPaint)
        canvas.drawText(label, x + 18f, y, legendTextPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_UP) {
            barRects.forEachIndexed { index, rect ->
                if (rect.contains(event.x, event.y)) {
                    selectedIndex = index
                    invalidate()
                    onCategoryClick?.invoke(categoryTotals[index])
                    return true
                }
            }
        }

        return true
    }
}