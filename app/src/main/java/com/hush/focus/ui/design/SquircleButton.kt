package com.hush.focus.ui.design

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.MotionEvent
import androidx.appcompat.widget.AppCompatButton
import androidx.core.content.ContextCompat
import com.hush.focus.R

/**
 * A button drawn with continuous-curvature corners. Uses press-scale instead
 * of a ripple, per the Hush design language.
 */
class SquircleButton @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : AppCompatButton(context, attrs, defStyleAttr) {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private var path = Path()
    private var pressed = false
    private var baseFill = ContextCompat.getColor(context, R.color.accent)

    var cornerRadiusDp = 24f
        set(value) { field = value; rebuild() }

    init {
        val a = context.obtainStyledAttributes(attrs, R.styleable.SquircleView)
        cornerRadiusDp = a.getDimension(R.styleable.SquircleView_squircleRadius, Dimensions.dp(context, 24f)) /
                context.resources.displayMetrics.density
        baseFill = a.getColor(R.styleable.SquircleView_squircleFillColor, ContextCompat.getColor(context, R.color.accent))
        val stroke = a.getColor(R.styleable.SquircleView_squircleStrokeColor, ContextCompat.getColor(context, R.color.transparent))
        val strokeWidth = a.getDimension(R.styleable.SquircleView_squircleStrokeWidth, 0f)
        a.recycle()
        fillPaint.color = baseFill
        strokePaint.color = stroke
        strokePaint.strokeWidth = strokeWidth
        setWillNotDraw(false)
        background = null
        stateListAnimator = null
        isAllCaps = false
        gravity = android.view.Gravity.CENTER
        clipToOutline = true
        outlineProvider = Squircle.outlineProvider { path }
        if (Springs.animationsEnabled(this)) Springs.pressScale(this)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rebuild()
    }

    private fun rebuild() {
        path = Squircle.path(width.toFloat(), height.toFloat(), Dimensions.dp(context, cornerRadiusDp))
        invalidateOutline()
        invalidate()
    }

    private fun lighten(color: Int, factor: Float): Int {
        val r = ((color shr 16 and 0xFF) + (255 - (color shr 16 and 0xFF)) * factor).toInt().coerceAtMost(255)
        val g = ((color shr 8 and 0xFF) + (255 - (color shr 8 and 0xFF)) * factor).toInt().coerceAtMost(255)
        val b = ((color and 0xFF) + (255 - (color and 0xFF)) * factor).toInt().coerceAtMost(255)
        return (color and 0xFF000000.toInt()) or (r shl 16) or (g shl 8) or b
    }

    override fun onDraw(canvas: Canvas) {
        fillPaint.color = if (pressed) lighten(baseFill, 0.08f) else baseFill
        if (fillPaint.alpha > 0) canvas.drawPath(path, fillPaint)
        if (strokePaint.alpha > 0 && strokePaint.strokeWidth > 0f) canvas.drawPath(path, strokePaint)
        super.onDraw(canvas)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                pressed = true
                invalidate()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                pressed = false
                invalidate()
            }
        }
        return super.onTouchEvent(event)
    }
}
