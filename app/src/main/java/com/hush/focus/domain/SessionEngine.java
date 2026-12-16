package com.hush.focus.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.IntUnaryOperator;
import java.util.function.LongSupplier;

/**
 * Pure, Android-free session state machine. Duration accounting always derives from the injected
 * monotonic clock and accumulated segments. Calling tick() only evaluates deadlines and state
 * transitions; time itself is never advanced by tick counts.
 */
public final class SessionEngine {

    private static final long TOKEN_PAUSE_MS = 5L * 60L * 1000L;

    private final SessionConfig config;
    private final LongSupplier clock;
    private final IntUnaryOperator penaltySeconds;

    private EngineState currentState = EngineState.Stop;

    private long runningAccumMs = 0L;
    private Long runningSegmentStartMs = null;

    private long awayAccumMs = 0L;
    private Long awaySegmentStartMs = null;

    private int strikeCount = 0;
    private int penaltyTotalSec = 0;
    private int lastStrikePenaltySec = 0;
    private int graceReturnCount = 0;
    private int tokenUseCount = 0;
    private final List<PickupEvent> pickupEvents = new ArrayList<>();

    private long graceDeadlineMs = 0L;
    private long graceStartedMs = 0L;
    private long liftWallClockMs = 0L;
    private long tokenDeadlineMs = 0L;

    private boolean graceFrozenForCall = false;
    private long frozenGraceRemainingMs = 0L;
    private boolean tokenFrozenForCall = false;
    private long frozenTokenRemainingMs = 0L;

    private final long plannedMs;
    private final long graceMs;

    public SessionEngine(SessionConfig config, LongSupplier clock) {
        this(config, clock, strike -> PenaltyCalculator.penaltySeconds(strike, config.getStrict()));
    }



    /**
     * Creates a new SessionEngine instance.
     *
     * @param config session configuration
     * @param clock monotonic clock
     * @param penaltySeconds function mapping the strike count to penalty seconds
     */
    public SessionEngine(SessionConfig config, LongSupplier clock, IntUnaryOperator penaltySeconds) {
        this.config = config;
        this.clock = clock;
        this.penaltySeconds = penaltySeconds;
        this.plannedMs = Math.max(config.getPlannedSec(), 0) * 1000L;
        this.graceMs = Math.max(config.getGraceSec(), 0) * 1000L;
    }

    public EngineState getState() {
        return currentState;
    }

    public int getStrikes() {
        return strikeCount;
    }

    public int getPenaltySec() {
        return penaltyTotalSec;
    }

    public int getGraceReturns() {
        return graceReturnCount;
    }

    public int getTokensUsed() {
        return tokenUseCount;
    }

    public List<PickupEvent> getPickups() {
        return Collections.unmodifiableList(new ArrayList<>(pickupEvents));
    }

    public int getLastPenaltySec() {
        return lastStrikePenaltySec;
    }



    /**
     * Starts the session and returns the new engine state.
     *
     * @return the resulting engine state
     */
    public EngineState start() {
        if (currentState == EngineState.Stop || currentState == EngineState.Done) {
            resetState();
            currentState = EngineState.Arm;
        }
        return currentState;
    }



    /**
     * Handles the phone entering the face-down state.
     *
     * @return the resulting engine state
     */
    public EngineState onFaceDown() {
        long now = clock.getAsLong();
        switch (currentState) {
            case Arm:
                currentState = EngineState.Run;
                runningSegmentStartMs = now;
                break;

            case GraceState:
                recordNonStrikePickup(now);
                graceReturnCount += 1;
                graceDeadlineMs = 0L;
                graceFrozenForCall = false;
                stopAway(now);
                currentState = EngineState.Run;
                runningSegmentStartMs = now;
                break;

            case WaitDown:
                stopAway(now);
                currentState = EngineState.Run;
                runningSegmentStartMs = now;
                break;

            case Token:
                tokenDeadlineMs = 0L;
                tokenFrozenForCall = false;
                currentState = EngineState.Run;
                runningSegmentStartMs = now;
                break;

            default:

                break;
        }
        return currentState;
    }



