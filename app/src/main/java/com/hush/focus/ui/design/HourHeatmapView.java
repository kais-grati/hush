package com.hush.focus.ui.design;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.hush.focus.R;

/**
 * Twenty-four small cells, one per hour of the day.
 */
public class HourHeatmapView extends View {

    private int[] counts = new int[24];
    private final Paint cellPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int accent = ContextCompat.getColor(getContext(), R.color.accent);
    private final int empty = ContextCompat.getColor(getContext(), R.color.surface2);

    public HourHeatmapView(Context context) {
        this(context, null);
    }



    /**
     * Creates a new HourHeatmapView instance.
     *
     * @param context application context
     * @param attrs the attrs
     */
    public HourHeatmapView(Context context, AttributeSet attrs) {
        super(context, attrs);
        labelPaint.setColor(ContextCompat.getColor(context, R.color.textTertiary));
        labelPaint.setTextSize(Dimensions.sp(context, 10f));
        labelPaint.setTypeface(ResourcesCompat.getFont(context, R.font.inter_medium));
    }



    /**
     * Sets counts.
     *
     * @param values the values
     */
    public void setCounts(int[] values) {
        counts = values.length == 24 ? values : new int[24];
        StringBuilder description = new StringBuilder();
        for (int hour = 0; hour < 24; hour++) {
            if (hour > 0) {
                description.append(", ");
            }
            description.append(hour).append(":00, ").append(counts[hour]).append(" pickups");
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
        float left = (float) getPaddingLeft();
        float top = getPaddingTop() + Dimensions.dp(getContext(), 12f);
        float right = getWidth() - (float) getPaddingRight();
        float bottom = getHeight() - (float) getPaddingBottom()
                - Dimensions.dp(getContext(), 18f);
        float gap = Dimensions.dp(getContext(), 3f);
        float cellW = (right - left - gap * 11) / 12f;
        float cellH = (bottom - top - gap) / 2f;
        int max = 0;
        for (int count : counts) {
            max = Math.max(max, count);
        }
        max = Math.max(max, 1);
        for (int hour = 0; hour < 24; hour++) {
            int col = hour % 12;
            int row = hour / 12;
            float l = left + col * (cellW + gap);
            float t = top + row * (cellH + gap);
            RectF rect = new RectF(l, t, l + cellW, t + cellH);
            float ratio = (float) counts[hour] / max;
            cellPaint.setColor(
                    counts[hour] == 0 ? empty : blend(empty, accent, 0.35f + ratio * 0.65f)
            );
            float r = Dimensions.dp(getContext(), 4f);
            canvas.drawPath(squircle(rect, r, 5f), cellPaint);
        }
        labelPaint.setTextAlign(Paint.Align.LEFT);
        canvas.drawText("0", left, getHeight() - (float) getPaddingBottom(), labelPaint);
        labelPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(
                "6",
                left + (right - left) * 0.25f,
                getHeight() - (float) getPaddingBottom(),
                labelPaint
        );
        canvas.drawText(
                "12",
                left + (right - left) * 0.5f,
                getHeight() - (float) getPaddingBottom(),
                labelPaint
        );
        canvas.drawText(
                "18",
                left + (right - left) * 0.75f,
                getHeight() - (float) getPaddingBottom(),
                labelPaint
        );
        labelPaint.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText("24", right, getHeight() - (float) getPaddingBottom(), labelPaint);
    }



    /**
     * Squircle.
     *
     * @param rect the rect
     * @param radius the radius
     * @param exponent the exponent
     * @return the resulting value
     */
    private static Path squircle(RectF rect, float radius, float exponent) {
        Path p = new Path();
        float w = rect.width();
        float h = rect.height();
        float r = Math.min(radius, Math.min(w, h) / 2f);
        float power = 2f / exponent;
        p.moveTo(rect.left + r, rect.top);
        p.lineTo(rect.right - r, rect.top);
        for (int i = 1; i <= 8; i++) {
            double t = ((double) i / 8) * (Math.PI / 2);
            p.lineTo(
                    rect.right - r + r * pow((float) Math.sin(t), power),
                    rect.top + r - r * pow((float) Math.cos(t), power)
            );
        }
        p.lineTo(rect.right, rect.bottom - r);
        for (int i = 1; i <= 8; i++) {
            double t = ((double) i / 8) * (Math.PI / 2);
            p.lineTo(
                    rect.right - r + r * pow((float) Math.cos(t), power),
                    rect.bottom - r + r * pow((float) Math.sin(t), power)
            );
        }
        p.lineTo(rect.left + r, rect.bottom);
        for (int i = 1; i <= 8; i++) {
            double t = ((double) i / 8) * (Math.PI / 2);
            p.lineTo(
                    rect.left + r - r * pow((float) Math.sin(t), power),
                    rect.bottom - r + r * pow((float) Math.cos(t), power)
            );
        }
        p.lineTo(rect.left, rect.top + r);
        for (int i = 1; i <= 8; i++) {
            double t = ((double) i / 8) * (Math.PI / 2);
            p.lineTo(
                    rect.left + r - r * pow((float) Math.cos(t), power),
                    rect.top + r - r * pow((float) Math.sin(t), power)
            );
        }
        p.close();
        return p;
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
        int r = (int) (ar + (br - ar) * t);
        int g = (int) (ag + (bg - ag) * t);
        int bl = (int) (ab + (bb - ab) * t);
        return (0xFF << 24) | (r << 16) | (g << 8) | bl;
    }

    private static float pow(float base, float exponent) {
        return (float) Math.pow((double) base, (double) exponent);
    }
}
