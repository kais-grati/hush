package com.hush.focus.ui.design;

import android.content.Context;
import android.util.TypedValue;

/**
 * Density and scale conversion helpers.
 */
public final class Dimensions {

    private Dimensions() {
    }



    /**
     * Converts density-independent pixels to pixels.
     *
     * @param context application context
     * @param value value to apply
     * @return the numeric result
     */
    public static float dp(Context context, float value) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value,
                context.getResources().getDisplayMetrics()
        );
    }



    /**
     * Converts scale-independent pixels to pixels.
     *
     * @param context application context
     * @param value value to apply
     * @return the numeric result
     */
    public static float sp(Context context, float value) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP,
                value,
                context.getResources().getDisplayMetrics()
        );
    }
}
