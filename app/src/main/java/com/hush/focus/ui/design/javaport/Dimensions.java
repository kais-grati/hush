package com.hush.focus.ui.design.javaport;

import android.content.Context;
import android.util.TypedValue;

/** dp/sp conversion helpers; Java equivalent of the Kotlin {@code object Dimensions}. */
public final class Dimensions {

    private Dimensions() {
    }

    public static float dp(Context context, float value) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value,
                context.getResources().getDisplayMetrics()
        );
    }

    public static float sp(Context context, float value) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP,
                value,
                context.getResources().getDisplayMetrics()
        );
    }
}
