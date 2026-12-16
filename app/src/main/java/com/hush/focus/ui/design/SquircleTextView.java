package com.hush.focus.ui.design;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;

import androidx.appcompat.widget.AppCompatTextView;
import androidx.core.content.ContextCompat;

import com.hush.focus.R;

/**
 * TextView drawn with squircle corners.
 */
public class SquircleTextView extends AppCompatTextView {

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Path path = new Path();

    private float cornerRadiusDp = 16f;
    private int fillColor = ContextCompat.getColor(getContext(), R.color.transparent);
    private int strokeColor = ContextCompat.getColor(getContext(), R.color.transparent);
    private float strokeWidthDp = 1f;

    public SquircleTextView(Context context) {
        this(context, null, 0);
    }

    public SquircleTextView(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }



    /**
     * Creates a new SquircleTextView instance.
     *
     * @param context application context
     * @param attrs the attrs
     * @param defStyleAttr the def style attr
     */
    public SquircleTextView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        strokePaint.setStyle(Paint.Style.STROKE);

        android.content.res.TypedArray a =
                context.obtainStyledAttributes(attrs, R.styleable.SquircleView);
        cornerRadiusDp = a.getDimension(
                R.styleable.SquircleView_squircleRadius,
                Dimensions.dp(context, 16f)
        ) / context.getResources().getDisplayMetrics().density;
        fillColor = a.getColor(
                R.styleable.SquircleView_squircleFillColor,
                ContextCompat.getColor(context, R.color.transparent)
        );
        strokeColor = a.getColor(
                R.styleable.SquircleView_squircleStrokeColor,
                ContextCompat.getColor(context, R.color.transparent)
        );
        strokeWidthDp = a.getDimension(
                R.styleable.SquircleView_squircleStrokeWidth,
                Dimensions.dp(context, 1f)
        ) / context.getResources().getDisplayMetrics().density;
        a.recycle();

        fillPaint.setColor(fillColor);
        strokePaint.setColor(strokeColor);
        strokePaint.setStrokeWidth(Dimensions.dp(context, strokeWidthDp));
        setWillNotDraw(false);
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

    public void setStrokeWidthDp(float value) {
        strokeWidthDp = value;
        strokePaint.setStrokeWidth(Dimensions.dp(getContext(), value));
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
        float inset = strokePaint.getStrokeWidth() > 0f ? strokePaint.getStrokeWidth() / 2f : 0f;
        path = Squircle.path(
                Math.max(getWidth() - inset * 2, 0f),
                Math.max(getHeight() - inset * 2, 0f),
                Dimensions.dp(getContext(), cornerRadiusDp)
        );
        path.offset(inset, inset);
        invalidate();
    }



    /**
     * Handles draw.
     *
     * @param canvas the canvas
     */
    @Override
    protected void onDraw(Canvas canvas) {
        if (fillPaint.getAlpha() > 0) {
            canvas.drawPath(path, fillPaint);
        }
        if (strokePaint.getAlpha() > 0) {
            canvas.drawPath(path, strokePaint);
        }
        super.onDraw(canvas);
    }
}
