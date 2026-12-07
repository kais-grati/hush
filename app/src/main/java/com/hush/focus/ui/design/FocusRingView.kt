package com.hush.focus.ui.design

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import androidx.dynamicanimation.animation.DynamicAnimation
import androidx.dynamicanimation.animation.FloatValueHolder
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce
import com.hush.focus.R

/**
 * Timer ring drawn on a single Canvas. Only the arc is invalidated as the
 * value moves; the digits live in a separate TextView.
 */
open class FocusRingView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = ContextCompat.getColor(context, R.color.ringTrack)
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val rect = RectF()

    private val accent = ContextCompat.getColor(context, R.color.accent)
    private val alert = ContextCompat.getColor(context, R.color.alert)
    private val textPrimary = ContextCompat.getColor(context, R.color.textPrimary)

    private var displayProgress = 1f
    private var targetProgress = 1f
    private var spring: SpringAnimation? = null
    private var alertMode = false

    var strokeWidthDp = 4.5f
        set(value) {
            field = value
            val px = Dimensions.dp(context, value)
            trackPaint.strokeWidth = px
            progressPaint.strokeWidth = px
            glowPaint.strokeWidth = px * 2.6f
            invalidate()
        }

    /** Progress from 0 (empty) to 1 (full). */
    var progress: Float
        get() = targetProgress
        set(value) {
            targetProgress = value.coerceIn(0f, 1f)
            displayProgress = targetProgress
            spring?.cancel()
            invalidate()
        }

    init {
        strokeWidthDp = 4.5f
        progressPaint.color = accent
        glowPaint.color = withAlpha(accent, 18)
        headPaint.color = context.getColor(R.color.accentBright)
        setWillNotDraw(false)
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
    }

    fun setAlertMode(enabled: Boolean) {
        if (alertMode == enabled) return
        alertMode = enabled
        val color = if (enabled) alert else accent
        progressPaint.color = color
        glowPaint.color = withAlpha(color, 18)
        headPaint.color = if (enabled) color else ContextCompat.getColor(context, R.color.accentBright)
        invalidate()
    }

    fun setProgressAnimated(value: Float, damping: Float = Springs.DAMPING_RING) {
        targetProgress = value.coerceIn(0f, 1f)
        if (!Springs.animationsEnabled(this)) {
            displayProgress = targetProgress
            invalidate()
            return
        }
        spring?.cancel()
        val holder = FloatValueHolder(displayProgress)
        val s = SpringAnimation(holder)
        s.spring = SpringForce(targetProgress).apply {
            dampingRatio = damping
            stiffness = 200f
        }
        s.addUpdateListener { _, v, _ ->
            displayProgress = v.coerceIn(0f, 1f)
            invalidate()
        }
        s.addEndListener { _, _, _, _ -> displayProgress = targetProgress }
        spring = s
        s.start()
    }

    fun snapTo(value: Float) {
        spring?.cancel()
        targetProgress = value.coerceIn(0f, 1f)
        displayProgress = targetProgress
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val inset = strokeWidthDp * context.resources.displayMetrics.density * 1.4f + Dimensions.dp(context, 8f)
        rect.set(inset, inset, w - inset, h - inset)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (rect.isEmpty) return
        canvas.drawOval(rect, trackPaint)
        if (displayProgress > 0.001f) {
            val sweep = 360f * displayProgress
            canvas.drawArc(rect, -90f, sweep, false, glowPaint)
            canvas.drawArc(rect, -90f, sweep, false, progressPaint)
            // Small head highlight, unless almost full (would look like a seam).
            if (displayProgress < 0.995f) {
                val angle = Math.toRadians((-90f + sweep).toDouble())
                val cx = rect.centerX() + (rect.width() / 2f) * Math.cos(angle).toFloat()
                val cy = rect.centerY() + (rect.height() / 2f) * Math.sin(angle).toFloat()
                canvas.drawCircle(cx, cy, strokeWidthDp * context.resources.displayMetrics.density * 0.38f, headPaint)
            }
        }
        if (!isEnabled) {
            progressPaint.alpha = 100
            canvas.drawOval(rect, progressPaint)
            progressPaint.alpha = 255
        }
    }

    private fun withAlpha(color: Int, alpha: Int): Int = (color and 0x00FFFFFF) or (alpha shl 24)

    fun colorForState(alertEnabled: Boolean): Int = if (alertEnabled) alert else accent

    override fun onDetachedFromWindow() {
        spring?.cancel()
        super.onDetachedFromWindow()
    }

    companion object {
        @Suppress("unused")
        val DAMPING = Springs.DAMPING_RING
    }
}
