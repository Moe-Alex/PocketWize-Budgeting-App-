package com.example.pocketwize

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.example.pocketwize.model.CategoryTotal

class SpendingGoalsGraphView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var categoryTotals: List<CategoryTotal> = emptyList()
    private var minimumGoal = 0.0
    private var maximumGoal = 0.0
    private var selectedMonth = ""
    private var selectedIndex = -1

    private val barRects = mutableListOf<RectF>()
    private var onCategoryClick: ((CategoryTotal) -> Unit)? = null

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(232, 232, 232)
        strokeWidth = 1.5f
    }

    private val axisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(200, 200, 200)
        strokeWidth = 2f
    }

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(53, 163, 148)
    }

    private val selectedBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(34, 126, 116)
    }

    private val minPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(255, 152, 0)
        strokeWidth = 4f
    }

    private val maxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(229, 57, 53)
        strokeWidth = 4f
    }

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(70, 70, 70)
        textSize = 22f
        textAlign = Paint.Align.CENTER
    }

    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(45, 45, 45)
        textSize = 23f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(45, 45, 45)
        textSize = 26f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    private val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(95, 95, 95)
        textSize = 21f
        textAlign = Paint.Align.CENTER
    }

    private val goalTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(65, 65, 65)
        textSize = 19f
        textAlign = Paint.Align.LEFT
    }

    fun setOnCategoryClickListener(listener: (CategoryTotal) -> Unit) {
        onCategoryClick = listener
    }

    fun setGraphData(
        totals: List<CategoryTotal>,
        minGoal: Double,
        maxGoal: Double,
        month: String
    ) {
        categoryTotals = totals
        minimumGoal = minGoal
        maximumGoal = maxGoal
        selectedMonth = month
        selectedIndex = -1
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        barRects.clear()

        if (categoryTotals.isEmpty()) {
            canvas.drawText(
                "No spending data to display",
                width / 2f,
                height / 2f,
                titlePaint
            )
            return
        }

        canvas.drawText(
            "Goals for: $selectedMonth",
            width / 2f,
            38f,
            titlePaint
        )

        canvas.drawText(
            "Min R${String.format("%.0f", minimumGoal)}  •  Max R${String.format("%.0f", maximumGoal)}",
            width / 2f,
            68f,
            subtitlePaint
        )

        val left = 45f
        val top = 95f
        val right = width - 30f
        val bottom = height - 70f

        val graphHeight = bottom - top
        val graphWidth = right - left

        val highestValue = maxOf(
            categoryTotals.maxOf { it.totalAmount },
            minimumGoal,
            maximumGoal,
            1.0
        ) * 1.15

        for (i in 0..4) {
            val y = top + (graphHeight / 4f) * i
            canvas.drawLine(left, y, right, y, gridPaint)
        }

        canvas.drawLine(left, bottom, right, bottom, axisPaint)

        drawGoalLine(canvas, minimumGoal, highestValue, left, right, bottom, graphHeight, "Min")
        drawGoalLine(canvas, maximumGoal, highestValue, left, right, bottom, graphHeight, "Max")

        val barSpace = graphWidth / categoryTotals.size
        val barWidth = minOf(barSpace * 0.48f, 78f)

        categoryTotals.forEachIndexed { index, item ->
            val barHeight = ((item.totalAmount / highestValue) * graphHeight).toFloat()

            val centerX = left + index * barSpace + barSpace / 2f
            val barLeft = centerX - barWidth / 2f
            val barTop = bottom - barHeight
            val barRight = centerX + barWidth / 2f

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
                bottom + 34f,
                labelPaint
            )
        }
    }

    private fun drawGoalLine(
        canvas: Canvas,
        goal: Double,
        highestValue: Double,
        left: Float,
        right: Float,
        bottom: Float,
        graphHeight: Float,
        label: String
    ) {
        if (goal <= 0.0) return

        val y = bottom - ((goal / highestValue) * graphHeight).toFloat()
        val paint = if (label == "Min") minPaint else maxPaint

        canvas.drawLine(left, y, right, y, paint)

        val labelY = if (label == "Max") y + 20f else y - 8f

        canvas.drawText(
            label,
            left + 4f,
            labelY,
            goalTextPaint
        )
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