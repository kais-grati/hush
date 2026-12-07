package com.hush.focus.ui.design

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.hush.focus.R

/** Twenty-four small cells, one per hour of the day. */
class HourHeatmapView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var counts = IntArray(24)
    private val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.textTertiary)
        textSize = Dimensions.sp(context, 10f)
        typeface = ResourcesCompat.getFont(context, R.font.inter_medium)
    }
    private val accent = ContextCompat.getColor(context, R.color.accent)
    private val empty = ContextCompat.getColor(context, R.color.surface2)

    fun setCounts(values: IntArray) {
        counts = if (values.size == 24) values else IntArray(24)
        contentDescription = (0 until 24).joinToString(", ") { "${it}:00, ${counts[it]} pickups" }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val left = paddingLeft.toFloat()
        val top = paddingTop.toFloat() + Dimensions.dp(context, 12f)
        val right = width - paddingRight.toFloat()
        val bottom = height - paddingBottom.toFloat() - Dimensions.dp(context, 18f)
        val gap = Dimensions.dp(context, 3f)
        val cellW = (right - left - gap * 11) / 12f
        val cellH = (bottom - top - gap) / 2f
        val max = (counts.maxOrNull() ?: 0).coerceAtLeast(1)
        for (hour in 0 until 24) {
            val col = hour % 12
            val row = hour / 12
            val l = left + col * (cellW + gap)
            val t = top + row * (cellH + gap)
            val rect = RectF(l, t, l + cellW, t + cellH)
            val ratio = counts[hour].toFloat() / max
            cellPaint.color = if (counts[hour] == 0) empty else blend(empty, accent, 0.35f + ratio * 0.65f)
            val r = Dimensions.dp(context, 4f)
            canvas.drawPath(squircle(rect, r, 5f), cellPaint)
        }
        labelPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("0", left, height - paddingBottom.toFloat(), labelPaint)
        labelPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("6", left + (right - left) * 0.25f, height - paddingBottom.toFloat(), labelPaint)
        canvas.drawText("12", left + (right - left) * 0.5f, height - paddingBottom.toFloat(), labelPaint)
        canvas.drawText("18", left + (right - left) * 0.75f, height - paddingBottom.toFloat(), labelPaint)
        labelPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("24", right, height - paddingBottom.toFloat(), labelPaint)
    }

    private fun squircle(rect: RectF, radius: Float, exponent: Float): Path {
        val p = Path()
        val w = rect.width()
        val h = rect.height()
        val r = radius.coerceAtMost(minOf(w, h) / 2f)
        val power = 2f / exponent
        p.moveTo(rect.left + r, rect.top)
        p.lineTo(rect.right - r, rect.top)
        for (i in 1..8) {
            val t = (i / 8.0) * (Math.PI / 2)
            p.lineTo(
                rect.right - r + r * Math.sin(t).toFloat().pow(power),
                rect.top + r - r * Math.cos(t).toFloat().pow(power)
            )
        }
        p.lineTo(rect.right, rect.bottom - r)
        for (i in 1..8) {
            val t = (i / 8.0) * (Math.PI / 2)
            p.lineTo(
                rect.right - r + r * Math.cos(t).toFloat().pow(power),
                rect.bottom - r + r * Math.sin(t).toFloat().pow(power)
            )
        }
        p.lineTo(rect.left + r, rect.bottom)
        for (i in 1..8) {
            val t = (i / 8.0) * (Math.PI / 2)
            p.lineTo(
                rect.left + r - r * Math.sin(t).toFloat().pow(power),
                rect.bottom - r + r * Math.cos(t).toFloat().pow(power)
            )
        }
        p.lineTo(rect.left, rect.top + r)
        for (i in 1..8) {
            val t = (i / 8.0) * (Math.PI / 2)
            p.lineTo(
                rect.left + r - r * Math.cos(t).toFloat().pow(power),
                rect.top + r - r * Math.sin(t).toFloat().pow(power)
            )
        }
        p.close()
        return p
    }

    private fun blend(a: Int, b: Int, t: Float): Int {
        val ar = a shr 16 and 0xFF; val ag = a shr 8 and 0xFF; val ab = a and 0xFF
        val br = b shr 16 and 0xFF; val bg = b shr 8 and 0xFF; val bb = b and 0xFF
        val r = (ar + (br - ar) * t).toInt()
        val g = (ag + (bg - ag) * t).toInt()
        val bl = (ab + (bb - ab) * t).toInt()
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or bl
    }

    private fun Float.pow(exp: Float): Float = Math.pow(toDouble(), exp.toDouble()).toFloat()
}
