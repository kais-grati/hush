package com.hush.focus.domain.javaport;

import java.util.function.LongSupplier;

/**
 * Detects face-down orientation from accelerometer samples.
 *
 * <p>Samples are low-pass filtered, and only the filtered orientation is used.
 * Entering requires a continuous hold (one second, or 600 ms when the
 * proximity sensor reports near). Exiting requires 300 ms of the phone being
 * lifted past a hysteresis threshold. Table bumps cannot trigger transitions
 * because short spikes are smoothed out and never satisfy a hold duration.
 */
public final class FaceDownDetector {

    private static final float ENTER_Z = -8.5f;
    private static final float ENTER_XY = 2.5f;
    private static final float EXIT_Z = -6.5f;
    private static final long HOLD_MS = 1000L;
    private static final long NEAR_HOLD_MS = 600L;
    private static final long EXIT_HOLD_MS = 300L;

    private final float alpha;
    private final float oneMinusAlpha;
    private final LongSupplier clock;

    private float gx;
    private float gy;
    private float gz;
    private boolean initialized;

    private boolean faceDown;
    private Long enterStartedMs;
    private Long exitStartedMs;

    public FaceDownDetector(LongSupplier clock) {
        this(0.8f, clock);
    }

    public FaceDownDetector(float alpha, LongSupplier clock) {
        this.alpha = Math.min(Math.max(alpha, 0f), 1f);
        this.oneMinusAlpha = 1f - this.alpha;
        this.clock = clock;
    }

    public boolean isFaceDown() {
        return faceDown;
    }

    public Transition onSample(float x, float y, float z) {
        return onSample(x, y, z, false);
    }

    public Transition onSample(float x, float y, float z, boolean proximityNear) {
        if (!initialized) {
            gx = x;
            gy = y;
            gz = z;
            initialized = true;
        } else {
            gx = alpha * gx + oneMinusAlpha * x;
            gy = alpha * gy + oneMinusAlpha * y;
            gz = alpha * gz + oneMinusAlpha * z;
        }

        long now = clock.getAsLong();

        if (!faceDown) {
            boolean oriented = gz < ENTER_Z && Math.abs(gx) < ENTER_XY && Math.abs(gy) < ENTER_XY;
            if (!oriented) {
                enterStartedMs = null;
                return Transition.NONE;
            }

            long started;
            if (enterStartedMs == null) {
                enterStartedMs = now;
            }
            started = enterStartedMs;
            long required = proximityNear ? NEAR_HOLD_MS : HOLD_MS;
            if (now - started >= required) {
                faceDown = true;
                enterStartedMs = null;
                exitStartedMs = null;
                return Transition.ENTERED_FACE_DOWN;
            }
            return Transition.NONE;
        }

        boolean lifted = gz > EXIT_Z;
        if (!lifted) {
            exitStartedMs = null;
            return Transition.NONE;
        }

        long started;
        if (exitStartedMs == null) {
            exitStartedMs = now;
        }
        started = exitStartedMs;
        if (now - started >= EXIT_HOLD_MS) {
            faceDown = false;
            exitStartedMs = null;
            enterStartedMs = null;
            return Transition.EXITED_FACE_DOWN;
        }
        return Transition.NONE;
    }

    public void reset() {
        initialized = false;
        faceDown = false;
        enterStartedMs = null;
        exitStartedMs = null;
        gx = 0f;
        gy = 0f;
        gz = 0f;
    }
}