    /**
     * Handles the phone being lifted from face-down.
     *
     * @param wallClockMillis the wall clock millis
     * @return the resulting engine state
     */
    public EngineState onLift(long wallClockMillis) {
        if (currentState != EngineState.Run) {
            return currentState;
        }

        long now = clock.getAsLong();
        closeRunningSegment(now);
        currentState = EngineState.GraceState;
        graceStartedMs = now;
        graceDeadlineMs = now + graceMs;
        liftWallClockMs = wallClockMillis;
        graceFrozenForCall = false;
        startAway(now);
        return currentState;
    }



    /**
     * Uses an emergency token to pause the session.
     *
     * @return the resulting engine state
     */
    public EngineState onToken() {
        if (currentState != EngineState.GraceState) {
            return currentState;
        }

        long now = clock.getAsLong();
        recordNonStrikePickup(now);
        tokenUseCount += 1;
        stopAway(now);
        graceDeadlineMs = 0L;
        graceFrozenForCall = false;
        currentState = EngineState.Token;
        tokenDeadlineMs = now + TOKEN_PAUSE_MS;
        return currentState;
    }



    /**
     * Toggles the manual pause state.
     *
     * @return the resulting engine state
     */
    public EngineState togglePause() {
        long now = clock.getAsLong();
        switch (currentState) {
            case Run:
                closeRunningSegment(now);
                currentState = EngineState.Pause;
                break;

            case Pause:
                currentState = EngineState.Run;
                runningSegmentStartMs = now;
                break;

            default:
                break;
        }
        return currentState;
    }



    /**
     * Evaluates deadlines and advances the state machine.
     *
     * @return the resulting engine state
     */
    public EngineState tick() {
        long now = clock.getAsLong();
        switch (currentState) {
            case Run:
                long target = targetMs();
                if (runningElapsed(now) >= target) {

                    runningAccumMs = target;
                    runningSegmentStartMs = null;
                    stopAway(now);
                    currentState = EngineState.Done;
                }
                break;

            case GraceState:
                if (!graceFrozenForCall && now >= graceDeadlineMs) {
                    applyStrike(now);
                }
                break;

            case Token:
                if (!tokenFrozenForCall && now >= tokenDeadlineMs) {
                    tokenDeadlineMs = 0L;
                    currentState = EngineState.WaitDown;

                    startAway(now);
                }
                break;

            default:
                break;
        }
        return currentState;
    }



    /**
     * Aborts the current session and persists the draft.
     *
     * @return the resulting engine state
     */
    public EngineState abort() {
        if (currentState == EngineState.Done || currentState == EngineState.Stop) {
            return currentState;
        }
        long now = clock.getAsLong();
        if (currentState == EngineState.Run) {
            closeRunningSegment(now);
        }
        stopAway(now);
        currentState = EngineState.Stop;
        return currentState;
    }



    /**
     * Freezes the grace (or token) deadline while a call is in progress.
     */
    public void pauseGraceForCall() {
        long now = clock.getAsLong();
        switch (currentState) {
            case GraceState:
                if (!graceFrozenForCall) {
                    frozenGraceRemainingMs = Math.max(graceDeadlineMs - now, 0L);
                    graceFrozenForCall = true;
                }
                break;

            case Token:
                if (!tokenFrozenForCall) {
                    frozenTokenRemainingMs = Math.max(tokenDeadlineMs - now, 0L);
                    tokenFrozenForCall = true;
                }
                break;

            default:
                break;
        }
    }



    /**
     * Resumes deadlines frozen by pauseGraceForCall().
     */
    public void resumeGraceAfterCall() {
        long now = clock.getAsLong();
        if (graceFrozenForCall) {
            if (currentState == EngineState.GraceState) {
                graceDeadlineMs = now + frozenGraceRemainingMs;
            }
            graceFrozenForCall = false;
        }
        if (tokenFrozenForCall) {
            if (currentState == EngineState.Token) {
                tokenDeadlineMs = now + frozenTokenRemainingMs;
            }
            tokenFrozenForCall = false;
        }
    }

    public long remainingMs() {
        return Math.max(targetMs() - runningElapsed(clock.getAsLong()), 0L);
    }

    public long faceDownMs() {
        return Math.min(Math.max(runningElapsed(clock.getAsLong()), 0L), targetMs());
    }

    public long awayMs() {
        return awayAccumMs + activeAwayElapsed(clock.getAsLong());
    }



