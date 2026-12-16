package com.hush.focus.ui.design;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.core.content.ContextCompat;

import com.hush.focus.R;

/**
 * A 4 dp level line, no Material progress spinner in sight.
 */
public class HushProgressBar extends View {

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    private float progress = 0f;

    public HushProgressBar(Context context) {
        this(context, null);
    }



    /**
     * Creates a new HushProgressBar instance.
     *
     * @param context application context
     * @param attrs the attrs
     */
    public HushProgressBar(Context context, AttributeSet attrs) {
        super(context, attrs);
        trackPaint.setColor(ContextCompat.getColor(context, R.color.surface3));
        fillPaint.setColor(ContextCompat.getColor(context, R.color.accent));
    }

    public float getProgress() {
        return progress;
    }

    public void setProgress(float value) {
        progress = Math.max(0f, Math.min(value, 1f));
        invalidate();
    }



    /**
     * Handles measure.
     *
     * @param widthMeasureSpec the width measure spec
     * @param heightMeasureSpec the height measure spec
     */
    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = resolveSize(getSuggestedMinimumWidth(), widthMeasureSpec);
        setMeasuredDimension(width, (int) Dimensions.dp(getContext(), 4f));
    }



    /**
     * Handles draw.
     *
     * @param canvas the canvas
     */
    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float h = (float) getHeight();
        float r = h / 2f;
        rect.set(0f, 0f, (float) getWidth(), h);
        canvas.drawRoundRect(rect, r, r, trackPaint);
        if (progress > 0f) {
            rect.right = getWidth() * progress;
            if (rect.width() >= h) {
                canvas.drawRoundRect(rect, r, r, fillPaint);
            } else if (rect.width() > 0f) {
                canvas.drawCircle(rect.width() / 2f, h / 2f, h / 2f, fillPaint);
            }
        }
    }
}
