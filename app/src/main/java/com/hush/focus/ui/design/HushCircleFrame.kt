package com.hush.focus.ui.design

import android.content.Context
import android.graphics.Canvas
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import androidx.core.content.ContextCompat
import com.hush.focus.R

/** A true circular container for play buttons, avatars and small controls. */
class HushCircleFrame @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val rect = RectF()

    var fillColor = ContextCompat.getColor(context, R.color.surface1)
        set(value) {
            field = value
            fillPaint.color = value
            invalidate()
        }

    var strokeColor = ContextCompat.getColor(context, R.color.transparent)
        set(value) {
            field = value
            strokePaint.color = value
            invalidate()
        }

    var strokeWidthDp = 0f
        set(value) {
            field = value
            strokePaint.strokeWidth = Dimensions.dp(context, value)
            invalidate()
        }

    init {
        val a = context.obtainStyledAttributes(attrs, R.styleable.SquircleView)
        fillColor = a.getColor(
            R.styleable.SquircleView_squircleFillColor,
            ContextCompat.getColor(context, R.color.surface1)
        )
        strokeColor = a.getColor(
            R.styleable.SquircleView_squircleStrokeColor,
            ContextCompat.getColor(context, R.color.transparent)
        )
        strokeWidthDp = a.getDimension(R.styleable.SquircleView_squircleStrokeWidth, 0f) /
            context.resources.displayMetrics.density
        a.recycle()
        fillPaint.color = fillColor
        strokePaint.color = strokeColor
        strokePaint.strokeWidth = Dimensions.dp(context, strokeWidthDp)
        setWillNotDraw(false)
        clipToOutline = true
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setOval(0, 0, view.width, view.height)
            }
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        rect.set(0f, 0f, width.toFloat(), height.toFloat())
        if (fillPaint.alpha > 0) canvas.drawOval(rect, fillPaint)
        if (strokePaint.alpha > 0 && strokePaint.strokeWidth > 0f) {
            val inset = strokePaint.strokeWidth / 2f
            rect.inset(inset, inset)
            canvas.drawOval(rect, strokePaint)
        }
    }
}
