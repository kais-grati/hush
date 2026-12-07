package com.hush.focus.ui.design.javaport;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import androidx.core.content.ContextCompat;

import com.hush.focus.R;

public class HushCheckbox extends View {

    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint checkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final float sizePx = Dimensions.dp(getContext(), 22f);
    private final int onColor = ContextCompat.getColor(getContext(), R.color.accent);
    private final int offColor = ContextCompat.getColor(getContext(), R.color.textTertiary);

    private boolean checked = true;

    public HushCheckbox(Context context) {
        this(context, null);
    }

    public HushCheckbox(Context context, AttributeSet attrs) {
        super(context, attrs);

        ringPaint.setStyle(Paint.Style.STROKE);
        checkPaint.setStyle(Paint.Style.STROKE);
        checkPaint.setStrokeCap(Paint.Cap.ROUND);
        checkPaint.setStrokeJoin(Paint.Join.ROUND);
        checkPaint.setColor(ContextCompat.getColor(context, R.color.onAccent));

        setClickable(true);
        setFocusable(true);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        setContentDescription(context.getString(R.string.login_keep_signed_in));
        setOnClickListener(v -> toggle());
    }

    public boolean isChecked() {
        return checked;
    }

    public void setChecked(boolean value) {
        if (checked == value) {
            return;
        }
        checked = value;
        invalidate();
        sendAccessibilityEvent(AccessibilityEvent.TYPE_VIEW_CLICKED);
    }

    public void toggle() {
        setChecked(!isChecked());
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int target = (int) sizePx;
        setMeasuredDimension(
                resolveSize(target, widthMeasureSpec),
                resolveSize(target, heightMeasureSpec)
        );
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float r = sizePx / 2f;
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        if (checked) {
            fillPaint.setColor(onColor);
            canvas.drawCircle(cx, cy, r, fillPaint);
            path.reset();
            path.moveTo(cx - r * 0.42f, cy);
            path.lineTo(cx - r * 0.08f, cy + r * 0.34f);
            path.lineTo(cx + r * 0.46f, cy - r * 0.34f);
            checkPaint.setStrokeWidth(r * 0.18f);
            canvas.drawPath(path, checkPaint);
        } else {
            ringPaint.setColor(offColor);
            ringPaint.setStrokeWidth(Dimensions.dp(getContext(), 1.2f));
            canvas.drawCircle(cx, cy, r - ringPaint.getStrokeWidth() / 2f, ringPaint);
        }
    }

    @Override
    public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName("android.widget.CheckBox");
        info.setCheckable(true);
        info.setChecked(isChecked());
    }
}