    /**
     * Grace remaining ms.
     *
     * @return the numeric result
     */
    public long graceRemainingMs() {
        if (currentState != EngineState.GraceState) {
            return 0L;
        }
        if (graceFrozenForCall) {
            return frozenGraceRemainingMs;
        }
        return Math.max(graceDeadlineMs - clock.getAsLong(), 0L);
    }



    /**
     * Token remaining ms.
     *
     * @return the numeric result
     */
    public long tokenRemainingMs() {
        if (currentState != EngineState.Token) {
            return 0L;
        }
        if (tokenFrozenForCall) {
            return frozenTokenRemainingMs;
        }
        return Math.max(tokenDeadlineMs - clock.getAsLong(), 0L);
    }



    /**
     * Metrics.
     *
     * @param endedAtWallClock the ended at wall clock
     * @return the resulting value
     */
    public SessionMetrics metrics(long endedAtWallClock) {
        return new SessionMetrics(
                config.getPlannedSec(),
                faceDownMs(),
                awayMs(),
                strikeCount,
                graceReturnCount,
                tokenUseCount,
                penaltyTotalSec,
                currentState == EngineState.Done,
                config.getStrict()
        );
    }



    /**
     * Reset state.
     */
    private void resetState() {
        runningAccumMs = 0L;
        runningSegmentStartMs = null;
        awayAccumMs = 0L;
        awaySegmentStartMs = null;
        strikeCount = 0;
        penaltyTotalSec = 0;
        lastStrikePenaltySec = 0;
        graceReturnCount = 0;
        tokenUseCount = 0;
        pickupEvents.clear();
        graceDeadlineMs = 0L;
        graceStartedMs = 0L;
        liftWallClockMs = 0L;
        tokenDeadlineMs = 0L;
        graceFrozenForCall = false;
        frozenGraceRemainingMs = 0L;
        tokenFrozenForCall = false;
        frozenTokenRemainingMs = 0L;
    }

    private long targetMs() {
        return plannedMs + (long) penaltyTotalSec * 1000L;
    }



    /**
     * Running elapsed.
     *
     * @param now the now
     * @return the numeric result
     */
    private long runningElapsed(long now) {
        long segment = runningSegmentStartMs == null
                ? 0L
                : Math.max(now - runningSegmentStartMs, 0L);
        return Math.max(runningAccumMs + segment, 0L);
    }



    /**
     * Closes running segment.
     *
     * @param now the now
     */
    private void closeRunningSegment(long now) {
        if (runningSegmentStartMs == null) {
            return;
        }
        runningAccumMs += Math.max(now - runningSegmentStartMs, 0L);
        runningSegmentStartMs = null;
    }

    private void startAway(long now) {
        if (awaySegmentStartMs == null) {
            awaySegmentStartMs = now;
        }
    }



    /**
     * Stops away.
     *
     * @param now the now
     */
    private void stopAway(long now) {
        if (awaySegmentStartMs == null) {
            return;
        }
        awayAccumMs += Math.max(now - awaySegmentStartMs, 0L);
        awaySegmentStartMs = null;
    }

    private long activeAwayElapsed(long now) {
        return awaySegmentStartMs == null
                ? 0L
                : Math.max(now - awaySegmentStartMs, 0L);
    }



    /**
     * Record non strike pickup.
     *
     * @param now the now
     */
    private void recordNonStrikePickup(long now) {
        pickupEvents.add(new PickupEvent(
                liftWallClockMs,
                Math.max(now - graceStartedMs, 0L),
                false,
                0
        ));
    }



    /**
     * Applies strike.
     *
     * @param now the now
     */
    private void applyStrike(long now) {
        strikeCount += 1;
        int penalty = Math.max(penaltySeconds.applyAsInt(strikeCount), 0);
        lastStrikePenaltySec = penalty;
        penaltyTotalSec += penalty;
        pickupEvents.add(new PickupEvent(
                liftWallClockMs,
                Math.max(now - graceStartedMs, 0L),
                true,
                penalty
        ));
        graceDeadlineMs = 0L;
        graceFrozenForCall = false;
        currentState = EngineState.WaitDown;

        startAway(graceStartedMs);
    }
}
