package com.hush.focus.ui.design

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.hush.focus.R

data class DayBar(val label: String, val minutes: Int, val isToday: Boolean)

/** Seven quiet bars, drawn without a chart library. */
class WeeklyBarsView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var bars: List<DayBar> = emptyList()
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.textTertiary)
        textAlign = Paint.Align.CENTER
        textSize = Dimensions.sp(context, 10f)
        typeface = ResourcesCompat.getFont(context, R.font.inter_medium)
    }
    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.textSecondary)
        textAlign = Paint.Align.CENTER
        textSize = Dimensions.sp(context, 10f)
        typeface = ResourcesCompat.getFont(context, R.font.inter_regular)
    }
    private val baselinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.hairline)
        strokeWidth = Dimensions.dp(context, 1f)
    }
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.hairline)
        strokeWidth = Dimensions.dp(context, 0.6f)
        alpha = 120
    }
    private val accent = ContextCompat.getColor(context, R.color.accent)
    private val idle = ContextCompat.getColor(context, R.color.textTertiary)

    fun setData(data: List<DayBar>) {
        bars = data
        contentDescription = data.joinToString(", ") { "${it.label}: ${it.minutes} minutes" }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (bars.isEmpty()) return
        val left = paddingLeft.toFloat()
        val right = width - paddingRight.toFloat()
        val bottom = height - paddingBottom - Dimensions.dp(context, 24f)
        val top = paddingTop + Dimensions.dp(context, 22f)
        val slot = (right - left) / bars.size
        val barWidth = Dimensions.dp(context, 7f)
        val max = (bars.maxOfOrNull { it.minutes } ?: 0).coerceAtLeast(1)
        val radius = barWidth / 2f

        for (grid in 1..3) {
            val y = bottom - (bottom - top) * grid / 4f
            canvas.drawLine(left, y, right, y, gridPaint)
        }
        canvas.drawLine(left, bottom, right, bottom, baselinePaint)

        for ((i, bar) in bars.withIndex()) {
            val cx = left + slot * (i + 0.5f)
            val h = (bottom - top) * (bar.minutes.toFloat() / max)
            if (bar.minutes > 0) {
                barPaint.color = if (bar.isToday) accent else idle
                barPaint.alpha = if (bar.isToday) 255 else 150
                val barPath = Path().apply {
                    addRoundRect(
                        cx - barWidth / 2,
                        bottom - h,
                        cx + barWidth / 2,
                        bottom,
                        radius,
                        radius,
                        Path.Direction.CW
                    )
                }
                canvas.drawPath(barPath, barPaint)
                canvas.drawText(
                    bar.minutes.toString(),
                    cx,
                    (bottom - h - Dimensions.dp(context, 7f)).coerceAtLeast(top - Dimensions.dp(context, 8f)),
                    valuePaint
                )
            }
            canvas.drawText(
                bar.label,
                cx,
                height - paddingBottom.toFloat(),
                labelPaint
            )
        }
    }
}
