package com.hush.focus.ui.design

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.core.content.ContextCompat
import com.hush.focus.R

class HushCheckbox @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val checkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = ContextCompat.getColor(context, R.color.onAccent)
    }
    private val path = Path()
    private val sizePx = Dimensions.dp(context, 22f)
    private val onColor = ContextCompat.getColor(context, R.color.accent)
    private val offColor = ContextCompat.getColor(context, R.color.textTertiary)

    private var checked = true

    init {
        isClickable = true
        isFocusable = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        contentDescription = context.getString(R.string.login_keep_signed_in)
        setOnClickListener { toggle() }
    }

    var isChecked: Boolean
        get() = checked
        set(value) {
            if (checked == value) return
            checked = value
            invalidate()
            sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_CLICKED)
        }

    fun toggle() {
        isChecked = !isChecked
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val target = sizePx.toInt()
        setMeasuredDimension(resolveSize(target, widthMeasureSpec), resolveSize(target, heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val r = sizePx / 2f
        val cx = width / 2f
        val cy = height / 2f
        if (checked) {
            fillPaint.color = onColor
            canvas.drawCircle(cx, cy, r, fillPaint)
            path.reset()
            path.moveTo(cx - r * 0.42f, cy)
            path.lineTo(cx - r * 0.08f, cy + r * 0.34f)
            path.lineTo(cx + r * 0.46f, cy - r * 0.34f)
            checkPaint.strokeWidth = r * 0.18f
            canvas.drawPath(path, checkPaint)
        } else {
            ringPaint.color = offColor
            ringPaint.strokeWidth = Dimensions.dp(context, 1.2f)
            canvas.drawCircle(cx, cy, r - ringPaint.strokeWidth / 2f, ringPaint)
        }
    }

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.className = "android.widget.CheckBox"
        info.isCheckable = true
        info.isChecked = isChecked
    }
}
