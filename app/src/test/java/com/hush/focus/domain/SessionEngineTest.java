package com.hush.focus.domain;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Tests for session engine behavior.
 */
public class SessionEngineTest {



    /**
     * Deterministic clock for tests.
     */
    private static final class FakeClock {
        long now = 0L;

        void advance(long deltaMs) {
            now += deltaMs;
        }

        long getNow() {
            return now;
        }
    }

    private SessionEngine newEngine(FakeClock clock) {
        return newEngine(clock, 60, 5, false);
    }

    private SessionEngine newEngine(FakeClock clock, int plannedSec, int graceSec) {
        return newEngine(clock, plannedSec, graceSec, false);
    }



    /**
     * Tests new engine.
     *
     * @param clock monotonic clock
     * @param plannedSec the planned sec
     * @param graceSec the grace sec
     * @param strict whether strict mode is enabled
     * @return the resulting value
     */
    private SessionEngine newEngine(FakeClock clock, int plannedSec, int graceSec, boolean strict) {
        return new SessionEngine(
                new SessionConfig(plannedSec, null, strict, graceSec),
                clock::getNow
        );
    }



    /**
     * Tests start enters arming and face down starts running.
     */
    @Test
    public void startEntersArmingAndFaceDownStartsRunning() {
        FakeClock clock = new FakeClock();
        SessionEngine engine = newEngine(clock);

        assertEquals(EngineState.Stop, engine.getState());
        assertEquals(EngineState.Arm, engine.start());
        assertEquals(EngineState.Arm, engine.getState());

        assertEquals(EngineState.Run, engine.onFaceDown());
        assertEquals(EngineState.Run, engine.getState());
        assertEquals(60_000L, engine.remainingMs());
        assertEquals(0L, engine.faceDownMs());
        assertEquals(0L, engine.awayMs());
    }



    /**
     * Tests remaining decreases only while running.
     */
    @Test
    public void remainingDecreasesOnlyWhileRunning() {
        FakeClock clock = new FakeClock();
        SessionEngine engine = newEngine(clock);

        engine.start();
        engine.onFaceDown();
        clock.advance(10_000);
        assertEquals(50_000L, engine.remainingMs());
        assertEquals(10_000L, engine.faceDownMs());

        clock.advance(5_000);
        assertEquals(45_000L, engine.remainingMs());
        assertEquals(15_000L, engine.faceDownMs());

        engine.onLift(1_700_000_000_000L);
        assertEquals(EngineState.GraceState, engine.getState());
        clock.advance(3_000);
        assertEquals(45_000L, engine.remainingMs());
        assertEquals(15_000L, engine.faceDownMs());
        assertEquals(3_000L, engine.awayMs());
        assertEquals(2_000L, engine.graceRemainingMs());

        engine.onFaceDown();
        assertEquals(EngineState.Run, engine.getState());
        assertEquals(1, engine.getGraceReturns());
        assertEquals(3_000L, engine.awayMs());
        assertEquals(0L, engine.graceRemainingMs());

        clock.advance(5_000);
        assertEquals(40_000L, engine.remainingMs());
        assertEquals(20_000L, engine.faceDownMs());
        assertEquals(0, engine.getStrikes());

        assertEquals(1, engine.getPickups().size());
        PickupEvent pickup = engine.getPickups().get(0);
        assertEquals(1_700_000_000_000L, pickup.getWallClockMillis());
        assertEquals(3_000L, pickup.getDurationMs());
        assertFalse(pickup.getWasStrike());
        assertEquals(0, pickup.getPenaltySec());
    }



    /**
     * Tests grace expiry applies strike and penalty.
     */
    @Test
    public void graceExpiryAppliesStrikeAndPenalty() {
        FakeClock clock = new FakeClock();
        SessionEngine engine = newEngine(clock, 60, 5);

        engine.start();
        engine.onFaceDown();
        clock.advance(10_000);
        engine.onLift(42L);
        clock.advance(5_000);

        assertEquals(EngineState.GraceState, engine.getState());
        assertEquals(EngineState.WaitDown, engine.tick());

        assertEquals(1, engine.getStrikes());
        assertEquals(30, engine.getPenaltySec());
        assertEquals(30, engine.getLastPenaltySec());

        assertEquals(80_000L, engine.remainingMs());
        assertEquals(10_000L, engine.faceDownMs());
        assertEquals(5_000L, engine.awayMs());

        PickupEvent pickup = engine.getPickups().get(0);
        assertTrue(pickup.getWasStrike());
        assertEquals(42L, pickup.getWallClockMillis());
        assertEquals(5_000L, pickup.getDurationMs());
        assertEquals(30, pickup.getPenaltySec());

        clock.advance(20_000);
        engine.tick();
        assertEquals(EngineState.WaitDown, engine.getState());
        assertEquals(80_000L, engine.remainingMs());
        assertEquals(25_000L, engine.awayMs());

        engine.onFaceDown();
        assertEquals(EngineState.Run, engine.getState());
        assertEquals(10_000L, engine.faceDownMs());
        assertEquals(25_000L, engine.awayMs());

        clock.advance(70_000);
        engine.tick();
        assertEquals(EngineState.Run, engine.getState());
        assertEquals(10_000L, engine.remainingMs());

        clock.advance(10_000);
        assertEquals(EngineState.Done, engine.tick());
        assertEquals(0L, engine.remainingMs());
        assertEquals(90_000L, engine.faceDownMs());
    }



