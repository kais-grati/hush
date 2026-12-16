package com.hush.focus.ui.design;

import android.provider.Settings;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.PathInterpolator;

import androidx.dynamicanimation.animation.DynamicAnimation;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

/**
 * Shared spring and fade motion helpers.
 */
public final class Springs {

    public static final float DAMPING_PRESS = 0.85f;
    public static final float DAMPING_ENTER = 0.80f;
    public static final float DAMPING_CELEBRATE = 0.60f;
    public static final float DAMPING_RING = 1.0f;

    private Springs() {
    }



    /**
     * Animations enabled.
     *
     * @param view target view
     * @return true when the condition holds
     */
    public static boolean animationsEnabled(View view) {
        float scale;
        try {
            scale = Settings.Global.getFloat(
                    view.getContext().getContentResolver(),
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1f
            );
        } catch (RuntimeException e) {
            scale = 1f;
        }
        return scale != 0f;
    }



    /**
     * Creates a spring animation for the given property.
     *
     * @param view target view
     * @param property the property
     * @param target the target
     * @param damping the damping
     * @param stiffness the stiffness
     * @return the resulting value
     */
    public static SpringAnimation spring(
            View view,
            DynamicAnimation.ViewProperty property,
            float target,
            float damping,
            float stiffness
    ) {
        SpringAnimation anim = new SpringAnimation(view, property, target);
        SpringForce force = new SpringForce(target);
        force.setDampingRatio(damping);
        force.setStiffness(stiffness);
        anim.setSpring(force);
        anim.start();
        return anim;
    }



    /**
     * Press scale.
     *
     * @param view target view
     */
    public static void pressScale(final View view) {
        if (!animationsEnabled(view)) {
            return;
        }
        view.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    v.animate().cancel();
                    spring(v, DynamicAnimation.SCALE_X, 0.97f, DAMPING_PRESS, 1500f);
                    spring(v, DynamicAnimation.SCALE_Y, 0.97f, DAMPING_PRESS, 1500f);
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    spring(v, DynamicAnimation.SCALE_X, 1f, DAMPING_PRESS, 1500f);
                    spring(v, DynamicAnimation.SCALE_Y, 1f, DAMPING_PRESS, 1500f);
                    break;
                default:
                    break;
            }
            return false;
        });
    }

    public static void enterFadeUp(View view) {
        enterFadeUp(view, 0L);
    }



    /**
     * Enter fade up.
     *
     * @param view target view
     * @param delayMs the delay ms
     */
    public static void enterFadeUp(View view, long delayMs) {
        if (!animationsEnabled(view)) {
            view.setAlpha(1f);
            view.setTranslationY(0f);
            return;
        }
        view.setAlpha(0f);
        view.setTranslationY(Dimensions.dp(view.getContext(), 12f));
        view.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(delayMs)
                .setDuration(360)
                .setInterpolator(new PathInterpolator(0.2f, 0f, 0f, 1f))
                .start();
    }



    /**
     * Spring scale.
     *
     * @param view target view
     * @param from the from
     * @param to the to
     */
    public static void springScale(View view, float from, float to) {
        springScale(view, from, to, DAMPING_CELEBRATE, 200f);
    }



    /**
     * Spring scale.
     *
     * @param view target view
     * @param from the from
     * @param to the to
     * @param damping the damping
     * @param stiffness the stiffness
     */
    public static void springScale(View view, float from, float to, float damping, float stiffness) {
        if (!animationsEnabled(view)) {
            view.setScaleX(to);
            view.setScaleY(to);
            return;
        }
        view.setScaleX(from);
        view.setScaleY(from);
        spring(view, DynamicAnimation.SCALE_X, to, damping, stiffness);
        spring(view, DynamicAnimation.SCALE_Y, to, damping, stiffness);
    }
}
