package com.hush.focus.ui.design;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.widget.FrameLayout;

import androidx.core.content.ContextCompat;

import com.hush.focus.R;

/**
 * FrameLayout that clips its content to a squircle.
 */
public class SquircleFrameLayout extends FrameLayout {

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Path path = new Path();
    private float strokeHalf = 0f;

    private float cornerRadiusDp = 24f;
    private int fillColor = ContextCompat.getColor(getContext(), R.color.surface1);
    private int strokeColor = ContextCompat.getColor(getContext(), R.color.hairline);
    private float strokeWidthDp = 1f;

    public SquircleFrameLayout(Context context) {
        this(context, null, 0);
    }

    public SquircleFrameLayout(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }



    /**
     * Creates a new SquircleFrameLayout instance.
     *
     * @param context application context
     * @param attrs the attrs
     * @param defStyleAttr the def style attr
     */
    public SquircleFrameLayout(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        fillPaint.setStyle(Paint.Style.FILL);
        strokePaint.setStyle(Paint.Style.STROKE);

        android.content.res.TypedArray a =
                context.obtainStyledAttributes(attrs, R.styleable.SquircleView);
        cornerRadiusDp = a.getDimension(
                R.styleable.SquircleView_squircleRadius,
                Dimensions.dp(context, 24f)
        ) / context.getResources().getDisplayMetrics().density;
        fillColor = a.getColor(
                R.styleable.SquircleView_squircleFillColor,
                ContextCompat.getColor(context, R.color.surface1)
        );
        strokeColor = a.getColor(
                R.styleable.SquircleView_squircleStrokeColor,
                ContextCompat.getColor(context, R.color.hairline)
        );
        strokeWidthDp = a.getDimension(
                R.styleable.SquircleView_squircleStrokeWidth,
                Dimensions.dp(context, 1f)
        ) / context.getResources().getDisplayMetrics().density;
        boolean clip = a.getBoolean(R.styleable.SquircleView_squircleClip, true);
        a.recycle();

        fillPaint.setColor(fillColor);
        strokePaint.setColor(strokeColor);
        strokePaint.setStrokeWidth(Dimensions.dp(context, strokeWidthDp));
        strokeHalf = strokePaint.getStrokeWidth() / 2f;
        setWillNotDraw(false);
        if (clip) {
            setClipToOutline(true);
            setOutlineProvider(Squircle.outlineProvider(() -> path));
        }
    }

    public float getCornerRadiusDp() {
        return cornerRadiusDp;
    }

    public void setCornerRadiusDp(float value) {
        cornerRadiusDp = value;
        rebuild();
    }

    public int getFillColor() {
        return fillColor;
    }

    public void setFillColor(int value) {
        fillColor = value;
        fillPaint.setColor(value);
        invalidate();
    }

    public int getStrokeColor() {
        return strokeColor;
    }

    public void setStrokeColor(int value) {
        strokeColor = value;
        strokePaint.setColor(value);
        invalidate();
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
        strokePaint.setStrokeWidth(Dimensions.dp(getContext(), value));
        strokeHalf = strokePaint.getStrokeWidth() / 2f;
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
        float inset = strokePaint.getStrokeWidth() > 0f ? strokeHalf : 0f;
        float w = Math.max(getWidth() - inset * 2, 0f);
        float h = Math.max(getHeight() - inset * 2, 0f);
        path = Squircle.path(w, h, Dimensions.dp(getContext(), cornerRadiusDp));
        path.offset(inset, inset);
        invalidateOutline();
        invalidate();
    }

    public void setSquircleColors(int fill, int stroke) {
        setFillColor(fill);
        setStrokeColor(stroke);
    }



    /**
     * Handles draw.
     *
     * @param canvas the canvas
     */
    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!path.isEmpty()) {
            if (fillPaint.getAlpha() > 0) {
                canvas.drawPath(path, fillPaint);
            }
            if (strokePaint.getAlpha() > 0 && strokePaint.getStrokeWidth() > 0f) {
                canvas.drawPath(path, strokePaint);
            }
        }
    }
}