    /**
     * Tests token cancels pending strike and excludes time.
     */
    @Test
    public void tokenCancelsPendingStrikeAndExcludesTime() {
        FakeClock clock = new FakeClock();
        SessionEngine engine = newEngine(clock, 60, 5);

        engine.start();
        engine.onFaceDown();
        clock.advance(10_000);
        engine.onLift(7L);
        clock.advance(2_000);
        assertEquals(2_000L, engine.awayMs());

        assertEquals(EngineState.Token, engine.onToken());
        assertEquals(1, engine.getTokensUsed());
        assertEquals(0, engine.getStrikes());
        assertEquals(300_000L, engine.tokenRemainingMs());

        clock.advance(300_000);
        assertEquals(2_000L, engine.awayMs());
        assertEquals(EngineState.WaitDown, engine.tick());
        assertEquals(0, engine.getStrikes());
        assertEquals(2_000L, engine.awayMs());

        clock.advance(4_000);
        assertEquals(6_000L, engine.awayMs());

        engine.onFaceDown();
        assertEquals(EngineState.Run, engine.getState());
        assertEquals(6_000L, engine.awayMs());
        assertEquals(50_000L, engine.remainingMs());

        PickupEvent pickup = engine.getPickups().get(0);
        assertFalse(pickup.getWasStrike());
        assertEquals(2_000L, pickup.getDurationMs());
        assertEquals(0, pickup.getPenaltySec());
    }



    /**
     * Tests strict mode doubles penalty each strike.
     */
    @Test
    public void strictModeDoublesPenaltyEachStrike() {
        FakeClock clock = new FakeClock();
        SessionEngine engine = newEngine(clock, 60, 1, true);

        engine.start();
        engine.onFaceDown();
        clock.advance(10_000);

        causeStrike(clock, engine);
        assertEquals(1, engine.getStrikes());
        assertEquals(30, engine.getLastPenaltySec());
        assertEquals(30, engine.getPenaltySec());

        engine.onFaceDown();
        clock.advance(1_000);
        causeStrike(clock, engine);
        assertEquals(2, engine.getStrikes());
        assertEquals(60, engine.getLastPenaltySec());
        assertEquals(90, engine.getPenaltySec());

        engine.onFaceDown();
        clock.advance(1_000);
        causeStrike(clock, engine);
        assertEquals(3, engine.getStrikes());
        assertEquals(120, engine.getLastPenaltySec());
        assertEquals(210, engine.getPenaltySec());
    }



    /**
     * Tests pause freezes timer and excludes paused time from away.
     */
    @Test
    public void pauseFreezesTimerAndExcludesPausedTimeFromAway() {
        FakeClock clock = new FakeClock();
        SessionEngine engine = newEngine(clock);

        engine.start();
        engine.onFaceDown();
        clock.advance(10_000);

        assertEquals(EngineState.Pause, engine.togglePause());
        clock.advance(60_000);
        assertEquals(EngineState.Pause, engine.tick());
        assertEquals(50_000L, engine.remainingMs());
        assertEquals(10_000L, engine.faceDownMs());

        assertEquals(EngineState.Run, engine.togglePause());
        clock.advance(5_000);
        assertEquals(45_000L, engine.remainingMs());
        assertEquals(15_000L, engine.faceDownMs());

        engine.onLift(1L);
        clock.advance(1_000);
        assertEquals(1_000L, engine.awayMs());
    }



    /**
     * Tests call freeze extends grace deadline.
     */
    @Test
    public void callFreezeExtendsGraceDeadline() {
        FakeClock clock = new FakeClock();
        SessionEngine engine = newEngine(clock, 60, 5);

        engine.start();
        engine.onFaceDown();
        clock.advance(10_000);
        engine.onLift(1L);
        clock.advance(3_000);

        engine.pauseGraceForCall();
        assertEquals(2_000L, engine.graceRemainingMs());
        clock.advance(60_000);
        engine.tick();

        assertEquals(EngineState.GraceState, engine.getState());
        assertEquals(0, engine.getStrikes());
        assertEquals(2_000L, engine.graceRemainingMs());

        engine.resumeGraceAfterCall();
        assertEquals(2_000L, engine.graceRemainingMs());

        clock.advance(1_999);
        engine.tick();
        assertEquals(EngineState.GraceState, engine.getState());
        assertEquals(0, engine.getStrikes());

        clock.advance(1);
        assertEquals(EngineState.WaitDown, engine.tick());
        assertEquals(1, engine.getStrikes());
    }



