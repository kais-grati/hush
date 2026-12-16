package com.hush.focus.session;

import android.content.Context;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;

/**
 * Plays vibration and haptic feedback patterns.
 */
public final class Haptics {

    private Haptics() {
    }



    /**
     * Plays a short haptic tick.
     *
     * @param context application context
     * @param enabled whether the feature is enabled
     */
    public static void tick(Context context, boolean enabled) {
        if (!enabled) {
            return;
        }
        try {
            Vibrator vibrator = vibrator(context);
            if (vibrator != null) {
                vibrator.vibrate(VibrationEffect.createOneShot(18, 90));
            }
        } catch (RuntimeException ignored) {

        }
    }



    /**
     * Plays the double-click haptic pattern.
     *
     * @param context application context
     * @param enabled whether the feature is enabled
     */
    public static void doubleClick(Context context, boolean enabled) {
        if (!enabled) {
            return;
        }
        try {
            Vibrator vibrator = vibrator(context);
            if (vibrator != null) {
                vibrator.vibrate(VibrationEffect.createWaveform(
                        new long[]{0, 28, 70, 28},
                        new int[]{0, 140, 0, 100},
                        -1
                ));
            }
        } catch (RuntimeException ignored) {

        }
    }



    /**
     * Plays the heavy haptic pattern.
     *
     * @param context application context
     * @param enabled whether the feature is enabled
     */
    public static void heavy(Context context, boolean enabled) {
        if (!enabled) {
            return;
        }
        try {
            Vibrator vibrator = vibrator(context);
            if (vibrator != null) {
                vibrator.vibrate(VibrationEffect.createOneShot(48, 200));
            }
        } catch (RuntimeException ignored) {

        }
    }



    /**
     * Complete.
     *
     * @param context application context
     * @param enabled whether the feature is enabled
     */
    @SuppressWarnings("deprecation")
    public static void complete(Context context, boolean enabled) {
        if (!enabled) {
            return;
        }
        try {
            Vibrator vibrator = vibrator(context);
            if (vibrator == null) {
                return;
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                VibrationEffect composition = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.45f, 0)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.55f, 90)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.65f, 110)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.35f, 160)
                        .compose();
                vibrator.vibrate(composition);
            } else {
                vibrator.vibrate(VibrationEffect.createWaveform(
                        new long[]{0, 32, 80, 36, 80, 40},
                        new int[]{0, 80, 0, 110, 0, 140},
                        -1
                ));
            }
        } catch (RuntimeException ignored) {

        }
    }



    /**
     * Vibrator.
     *
     * @param context application context
     * @return the resulting value
     */
    @SuppressWarnings("deprecation")
    private static Vibrator vibrator(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            VibratorManager manager = context.getSystemService(VibratorManager.class);
            return manager != null ? manager.getDefaultVibrator() : null;
        }
        return (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
    }
}
