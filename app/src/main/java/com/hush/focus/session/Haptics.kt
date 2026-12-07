package com.hush.focus.session

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.content.getSystemService

object Haptics {

    private fun vibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService<VibratorManager>()?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService<Vibrator>()
        }
    }

    fun tick(context: Context, enabled: Boolean) {
        if (!enabled) return
        runCatching {
            vibrator(context)?.vibrate(VibrationEffect.createOneShot(18, 90))
        }
    }

    fun doubleClick(context: Context, enabled: Boolean) {
        if (!enabled) return
        runCatching {
            vibrator(context)?.vibrate(
                VibrationEffect.createWaveform(longArrayOf(0, 28, 70, 28), intArrayOf(0, 140, 0, 100), -1)
            )
        }
    }

    fun heavy(context: Context, enabled: Boolean) {
        if (!enabled) return
        runCatching {
            vibrator(context)?.vibrate(VibrationEffect.createOneShot(48, 200))
        }
    }

    fun complete(context: Context, enabled: Boolean) {
        if (!enabled) return
        runCatching {
            val vib = vibrator(context) ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val composition = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.45f, 0)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.55f, 90)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.65f, 110)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.35f, 160)
                    .compose()
                vib.vibrate(composition)
            } else {
                vib.vibrate(
                    VibrationEffect.createWaveform(
                        longArrayOf(0, 32, 80, 36, 80, 40),
                        intArrayOf(0, 80, 0, 110, 0, 140),
                        -1
                    )
                )
            }
        }
    }
}
