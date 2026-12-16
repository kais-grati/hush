package com.hush.focus.ui.design;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import androidx.core.content.ContextCompat;
import androidx.dynamicanimation.animation.FloatValueHolder;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import com.hush.focus.R;

/**
 * A small, tactile iOS-style switch: 51 x 31 dp track, 27 dp thumb and a spring that preserves its
 * velocity.
 */
public class HushSwitch extends View {



    /**
     * Callback for toggle state changes.
     */
    public interface OnCheckedChangeListener {



        /**
         * Handles a toggle state change.
         *
         * @param view target view
         * @param checked the checked
         */
        void onCheckedChanged(HushSwitch view, boolean checked);
    }

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int offColor = ContextCompat.getColor(getContext(), R.color.switchTrackOff);
    private final int onColor = ContextCompat.getColor(getContext(), R.color.accent);
    private final RectF trackRect = new RectF();

    private boolean checked = false;
    private float fraction = 0f;
    private OnCheckedChangeListener listener = null;
    private SpringAnimation spring = null;

    private final float trackHeight = Dimensions.dp(getContext(), 31f);
    private final float trackWidth = Dimensions.dp(getContext(), 51f);
    private final float thumbSize = Dimensions.dp(getContext(), 27f);
    private final float inset = Dimensions.dp(getContext(), 2f);

    public HushSwitch(Context context) {
        this(context, null);
    }



    /**
     * Creates a new OnCheckedChangeListener instance.
     *
     * @param context application context
     * @param attrs the attrs
     */
    public HushSwitch(Context context, AttributeSet attrs) {
        super(context, attrs);
        thumbShadowPaint.setColor(0x33000000);
        thumbPaint.setColor(ContextCompat.getColor(context, R.color.white));
        setClickable(true);
        setFocusable(true);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        setOnClickListener(v -> toggle());
    }

    public boolean isChecked() {
        return checked;
    }



    /**
     * Sets checked.
     *
     * @param value value to apply
     */
    public void setChecked(boolean value) {
        if (checked == value) {
            return;
        }
        checked = value;
        animateTo(value ? 1f : 0f);
        sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_CLICKED);
        if (listener != null) {
            listener.onCheckedChanged(this, value);
        }
    }

    public void setOnCheckedChangeListener(OnCheckedChangeListener listener) {
        this.listener = listener;
    }

    public void toggle() {
        setChecked(!isChecked());
    }



    /**
     * Animate to.
     *
     * @param target the target
     */
    private void animateTo(float target) {
        if (spring != null) {
            spring.cancel();
        }
        if (!Springs.animationsEnabled(this)) {
            fraction = target;
            invalidate();
            return;
        }
        FloatValueHolder holder = new FloatValueHolder(fraction);
        SpringAnimation animation = new SpringAnimation(holder);
        SpringForce force = new SpringForce(target);
        force.setDampingRatio(0.82f);
        force.setStiffness(520f);
        animation.setSpring(force);
        animation.addUpdateListener((anim, value, velocity) -> {
            fraction = Math.max(0f, Math.min(value, 1f));
            invalidate();
        });
        animation.addEndListener((anim, canceled, value, velocity) -> fraction = target);
        spring = animation;
        animation.start();
    }



    /**
     * Handles measure.
     *
     * @param widthMeasureSpec the width measure spec
     * @param heightMeasureSpec the height measure spec
     */
    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = resolveSize(Math.round(trackWidth), widthMeasureSpec);
        int height = resolveSize(Math.round(trackHeight), heightMeasureSpec);
        setMeasuredDimension(width, height);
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
        trackRect.set(0f, (h - trackHeight) / 2f, (float) w, (h + trackHeight) / 2f);
    }



    /**
     * Handles draw.
     *
     * @param canvas the canvas
     */
    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int trackColor = blend(offColor, onColor, fraction);
        trackPaint.setColor(trackColor);
        trackPaint.setStyle(Paint.Style.FILL);
        float radius = trackRect.height() / 2f;
        canvas.drawRoundRect(trackRect, radius, radius, trackPaint);

        float available = getWidth() - inset * 2 - thumbSize;
        float left = inset + available * fraction;
        float top = (getHeight() - thumbSize) / 2f;
        float cy = top + thumbSize / 2f;
        float cx = left + thumbSize / 2f;
        canvas.drawCircle(
                cx,
                cy + Dimensions.dp(getContext(), 0.5f),
                thumbSize / 2f + Dimensions.dp(getContext(), 0.5f),
                thumbShadowPaint
        );
        canvas.drawCircle(cx, cy, thumbSize / 2f, thumbPaint);
    }



    /**
     * Handles initialize accessibility node info.
     *
     * @param info the info
     */
    @Override
    public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName("android.widget.Switch");
        info.setCheckable(true);
        info.setChecked(isChecked());
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }



    /**
     * Interpolates between the unchecked and checked states.
     *
     * @param a the a
     * @param b the b
     * @param t the t
     * @return the numeric result
     */
    private static int blend(int a, int b, float t) {
        int ar = a >> 16 & 0xFF;
        int ag = a >> 8 & 0xFF;
        int ab = a & 0xFF;
        int br = b >> 16 & 0xFF;
        int bg = b >> 8 & 0xFF;
        int bb = b & 0xFF;
        int rr = Math.round(ar + (br - ar) * t);
        int rg = Math.round(ag + (bg - ag) * t);
        int rb = Math.round(ab + (bb - ab) * t);
        return (0xFF << 24) | (rr << 16) | (rg << 8) | rb;
    }
}
