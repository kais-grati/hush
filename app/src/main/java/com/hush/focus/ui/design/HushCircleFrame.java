package com.hush.focus.ui.design;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;

import androidx.core.content.ContextCompat;

import com.hush.focus.R;

/**
 * A true circular container for play buttons, avatars and small controls.
 */
public class HushCircleFrame extends FrameLayout {

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    private int fillColor = ContextCompat.getColor(getContext(), R.color.surface1);
    private int strokeColor = ContextCompat.getColor(getContext(), R.color.transparent);
    private float strokeWidthDp = 0f;

    public HushCircleFrame(Context context) {
        this(context, null);
    }



    /**
     * Creates a new HushCircleFrame instance.
     *
     * @param context application context
     * @param attrs the attrs
     */
    public HushCircleFrame(Context context, AttributeSet attrs) {
        super(context, attrs);

        fillPaint.setStyle(Paint.Style.FILL);
        strokePaint.setStyle(Paint.Style.STROKE);

        android.content.res.TypedArray a =
                context.obtainStyledAttributes(attrs, R.styleable.SquircleView);
        fillColor = a.getColor(
                R.styleable.SquircleView_squircleFillColor,
                ContextCompat.getColor(context, R.color.surface1)
        );
        strokeColor = a.getColor(
                R.styleable.SquircleView_squircleStrokeColor,
                ContextCompat.getColor(context, R.color.transparent)
        );
        strokeWidthDp = a.getDimension(R.styleable.SquircleView_squircleStrokeWidth, 0f)
                / context.getResources().getDisplayMetrics().density;
        a.recycle();

        fillPaint.setColor(fillColor);
        strokePaint.setColor(strokeColor);
        strokePaint.setStrokeWidth(Dimensions.dp(context, strokeWidthDp));
        setWillNotDraw(false);
        setClipToOutline(true);
        setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setOval(0, 0, view.getWidth(), view.getHeight());
            }
        });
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
        invalidate();
    }



    /**
     * Handles draw.
     *
     * @param canvas the canvas
     */
    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        rect.set(0f, 0f, (float) getWidth(), (float) getHeight());
        if (fillPaint.getAlpha() > 0) {
            canvas.drawOval(rect, fillPaint);
        }
        if (strokePaint.getAlpha() > 0 && strokePaint.getStrokeWidth() > 0f) {
            float inset = strokePaint.getStrokeWidth() / 2f;
            rect.inset(inset, inset);
            canvas.drawOval(rect, strokePaint);
        }
    }
}
