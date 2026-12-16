package com.hush.focus.ui.design;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.MotionEvent;

import androidx.appcompat.widget.AppCompatButton;
import androidx.core.content.ContextCompat;

import com.hush.focus.R;

/**
 * A button drawn with continuous-curvature corners. Uses press-scale instead of a ripple, per the
 * Hush design language.
 */
public class SquircleButton extends AppCompatButton {

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Path path = new Path();
    private boolean pressed = false;
    private int baseFill = ContextCompat.getColor(getContext(), R.color.accent);

    private float cornerRadiusDp = 24f;

    public SquircleButton(Context context) {
        this(context, null, 0);
    }

    public SquircleButton(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }



    /**
     * Creates a new SquircleButton instance.
     *
     * @param context application context
     * @param attrs the attrs
     * @param defStyleAttr the def style attr
     */
    public SquircleButton(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        strokePaint.setStyle(Paint.Style.STROKE);

        android.content.res.TypedArray a =
                context.obtainStyledAttributes(attrs, R.styleable.SquircleView);
        cornerRadiusDp = a.getDimension(
                R.styleable.SquircleView_squircleRadius,
                Dimensions.dp(context, 24f)
        ) / context.getResources().getDisplayMetrics().density;
        baseFill = a.getColor(
                R.styleable.SquircleView_squircleFillColor,
                ContextCompat.getColor(context, R.color.accent)
        );
        int stroke = a.getColor(
                R.styleable.SquircleView_squircleStrokeColor,
                ContextCompat.getColor(context, R.color.transparent)
        );
        float strokeWidth = a.getDimension(R.styleable.SquircleView_squircleStrokeWidth, 0f);
        a.recycle();

        fillPaint.setColor(baseFill);
        strokePaint.setColor(stroke);
        strokePaint.setStrokeWidth(strokeWidth);
        setWillNotDraw(false);
        setBackground(null);
        setStateListAnimator(null);
        setAllCaps(false);
        setGravity(Gravity.CENTER);
        setClipToOutline(true);
        setOutlineProvider(Squircle.outlineProvider(() -> path));
        if (Springs.animationsEnabled(this)) {
            Springs.pressScale(this);
        }
    }

    public float getCornerRadiusDp() {
        return cornerRadiusDp;
    }

    public void setCornerRadiusDp(float value) {
        cornerRadiusDp = value;
        rebuild();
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
        rebuild();
    }



    /**
     * Rebuild.
     */
    private void rebuild() {
        path = Squircle.path(
                (float) getWidth(),
                (float) getHeight(),
                Dimensions.dp(getContext(), cornerRadiusDp)
        );
        invalidateOutline();
        invalidate();
    }



    /**
     * Lighten.
     *
     * @param color the color
     * @param factor the factor
     * @return the numeric result
     */
    private static int lighten(int color, float factor) {
        int r = (int) ((color >> 16 & 0xFF) + (255 - (color >> 16 & 0xFF)) * factor);
        int g = (int) ((color >> 8 & 0xFF) + (255 - (color >> 8 & 0xFF)) * factor);
        int b = (int) ((color & 0xFF) + (255 - (color & 0xFF)) * factor);
        return (color & 0xFF000000) | (Math.min(r, 255) << 16) | (Math.min(g, 255) << 8)
                | Math.min(b, 255);
    }



    /**
     * Handles draw.
     *
     * @param canvas the canvas
     */
    @Override
    protected void onDraw(Canvas canvas) {
        fillPaint.setColor(pressed ? lighten(baseFill, 0.08f) : baseFill);
        if (fillPaint.getAlpha() > 0) {
            canvas.drawPath(path, fillPaint);
        }
        if (strokePaint.getAlpha() > 0 && strokePaint.getStrokeWidth() > 0f) {
            canvas.drawPath(path, strokePaint);
        }
        super.onDraw(canvas);
    }



    /**
     * Handles touch event.
     *
     * @param event the event
     * @return true when the condition holds
     */
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                pressed = true;
                invalidate();
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                pressed = false;
                invalidate();
                break;
            default:
                break;
        }
        return super.onTouchEvent(event);
    }
}
