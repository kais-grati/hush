package com.hush.focus.ui.design

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.content.ContextCompat
import com.hush.focus.R

class SquircleTextView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : AppCompatTextView(context, attrs, defStyleAttr) {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private var path = Path()

    var cornerRadiusDp = 16f
        set(value) { field = value; rebuild() }
    var fillColor = ContextCompat.getColor(context, R.color.surface1)
        set(value) { field = value; fillPaint.color = value; invalidate() }
    var strokeColor = ContextCompat.getColor(context, R.color.hairline)
        set(value) { field = value; strokePaint.color = value; invalidate() }
    var strokeWidthDp = 1f
        set(value) {
            field = value
            strokePaint.strokeWidth = Dimensions.dp(context, value)
            rebuild()
        }

    init {
        val a = context.obtainStyledAttributes(attrs, R.styleable.SquircleView)
        cornerRadiusDp = a.getDimension(R.styleable.SquircleView_squircleRadius, Dimensions.dp(context, 16f)) /
                context.resources.displayMetrics.density
        fillColor = a.getColor(R.styleable.SquircleView_squircleFillColor, ContextCompat.getColor(context, R.color.transparent))
        strokeColor = a.getColor(R.styleable.SquircleView_squircleStrokeColor, ContextCompat.getColor(context, R.color.transparent))
        strokeWidthDp = a.getDimension(R.styleable.SquircleView_squircleStrokeWidth, Dimensions.dp(context, 1f)) /
                context.resources.displayMetrics.density
        a.recycle()
        fillPaint.color = fillColor
        strokePaint.color = strokeColor
        strokePaint.strokeWidth = Dimensions.dp(context, strokeWidthDp)
        setWillNotDraw(false)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rebuild()
    }

    private fun rebuild() {
        val inset = if (strokePaint.strokeWidth > 0f) strokePaint.strokeWidth / 2f else 0f
        path = Squircle.path(
            (width - inset * 2).coerceAtLeast(0f),
            (height - inset * 2).coerceAtLeast(0f),
            Dimensions.dp(context, cornerRadiusDp)
        )
        path.offset(inset, inset)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        if (fillPaint.alpha > 0) canvas.drawPath(path, fillPaint)
        if (strokePaint.alpha > 0) canvas.drawPath(path, strokePaint)
        super.onDraw(canvas)
    }
}
