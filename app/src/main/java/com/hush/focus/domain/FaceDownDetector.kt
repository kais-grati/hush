package com.hush.focus.domain

import kotlin.math.abs

enum class Transition {
    NONE,
    ENTERED_FACE_DOWN,
    EXITED_FACE_DOWN
}

/**
 * Detects face-down orientation from accelerometer samples.
 *
 * Samples are low-pass filtered, and only the filtered orientation is used.
 * Entering requires a continuous hold (one second, or 600 ms when the
 * proximity sensor reports near). Exiting requires 300 ms of the phone being
 * lifted past a hysteresis threshold. Table bumps cannot trigger transitions
 * because short spikes are smoothed out and never satisfy a hold duration.
 */
class FaceDownDetector(
    alpha: Float = 0.8f,
    private val clock: () -> Long
) {
    private val alpha: Float = alpha.coerceIn(0f, 1f)
    private val oneMinusAlpha: Float = 1f - this.alpha

    private var gx = 0f
    private var gy = 0f
    private var gz = 0f
    private var initialized = false

    private var faceDown = false
    private var enterStartedMs: Long? = null
    private var exitStartedMs: Long? = null

    val isFaceDown: Boolean
        get() = faceDown

    fun onSample(
        x: Float,
        y: Float,
        z: Float,
        proximityNear: Boolean = false
    ): Transition {
        if (!initialized) {
            gx = x
            gy = y
            gz = z
            initialized = true
        } else {
            gx = alpha * gx + oneMinusAlpha * x
            gy = alpha * gy + oneMinusAlpha * y
            gz = alpha * gz + oneMinusAlpha * z
        }

        val now = clock()

        if (!faceDown) {
            val oriented = gz < ENTER_Z && abs(gx) < ENTER_XY && abs(gy) < ENTER_XY
            if (!oriented) {
                enterStartedMs = null
                return Transition.NONE
            }

            val started = enterStartedMs ?: now.also { enterStartedMs = it }
            val required = if (proximityNear) NEAR_HOLD_MS else HOLD_MS
            if (now - started >= required) {
                faceDown = true
                enterStartedMs = null
                exitStartedMs = null
                return Transition.ENTERED_FACE_DOWN
            }
            return Transition.NONE
        }

        val lifted = gz > EXIT_Z
        if (!lifted) {
            exitStartedMs = null
            return Transition.NONE
        }

        val started = exitStartedMs ?: now.also { exitStartedMs = it }
        if (now - started >= EXIT_HOLD_MS) {
            faceDown = false
            exitStartedMs = null
            enterStartedMs = null
            return Transition.EXITED_FACE_DOWN
        }
        return Transition.NONE
    }

    fun reset() {
        initialized = false
        faceDown = false
        enterStartedMs = null
        exitStartedMs = null
        gx = 0f
        gy = 0f
        gz = 0f
    }

    private companion object {
        const val ENTER_Z = -8.5f
        const val ENTER_XY = 2.5f
        const val EXIT_Z = -6.5f
        const val HOLD_MS = 1000L
        const val NEAR_HOLD_MS = 600L
        const val EXIT_HOLD_MS = 300L
    }
}
