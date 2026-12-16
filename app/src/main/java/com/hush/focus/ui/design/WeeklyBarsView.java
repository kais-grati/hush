package com.hush.focus.ui.design;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.hush.focus.R;

import java.util.Collections;
import java.util.List;

/**
 * Seven quiet bars, drawn without a chart library.
 */
public class WeeklyBarsView extends View {

    private List<DayBar> bars = Collections.emptyList();
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint baselinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int accent = ContextCompat.getColor(getContext(), R.color.accent);
    private final int idle = ContextCompat.getColor(getContext(), R.color.textTertiary);

    public WeeklyBarsView(Context context) {
        this(context, null);
    }



    /**
     * Creates a new WeeklyBarsView instance.
     *
     * @param context application context
     * @param attrs the attrs
     */
    public WeeklyBarsView(Context context, AttributeSet attrs) {
        super(context, attrs);
        labelPaint.setColor(ContextCompat.getColor(context, R.color.textTertiary));
        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setTextSize(Dimensions.sp(context, 10f));
        labelPaint.setTypeface(ResourcesCompat.getFont(context, R.font.inter_medium));
        valuePaint.setColor(ContextCompat.getColor(context, R.color.textSecondary));
        valuePaint.setTextAlign(Paint.Align.CENTER);
        valuePaint.setTextSize(Dimensions.sp(context, 10f));
        valuePaint.setTypeface(ResourcesCompat.getFont(context, R.font.inter_regular));
        baselinePaint.setColor(ContextCompat.getColor(context, R.color.hairline));
        baselinePaint.setStrokeWidth(Dimensions.dp(context, 1f));
        gridPaint.setColor(ContextCompat.getColor(context, R.color.hairline));
        gridPaint.setStrokeWidth(Dimensions.dp(context, 0.6f));
        gridPaint.setAlpha(120);
    }



    /**
     * Sets data.
     *
     * @param data the data collection
     */
    public void setData(List<DayBar> data) {
        bars = data;
        StringBuilder description = new StringBuilder();
        for (int i = 0; i < data.size(); i++) {
            DayBar bar = data.get(i);
            if (i > 0) {
                description.append(", ");
            }
            description.append(bar.getLabel())
                    .append(": ")
                    .append(bar.getMinutes())
                    .append(" minutes");
        }
        setContentDescription(description.toString());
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
        if (bars.isEmpty()) {
            return;
        }
        float left = (float) getPaddingLeft();
        float right = getWidth() - (float) getPaddingRight();
        float bottom = getHeight() - getPaddingBottom() - Dimensions.dp(getContext(), 24f);
        float top = getPaddingTop() + Dimensions.dp(getContext(), 22f);
        float slot = (right - left) / bars.size();
        float barWidth = Dimensions.dp(getContext(), 7f);
        int max = 0;
        for (DayBar bar : bars) {
            max = Math.max(max, bar.getMinutes());
        }
        max = Math.max(max, 1);
        float radius = barWidth / 2f;

        for (int grid = 1; grid <= 3; grid++) {
            float y = bottom - (bottom - top) * grid / 4f;
            canvas.drawLine(left, y, right, y, gridPaint);
        }
        canvas.drawLine(left, bottom, right, bottom, baselinePaint);

        for (int i = 0; i < bars.size(); i++) {
            DayBar bar = bars.get(i);
            float cx = left + slot * (i + 0.5f);
            float h = (bottom - top) * ((float) bar.getMinutes() / max);
            if (bar.getMinutes() > 0) {
                barPaint.setColor(bar.isToday() ? accent : idle);
                barPaint.setAlpha(bar.isToday() ? 255 : 150);
                Path barPath = new Path();
                barPath.addRoundRect(
                        cx - barWidth / 2,
                        bottom - h,
                        cx + barWidth / 2,
                        bottom,
                        radius,
                        radius,
                        Path.Direction.CW
                );
                canvas.drawPath(barPath, barPaint);
                canvas.drawText(
                        String.valueOf(bar.getMinutes()),
                        cx,
                        Math.max(
                                bottom - h - Dimensions.dp(getContext(), 7f),
                                top - Dimensions.dp(getContext(), 8f)
                        ),
                        valuePaint
                );
            }
            canvas.drawText(
                    bar.getLabel(),
                    cx,
                    getHeight() - (float) getPaddingBottom(),
                    labelPaint
            );
        }
    }
}
