package com.hush.focus.ui.design;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.core.content.ContextCompat;
import androidx.dynamicanimation.animation.FloatValueHolder;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import com.hush.focus.R;

/**
 * Timer ring drawn on a single Canvas. Only the arc is invalidated as the value moves; the digits
 * live in a separate TextView.
 */
public class FocusRingView extends View {

    public static final float DAMPING = Springs.DAMPING_RING;

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint headPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    private final int accent = ContextCompat.getColor(getContext(), R.color.accent);
    private final int alert = ContextCompat.getColor(getContext(), R.color.alert);

    private float displayProgress = 1f;
    private float targetProgress = 1f;
    private SpringAnimation spring = null;
    private boolean alertMode = false;

    private float strokeWidthDp = 4.5f;

    public FocusRingView(Context context) {
        this(context, null);
    }



    /**
     * Creates a new FocusRingView instance.
     *
     * @param context application context
     * @param attrs the attrs
     */
    public FocusRingView(Context context, AttributeSet attrs) {
        super(context, attrs);

        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeCap(Paint.Cap.ROUND);
        trackPaint.setColor(ContextCompat.getColor(context, R.color.ringTrack));
        glowPaint.setStyle(Paint.Style.STROKE);
        glowPaint.setStrokeCap(Paint.Cap.ROUND);
        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeCap(Paint.Cap.ROUND);
        headPaint.setStyle(Paint.Style.FILL);

        setStrokeWidthDp(4.5f);
        progressPaint.setColor(accent);
        glowPaint.setColor(withAlpha(accent, 18));
        headPaint.setColor(ContextCompat.getColor(context, R.color.accentBright));
        setWillNotDraw(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }

    public float getStrokeWidthDp() {
        return strokeWidthDp;
    }



    /**
     * Sets stroke width dp.
     *
     * @param value value to apply
     */
    public void setStrokeWidthDp(float value) {
        strokeWidthDp = value;
        float px = Dimensions.dp(getContext(), value);
        trackPaint.setStrokeWidth(px);
        progressPaint.setStrokeWidth(px);
        glowPaint.setStrokeWidth(px * 2.6f);
        invalidate();
    }



    /**
     * Progress from 0 (empty) to 1 (full).
     *
     * @return the numeric result
     */
    public float getProgress() {
        return targetProgress;
    }



    /**
     * Sets progress.
     *
     * @param value value to apply
     */
    public void setProgress(float value) {
        targetProgress = Math.max(0f, Math.min(value, 1f));
        displayProgress = targetProgress;
        if (spring != null) {
            spring.cancel();
        }
        invalidate();
    }



    /**
     * Sets alert mode.
     *
     * @param enabled whether the feature is enabled
     */
    public void setAlertMode(boolean enabled) {
        if (alertMode == enabled) {
            return;
        }
        alertMode = enabled;
        int color = enabled ? alert : accent;
        progressPaint.setColor(color);
        glowPaint.setColor(withAlpha(color, 18));
        headPaint.setColor(
                enabled ? color : ContextCompat.getColor(getContext(), R.color.accentBright)
        );
        invalidate();
    }

    public void setProgressAnimated(float value) {
        setProgressAnimated(value, Springs.DAMPING_RING);
    }



    /**
     * Sets progress animated.
     *
     * @param value value to apply
     * @param damping the damping
     */
    public void setProgressAnimated(float value, float damping) {
        targetProgress = Math.max(0f, Math.min(value, 1f));
        if (!Springs.animationsEnabled(this)) {
            displayProgress = targetProgress;
            invalidate();
            return;
        }
        if (spring != null) {
            spring.cancel();
        }
        FloatValueHolder holder = new FloatValueHolder(displayProgress);
        SpringAnimation s = new SpringAnimation(holder);
        SpringForce force = new SpringForce(targetProgress);
        force.setDampingRatio(damping);
        force.setStiffness(200f);
        s.setSpring(force);
        s.addUpdateListener((anim, v, velocity) -> {
            displayProgress = Math.max(0f, Math.min(v, 1f));
            invalidate();
        });
        s.addEndListener((anim, canceled, v, velocity) -> displayProgress = targetProgress);
        spring = s;
        s.start();
    }



    /**
     * Snap to.
     *
     * @param value value to apply
     */
    public void snapTo(float value) {
        if (spring != null) {
            spring.cancel();
        }
        targetProgress = Math.max(0f, Math.min(value, 1f));
        displayProgress = targetProgress;
        invalidate();
    }



    /**
     * Handles size changed.
     *
     * @param w the w
     * @param h the h
     * @param oldw the oldw
     * @param oldh the oldh
     */
    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float inset = strokeWidthDp * getResources().getDisplayMetrics().density * 1.4f
                + Dimensions.dp(getContext(), 8f);
        rect.set(inset, inset, w - inset, h - inset);
    }



    /**
     * Handles draw.
     *
     * @param canvas the canvas
     */
    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (rect.isEmpty()) {
            return;
        }
        canvas.drawOval(rect, trackPaint);
        if (displayProgress > 0.001f) {
            float sweep = 360f * displayProgress;
            canvas.drawArc(rect, -90f, sweep, false, glowPaint);
            canvas.drawArc(rect, -90f, sweep, false, progressPaint);

            if (displayProgress < 0.995f) {
                double angle = Math.toRadians(-90f + sweep);
                float cx = rect.centerX() + (rect.width() / 2f) * (float) Math.cos(angle);
                float cy = rect.centerY() + (rect.height() / 2f) * (float) Math.sin(angle);
                canvas.drawCircle(
                        cx,
                        cy,
                        strokeWidthDp * getResources().getDisplayMetrics().density * 0.38f,
                        headPaint
                );
            }
        }
        if (!isEnabled()) {
            progressPaint.setAlpha(100);
            canvas.drawOval(rect, progressPaint);
            progressPaint.setAlpha(255);
        }
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }

    public int colorForState(boolean alertEnabled) {
        return alertEnabled ? alert : accent;
    }



    /**
     * Handles detached from window.
     */
    @Override
    protected void onDetachedFromWindow() {
        if (spring != null) {
            spring.cancel();
        }
        super.onDetachedFromWindow();
    }
}
