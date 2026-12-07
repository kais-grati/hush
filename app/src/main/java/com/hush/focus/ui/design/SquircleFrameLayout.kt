package com.hush.focus.ui.design

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.widget.FrameLayout
import androidx.core.content.ContextCompat
import com.hush.focus.R

open class SquircleFrameLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private var path: Path = Path()
    private var strokeHalf = 0f

    var cornerRadiusDp: Float = 24f
        set(value) {
            field = value
            rebuild()
        }
    var fillColor: Int = ContextCompat.getColor(context, R.color.surface1)
        set(value) {
            field = value
            fillPaint.color = value
            invalidate()
        }
    var strokeColor: Int = ContextCompat.getColor(context, R.color.hairline)
        set(value) {
            field = value
            strokePaint.color = value
            invalidate()
        }
    var strokeWidthDp: Float = 1f
        set(value) {
            field = value
            strokePaint.strokeWidth = Dimensions.dp(context, value)
            strokeHalf = strokePaint.strokeWidth / 2f
            rebuild()
        }

    init {
        val a = context.obtainStyledAttributes(attrs, R.styleable.SquircleView)
        cornerRadiusDp = a.getDimension(R.styleable.SquircleView_squircleRadius, Dimensions.dp(context, 24f))
                .let { it / context.resources.displayMetrics.density }
        fillColor = a.getColor(R.styleable.SquircleView_squircleFillColor, ContextCompat.getColor(context, R.color.surface1))
        strokeColor = a.getColor(R.styleable.SquircleView_squircleStrokeColor, ContextCompat.getColor(context, R.color.hairline))
        strokeWidthDp = a.getDimension(R.styleable.SquircleView_squircleStrokeWidth, Dimensions.dp(context, 1f))
                .let { it / context.resources.displayMetrics.density }
        val clip = a.getBoolean(R.styleable.SquircleView_squircleClip, true)
        a.recycle()
        fillPaint.color = fillColor
        strokePaint.color = strokeColor
        strokePaint.strokeWidth = Dimensions.dp(context, strokeWidthDp)
        strokeHalf = strokePaint.strokeWidth / 2f
        setWillNotDraw(false)
        if (clip) {
            clipToOutline = true
            outlineProvider = Squircle.outlineProvider { path }
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rebuild()
    }

    private fun rebuild() {
        val inset = if (strokePaint.strokeWidth > 0f) strokeHalf else 0f
        val w = (width - inset * 2).coerceAtLeast(0f)
        val h = (height - inset * 2).coerceAtLeast(0f)
        path = Squircle.path(w, h, Dimensions.dp(context, cornerRadiusDp))
        path.offset(inset, inset)
        invalidateOutline()
        invalidate()
    }

    fun setSquircleColors(fill: Int, stroke: Int) {
        fillColor = fill
        strokeColor = stroke
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!path.isEmpty) {
            if (fillPaint.alpha > 0) canvas.drawPath(path, fillPaint)
            if (strokePaint.alpha > 0 && strokePaint.strokeWidth > 0f) canvas.drawPath(path, strokePaint)
        }
    }
}
