package com.hush.focus.ui.design

import android.provider.Settings
import android.view.MotionEvent
import android.view.View
import androidx.dynamicanimation.animation.DynamicAnimation
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce

object Springs {
    const val DAMPING_PRESS = 0.85f
    const val DAMPING_ENTER = 0.80f
    const val DAMPING_CELEBRATE = 0.60f
    const val DAMPING_RING = 1.0f

    fun animationsEnabled(view: View): Boolean {
        val scale = runCatching {
            Settings.Global.getFloat(view.context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
        return scale != 0f
    }

    fun spring(
        view: View,
        property: DynamicAnimation.ViewProperty,
        target: Float,
        damping: Float,
        stiffness: Float
    ): SpringAnimation {
        val anim = SpringAnimation(view, property, target)
        anim.spring = SpringForce(target).apply {
            this.dampingRatio = damping
            this.stiffness = stiffness
        }
        anim.start()
        return anim
    }

    fun pressScale(view: View) {
        if (!animationsEnabled(view)) return
        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    v.animate().cancel()
                    spring(v, DynamicAnimation.SCALE_X, 0.97f, DAMPING_PRESS, 1500f)
                    spring(v, DynamicAnimation.SCALE_Y, 0.97f, DAMPING_PRESS, 1500f)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    spring(v, DynamicAnimation.SCALE_X, 1f, DAMPING_PRESS, 1500f)
                    spring(v, DynamicAnimation.SCALE_Y, 1f, DAMPING_PRESS, 1500f)
                }
            }
            false
        }
    }

    fun enterFadeUp(view: View, delayMs: Long = 0L) {
        if (!animationsEnabled(view)) {
            view.alpha = 1f
            view.translationY = 0f
            return
        }
        view.alpha = 0f
        view.translationY = Dimensions.dp(view.context, 12f)
        view.animate()
            .alpha(1f)
            .translationY(0f)
            .setStartDelay(delayMs)
            .setDuration(360)
            .setInterpolator(android.view.animation.PathInterpolator(0.2f, 0f, 0f, 1f))
            .start()
    }

    fun springScale(view: View, from: Float, to: Float, damping: Float = DAMPING_CELEBRATE, stiffness: Float = 200f) {
        if (!animationsEnabled(view)) {
            view.scaleX = to
            view.scaleY = to
            return
        }
        view.scaleX = from
        view.scaleY = from
        spring(view, DynamicAnimation.SCALE_X, to, damping, stiffness)
        spring(view, DynamicAnimation.SCALE_Y, to, damping, stiffness)
    }
}
