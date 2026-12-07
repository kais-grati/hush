package com.hush.focus.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionEngineTest {

    private class FakeClock(var now: Long = 0L) {
        fun advance(deltaMs: Long) {
            now += deltaMs
        }
    }

    private fun newEngine(
        clock: FakeClock,
        plannedSec: Int = 60,
        graceSec: Int = 5,
        strict: Boolean = false
    ): SessionEngine = SessionEngine(
        config = SessionConfig(
            plannedSec = plannedSec,
            soundId = null,
            strict = strict,
            graceSec = graceSec
        ),
        clock = clock::now
    )

    @Test
    fun startEntersArmingAndFaceDownStartsRunning() {
        val clock = FakeClock()
        val engine = newEngine(clock)

        assertEquals(EngineState.Stop, engine.state)
        assertEquals(EngineState.Arm, engine.start())
        assertEquals(EngineState.Arm, engine.state)

        assertEquals(EngineState.Run, engine.onFaceDown())
        assertEquals(EngineState.Run, engine.state)
        assertEquals(60_000L, engine.remainingMs())
        assertEquals(0L, engine.faceDownMs())
        assertEquals(0L, engine.awayMs())
    }

    @Test
    fun remainingDecreasesOnlyWhileRunning() {
        val clock = FakeClock()
        val engine = newEngine(clock)

        engine.start()
        engine.onFaceDown()
        clock.advance(10_000)
        assertEquals(50_000L, engine.remainingMs())
        assertEquals(10_000L, engine.faceDownMs())

        // No tick call is needed for time accounting.
        clock.advance(5_000)
        assertEquals(45_000L, engine.remainingMs())
        assertEquals(15_000L, engine.faceDownMs())

        engine.onLift(1_700_000_000_000L)
        assertEquals(EngineState.GraceState, engine.state)
        clock.advance(3_000)
        assertEquals(45_000L, engine.remainingMs())
        assertEquals(15_000L, engine.faceDownMs())
        assertEquals(3_000L, engine.awayMs())
        assertEquals(2_000L, engine.graceRemainingMs())

        engine.onFaceDown()
        assertEquals(EngineState.Run, engine.state)
        assertEquals(1, engine.graceReturns)
        assertEquals(3_000L, engine.awayMs())
        assertEquals(0L, engine.graceRemainingMs())

        clock.advance(5_000)
        assertEquals(40_000L, engine.remainingMs())
        assertEquals(20_000L, engine.faceDownMs())
        assertEquals(0, engine.strikes)

        assertEquals(1, engine.pickups.size)
        val pickup = engine.pickups.single()
        assertEquals(1_700_000_000_000L, pickup.wallClockMillis)
        assertEquals(3_000L, pickup.durationMs)
        assertFalse(pickup.wasStrike)
        assertEquals(0, pickup.penaltySec)
    }

    @Test
    fun graceExpiryAppliesStrikeAndPenalty() {
        val clock = FakeClock()
        val engine = newEngine(clock, plannedSec = 60, graceSec = 5)

        engine.start()
        engine.onFaceDown()
        clock.advance(10_000)
        engine.onLift(42L)
        clock.advance(5_000)

        assertEquals(EngineState.GraceState, engine.state)
        assertEquals(EngineState.WaitDown, engine.tick())

        assertEquals(1, engine.strikes)
        assertEquals(30, engine.penaltySec)
        assertEquals(30, engine.lastPenaltySec)
        // 60s planned + 30s penalty - 10s already run.
        assertEquals(80_000L, engine.remainingMs())
        assertEquals(10_000L, engine.faceDownMs())
        assertEquals(5_000L, engine.awayMs())

        val pickup = engine.pickups.single()
        assertTrue(pickup.wasStrike)
        assertEquals(42L, pickup.wallClockMillis)
        assertEquals(5_000L, pickup.durationMs)
        assertEquals(30, pickup.penaltySec)

        // Waiting face-down freezes the session timer but keeps away time.
        clock.advance(20_000)
        engine.tick()
        assertEquals(EngineState.WaitDown, engine.state)
        assertEquals(80_000L, engine.remainingMs())
        assertEquals(25_000L, engine.awayMs())

        engine.onFaceDown()
        assertEquals(EngineState.Run, engine.state)
        assertEquals(10_000L, engine.faceDownMs())
        assertEquals(25_000L, engine.awayMs())

        clock.advance(70_000)
        engine.tick()
        assertEquals(EngineState.Run, engine.state)
        assertEquals(10_000L, engine.remainingMs())

        clock.advance(10_000)
        assertEquals(EngineState.Done, engine.tick())
        assertEquals(0L, engine.remainingMs())
        assertEquals(90_000L, engine.faceDownMs())
    }

    @Test
    fun tokenCancelsPendingStrikeAndExcludesTime() {
        val clock = FakeClock()
        val engine = newEngine(clock, plannedSec = 60, graceSec = 5)

        engine.start()
        engine.onFaceDown()
        clock.advance(10_000)
        engine.onLift(7L)
        clock.advance(2_000)
        assertEquals(2_000L, engine.awayMs())

        assertEquals(EngineState.Token, engine.onToken())
        assertEquals(1, engine.tokensUsed)
        assertEquals(0, engine.strikes)
        assertEquals(300_000L, engine.tokenRemainingMs())

        // Time spent in TokenPause is not away time.
        clock.advance(300_000)
        assertEquals(2_000L, engine.awayMs())
        assertEquals(EngineState.WaitDown, engine.tick())
        assertEquals(0, engine.strikes)
        assertEquals(2_000L, engine.awayMs())

        // Away time resumes while waiting to be put down again.
        clock.advance(4_000)
        assertEquals(6_000L, engine.awayMs())

        engine.onFaceDown()
        assertEquals(EngineState.Run, engine.state)
        assertEquals(6_000L, engine.awayMs())
        assertEquals(50_000L, engine.remainingMs())

        val pickup = engine.pickups.single()
        assertFalse(pickup.wasStrike)
        assertEquals(2_000L, pickup.durationMs)
        assertEquals(0, pickup.penaltySec)
    }

    @Test
    fun strictModeDoublesPenaltyEachStrike() {
        val clock = FakeClock()
        val engine = newEngine(clock, plannedSec = 60, graceSec = 1, strict = true)

        engine.start()
        engine.onFaceDown()
        clock.advance(10_000)

        causeStrike(clock, engine)
        assertEquals(1, engine.strikes)
        assertEquals(30, engine.lastPenaltySec)
        assertEquals(30, engine.penaltySec)

        engine.onFaceDown()
        clock.advance(1_000)
        causeStrike(clock, engine)
        assertEquals(2, engine.strikes)
        assertEquals(60, engine.lastPenaltySec)
        assertEquals(90, engine.penaltySec)

        engine.onFaceDown()
        clock.advance(1_000)
        causeStrike(clock, engine)
        assertEquals(3, engine.strikes)
        assertEquals(120, engine.lastPenaltySec)
        assertEquals(210, engine.penaltySec)
    }

    @Test
    fun pauseFreezesTimerAndExcludesPausedTimeFromAway() {
        val clock = FakeClock()
        val engine = newEngine(clock)

        engine.start()
        engine.onFaceDown()
        clock.advance(10_000)

        assertEquals(EngineState.Pause, engine.togglePause())
        clock.advance(60_000)
        assertEquals(EngineState.Pause, engine.tick())
        assertEquals(50_000L, engine.remainingMs())
        assertEquals(10_000L, engine.faceDownMs())

        assertEquals(EngineState.Run, engine.togglePause())
        clock.advance(5_000)
        assertEquals(45_000L, engine.remainingMs())
        assertEquals(15_000L, engine.faceDownMs())

        engine.onLift(1L)
        clock.advance(1_000)
        assertEquals(1_000L, engine.awayMs())
    }

    @Test
    fun callFreezeExtendsGraceDeadline() {
        val clock = FakeClock()
        val engine = newEngine(clock, plannedSec = 60, graceSec = 5)

        engine.start()
        engine.onFaceDown()
        clock.advance(10_000)
        engine.onLift(1L)
        clock.advance(3_000)

        engine.pauseGraceForCall()
        assertEquals(2_000L, engine.graceRemainingMs())
        clock.advance(60_000)
        engine.tick()

        assertEquals(EngineState.GraceState, engine.state)
        assertEquals(0, engine.strikes)
        assertEquals(2_000L, engine.graceRemainingMs())

        engine.resumeGraceAfterCall()
        assertEquals(2_000L, engine.graceRemainingMs())

        clock.advance(1_999)
        engine.tick()
        assertEquals(EngineState.GraceState, engine.state)
        assertEquals(0, engine.strikes)

        clock.advance(1)
        assertEquals(EngineState.WaitDown, engine.tick())
        assertEquals(1, engine.strikes)
    }

    @Test
    fun callFreezeAlsoExtendsTokenDeadline() {
        val clock = FakeClock()
        val engine = newEngine(clock, plannedSec = 60, graceSec = 5)

        engine.start()
        engine.onFaceDown()
        clock.advance(10_000)
        engine.onLift(1L)
        clock.advance(2_000)
        engine.onToken()
        assertEquals(EngineState.Token, engine.state)

        engine.pauseGraceForCall()
        clock.advance(600_000)
        engine.tick()
        assertEquals(EngineState.Token, engine.state)
        assertEquals(300_000L, engine.tokenRemainingMs())

        engine.resumeGraceAfterCall()
        clock.advance(300_000)
        assertEquals(EngineState.WaitDown, engine.tick())
        assertEquals(0, engine.strikes)
    }

    @Test
    fun completionProducesFinalMetrics() {
        val clock = FakeClock()
        val engine = newEngine(clock, plannedSec = 2, graceSec = 5)

        engine.start()
        engine.onFaceDown()
        clock.advance(2_100)
        assertEquals(EngineState.Done, engine.tick())

        assertEquals(0L, engine.remainingMs())
        assertEquals(2_000L, engine.faceDownMs())
        assertEquals(0L, engine.awayMs())

        val metrics = engine.metrics(123_456L)
        assertTrue(metrics.completed)
        assertEquals(2, metrics.plannedSec)
        assertEquals(2_000L, metrics.faceDownSec)
        assertEquals(0L, metrics.awaySec)
        assertEquals(0, metrics.strikes)
        assertEquals(0, metrics.graceReturns)
        assertEquals(0, metrics.tokensUsed)
        assertEquals(0, metrics.penaltySec)
        assertFalse(metrics.strict)
        assertEquals(100, ScoreCalculator.score(metrics.faceDownSec, metrics.awaySec, metrics.strikes))

        // Extra ticks must not change the final totals.
        clock.advance(5_000)
        engine.tick()
        assertEquals(2_000L, engine.faceDownMs())
        assertEquals(0L, engine.remainingMs())
    }

    @Test
    fun abortStopsSessionWithPartialMetrics() {
        val clock = FakeClock()
        val engine = newEngine(clock)

        engine.start()
        engine.onFaceDown()
        clock.advance(5_000)

        assertEquals(EngineState.Stop, engine.abort())
        val metrics = engine.metrics(99L)
        assertFalse(metrics.completed)
        assertEquals(5_000L, metrics.faceDownSec)
        assertEquals(0L, metrics.awaySec)
        assertEquals(55_000L, engine.remainingMs())

        assertEquals(EngineState.Stop, engine.tick())

        // A new session can be started after stopping.
        assertEquals(EngineState.Arm, engine.start())
        assertEquals(0L, engine.faceDownMs())
        assertEquals(0, engine.strikes)
    }

    @Test
    fun invalidOutOfOrderCallsAreIgnored() {
        val clock = FakeClock()
        val engine = newEngine(clock)

        engine.onLift(1L)
        engine.onToken()
        engine.togglePause()
        engine.tick()
        engine.abort()
        assertEquals(EngineState.Stop, engine.state)

        assertEquals(EngineState.Arm, engine.start())
        engine.onLift(2L)
        engine.onToken()
        engine.togglePause()
        assertEquals(EngineState.Arm, engine.state)

        // A duplicate start must not reset an active session.
        assertEquals(EngineState.Arm, engine.start())

        engine.onFaceDown()
        clock.advance(1_000)
        engine.onFaceDown()
        assertEquals(EngineState.Run, engine.state)
        assertEquals(59_000L, engine.remainingMs())

        engine.abort()
        assertEquals(EngineState.Stop, engine.state)
    }

    @Test
    fun injectedPenaltyFunctionIsUsed() {
        val clock = FakeClock()
        val engine = SessionEngine(
            config = SessionConfig(plannedSec = 60, soundId = 3L, strict = true, graceSec = 1),
            clock = clock::now,
            penaltySeconds = { 7 }
        )

        engine.start()
        engine.onFaceDown()
        clock.advance(5_000)
        causeStrike(clock, engine)

        assertEquals(1, engine.strikes)
        assertEquals(7, engine.penaltySec)
        assertEquals(7, engine.lastPenaltySec)
        assertEquals(62_000L, engine.remainingMs())
    }

    private fun causeStrike(clock: FakeClock, engine: SessionEngine) {
        engine.onLift(0L)
        clock.advance(engine.graceRemainingMs().coerceAtLeast(1L))
        engine.tick()
    }
}