    /**
     * Tests call freeze also extends token deadline.
     */
    @Test
    public void callFreezeAlsoExtendsTokenDeadline() {
        FakeClock clock = new FakeClock();
        SessionEngine engine = newEngine(clock, 60, 5);

        engine.start();
        engine.onFaceDown();
        clock.advance(10_000);
        engine.onLift(1L);
        clock.advance(2_000);
        engine.onToken();
        assertEquals(EngineState.Token, engine.getState());

        engine.pauseGraceForCall();
        clock.advance(600_000);
        engine.tick();
        assertEquals(EngineState.Token, engine.getState());
        assertEquals(300_000L, engine.tokenRemainingMs());

        engine.resumeGraceAfterCall();
        clock.advance(300_000);
        assertEquals(EngineState.WaitDown, engine.tick());
        assertEquals(0, engine.getStrikes());
    }



    /**
     * Tests completion produces final metrics.
     */
    @Test
    public void completionProducesFinalMetrics() {
        FakeClock clock = new FakeClock();
        SessionEngine engine = newEngine(clock, 2, 5);

        engine.start();
        engine.onFaceDown();
        clock.advance(2_100);
        assertEquals(EngineState.Done, engine.tick());

        assertEquals(0L, engine.remainingMs());
        assertEquals(2_000L, engine.faceDownMs());
        assertEquals(0L, engine.awayMs());

        SessionMetrics metrics = engine.metrics(123_456L);
        assertTrue(metrics.getCompleted());
        assertEquals(2, metrics.getPlannedSec());
        assertEquals(2_000L, metrics.getFaceDownSec());
        assertEquals(0L, metrics.getAwaySec());
        assertEquals(0, metrics.getStrikes());
        assertEquals(0, metrics.getGraceReturns());
        assertEquals(0, metrics.getTokensUsed());
        assertEquals(0, metrics.getPenaltySec());
        assertFalse(metrics.getStrict());
        assertEquals(100, ScoreCalculator.score(
                metrics.getFaceDownSec(), metrics.getAwaySec(), metrics.getStrikes()));

        clock.advance(5_000);
        engine.tick();
        assertEquals(2_000L, engine.faceDownMs());
        assertEquals(0L, engine.remainingMs());
    }



    /**
     * Tests abort stops session with partial metrics.
     */
    @Test
    public void abortStopsSessionWithPartialMetrics() {
        FakeClock clock = new FakeClock();
        SessionEngine engine = newEngine(clock);

        engine.start();
        engine.onFaceDown();
        clock.advance(5_000);

        assertEquals(EngineState.Stop, engine.abort());
        SessionMetrics metrics = engine.metrics(99L);
        assertFalse(metrics.getCompleted());
        assertEquals(5_000L, metrics.getFaceDownSec());
        assertEquals(0L, metrics.getAwaySec());
        assertEquals(55_000L, engine.remainingMs());

        assertEquals(EngineState.Stop, engine.tick());

        assertEquals(EngineState.Arm, engine.start());
        assertEquals(0L, engine.faceDownMs());
        assertEquals(0, engine.getStrikes());
    }



    /**
     * Tests invalid out of order calls are ignored.
     */
    @Test
    public void invalidOutOfOrderCallsAreIgnored() {
        FakeClock clock = new FakeClock();
        SessionEngine engine = newEngine(clock);

        engine.onLift(1L);
        engine.onToken();
        engine.togglePause();
        engine.tick();
        engine.abort();
        assertEquals(EngineState.Stop, engine.getState());

        assertEquals(EngineState.Arm, engine.start());
        engine.onLift(2L);
        engine.onToken();
        engine.togglePause();
        assertEquals(EngineState.Arm, engine.getState());

        assertEquals(EngineState.Arm, engine.start());

        engine.onFaceDown();
        clock.advance(1_000);
        engine.onFaceDown();
        assertEquals(EngineState.Run, engine.getState());
        assertEquals(59_000L, engine.remainingMs());

        engine.abort();
        assertEquals(EngineState.Stop, engine.getState());
    }



    /**
     * Tests injected penalty function is used.
     */
    @Test
    public void injectedPenaltyFunctionIsUsed() {
        FakeClock clock = new FakeClock();
        SessionEngine engine = new SessionEngine(
                new SessionConfig(60, 3L, true, 1),
                clock::getNow,
                strike -> 7
        );

        engine.start();
        engine.onFaceDown();
        clock.advance(5_000);
        causeStrike(clock, engine);

        assertEquals(1, engine.getStrikes());
        assertEquals(7, engine.getPenaltySec());
        assertEquals(7, engine.getLastPenaltySec());
        assertEquals(62_000L, engine.remainingMs());
    }



    /**
     * Tests cause strike.
     *
     * @param clock monotonic clock
     * @param engine the engine
     */
    private void causeStrike(FakeClock clock, SessionEngine engine) {
        engine.onLift(0L);
        clock.advance(Math.max(engine.graceRemainingMs(), 1L));
        engine.tick();
    }
}
