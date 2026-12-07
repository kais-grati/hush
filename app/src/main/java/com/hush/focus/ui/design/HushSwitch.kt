package com.hush.focus.ui.design

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.core.content.ContextCompat
import androidx.dynamicanimation.animation.FloatValueHolder
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce
import com.hush.focus.R
import kotlin.math.roundToInt

/**
 * A small, tactile iOS-style switch: 51 x 31 dp track, 27 dp thumb and a
 * spring that preserves its velocity.
 */
class HushSwitch @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val thumbShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x33000000
    }
    private val thumbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.white)
    }
    private val offColor = ContextCompat.getColor(context, R.color.switchTrackOff)
    private val onColor = ContextCompat.getColor(context, R.color.accent)
    private val trackRect = RectF()

    private var checked = false
    private var fraction = 0f
    private var listener: ((HushSwitch, Boolean) -> Unit)? = null
    private var spring: SpringAnimation? = null

    private val trackHeight = Dimensions.dp(context, 31f)
    private val trackWidth = Dimensions.dp(context, 51f)
    private val thumbSize = Dimensions.dp(context, 27f)
    private val inset = Dimensions.dp(context, 2f)

    init {
        isClickable = true
        isFocusable = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        setOnClickListener { toggle() }
    }

    var isChecked: Boolean
        get() = checked
        set(value) {
            if (checked == value) return
            checked = value
            animateTo(if (value) 1f else 0f)
            sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_CLICKED)
            listener?.invoke(this, value)
        }

    fun setOnCheckedChangeListener(listener: ((HushSwitch, Boolean) -> Unit)?) {
        this.listener = listener
    }

    fun toggle() {
        isChecked = !isChecked
    }

    private fun animateTo(target: Float) {
        spring?.cancel()
        if (!Springs.animationsEnabled(this)) {
            fraction = target
            invalidate()
            return
        }
        val holder = FloatValueHolder(fraction)
        val animation = SpringAnimation(holder).apply {
            spring = SpringForce(target).apply {
                dampingRatio = 0.82f
                stiffness = 520f
            }
            addUpdateListener { _, value, _ ->
                fraction = value.coerceIn(0f, 1f)
                invalidate()
            }
            addEndListener { _, _, _, _ -> fraction = target }
        }
        spring = animation
        animation.start()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = resolveSize(trackWidth.roundToInt(), widthMeasureSpec)
        val height = resolveSize(trackHeight.roundToInt(), heightMeasureSpec)
        setMeasuredDimension(width, height)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        trackRect.set(0f, (h - trackHeight) / 2f, w.toFloat(), (h + trackHeight) / 2f)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val trackColor = blend(offColor, onColor, fraction)
        trackPaint.color = trackColor
        trackPaint.style = Paint.Style.FILL
        val radius = trackRect.height() / 2f
        canvas.drawRoundRect(trackRect, radius, radius, trackPaint)

        val available = width - inset * 2 - thumbSize
        val left = inset + available * fraction
        val top = (height - thumbSize) / 2f
        val cy = top + thumbSize / 2f
        val cx = left + thumbSize / 2f
        canvas.drawCircle(cx, cy + Dimensions.dp(context, 0.5f), thumbSize / 2f + Dimensions.dp(context, 0.5f), thumbShadowPaint)
        canvas.drawCircle(cx, cy, thumbSize / 2f, thumbPaint)
    }

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.className = "android.widget.Switch"
        info.isCheckable = true
        info.isChecked = isChecked
    }

    override fun performClick(): Boolean = super.performClick()

    private fun blend(a: Int, b: Int, t: Float): Int {
        val ar = a shr 16 and 0xFF; val ag = a shr 8 and 0xFF; val ab = a and 0xFF
        val br = b shr 16 and 0xFF; val bg = b shr 8 and 0xFF; val bb = b and 0xFF
        val rr = (ar + (br - ar) * t).roundToInt()
        val rg = (ag + (bg - ag) * t).roundToInt()
        val rb = (ab + (bb - ab) * t).roundToInt()
        return (0xFF shl 24) or (rr shl 16) or (rg shl 8) or rb
    }
}
