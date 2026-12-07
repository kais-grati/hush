package com.hush.focus.ui.design

import android.graphics.Outline
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import android.view.ViewOutlineProvider
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * Continuous-curvature rounded rectangle. The corners follow a superellipse
 * |x/a|^n + |y/b|^n = 1 with n = 5 instead of circular arcs.
 */
object Squircle {
    const val DEFAULT_EXPONENT = 5f
    private const val CORNER_STEPS = 12

    fun path(width: Float, height: Float, radius: Float, exponent: Float = DEFAULT_EXPONENT): Path {
        val path = Path()
        if (width <= 0f || height <= 0f) return path
        val r = radius.coerceIn(0f, minOf(width, height) / 2f)
        if (r <= 0.5f) {
            path.addRect(0f, 0f, width, height, Path.Direction.CW)
            return path
        }
        val power = 2f / exponent
        fun sx(t: Double) = (sin(t) .toFloat().pow(power))
        fun cx(t: Double) = (cos(t).toFloat().pow(power))

        path.moveTo(r, 0f)
        path.lineTo(width - r, 0f)
        // top-right
        for (i in 1..CORNER_STEPS) {
            val t = (i.toDouble() / CORNER_STEPS) * (PI / 2)
            path.lineTo(width - r + r * sx(t), r - r * cx(t))
        }
        path.lineTo(width, height - r)
        // bottom-right
        for (i in 1..CORNER_STEPS) {
            val t = (i.toDouble() / CORNER_STEPS) * (PI / 2)
            path.lineTo(width - r + r * cx(t), height - r + r * sx(t))
        }
        path.lineTo(r, height)
        // bottom-left
        for (i in 1..CORNER_STEPS) {
            val t = (i.toDouble() / CORNER_STEPS) * (PI / 2)
            path.lineTo(r - r * sx(t), height - r + r * cx(t))
        }
        path.lineTo(0f, r)
        // top-left
        for (i in 1..CORNER_STEPS) {
            val t = (i.toDouble() / CORNER_STEPS) * (PI / 2)
            path.lineTo(r - r * cx(t), r - r * sx(t))
        }
        path.close()
        return path
    }

    fun outlineProvider(pathProvider: () -> Path): ViewOutlineProvider =
        object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                val p = pathProvider()
                if (!p.isEmpty) {
                    outline.setConvexPath(p)
                }
            }
        }

    fun clipOutline(view: View, path: Path) {
        view.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(v: View, outline: Outline) {
                if (!path.isEmpty) outline.setConvexPath(path)
            }
        }
        view.clipToOutline = true
    }

    fun pathFor(view: View, radiusDp: Float): Path =
        path(view.width.toFloat(), view.height.toFloat(), Dimensions.dp(view.context, radiusDp))

    fun bounds(width: Float, height: Float, radius: Float): RectF =
        RectF(0f, 0f, width, height)

    fun fullSquircle(width: Float, height: Float, exponent: Float = DEFAULT_EXPONENT): Path {
        val path = Path()
        val a = width / 2f
        val b = height / 2f
        val power = 2f / exponent
        val steps = 96
        for (i in 0 until steps) {
            val theta = (i.toDouble() / steps) * 2 * PI
            val c = cos(theta).toFloat()
            val s = sin(theta).toFloat()
            val x = a + a * c.sign.pow(power) * kotlin.math.abs(c).pow(power)
            val y = b + b * s.sign.pow(power) * kotlin.math.abs(s).pow(power)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }
}

private val Float.sign: Float get() = if (this < 0f) -1f else 1f
