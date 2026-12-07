package com.hush.focus.domain

data class SessionConfig(
    val plannedSec: Int,
    val soundId: Long?,
    val strict: Boolean,
    val graceSec: Int
)

sealed interface EngineState {
    data object Arm : EngineState
    data object Run : EngineState
    data object GraceState : EngineState
    data object WaitDown : EngineState
    data object Token : EngineState
    data object Pause : EngineState
    data object Done : EngineState
    data object Stop : EngineState
}

data class PickupEvent(
    val wallClockMillis: Long,
    val durationMs: Long,
    val wasStrike: Boolean,
    val penaltySec: Int
)

data class SessionMetrics(
    val plannedSec: Int,
    val faceDownSec: Long,
    val awaySec: Long,
    val strikes: Int,
    val graceReturns: Int,
    val tokensUsed: Int,
    val penaltySec: Int,
    val completed: Boolean,
    val strict: Boolean
)

/**
 * Pure, Android-free session state machine.
 *
 * Duration accounting always derives from the injected monotonic clock and
 * accumulated segments. Calling [tick] only evaluates deadlines and state
 * transitions; time itself is never advanced by tick counts.
 */
class SessionEngine(
    private val config: SessionConfig,
    private val clock: () -> Long,
    private val penaltySeconds: (Int) -> Int = { strike ->
        PenaltyCalculator.penaltySeconds(strike, config.strict)
    }
) {
    private var currentState: EngineState = EngineState.Stop

    private var runningAccumMs: Long = 0L
    private var runningSegmentStartMs: Long? = null

    private var awayAccumMs: Long = 0L
    private var awaySegmentStartMs: Long? = null

    private var strikeCount: Int = 0
    private var penaltyTotalSec: Int = 0
    private var lastStrikePenaltySec: Int = 0
    private var graceReturnCount: Int = 0
    private var tokenUseCount: Int = 0
    private val pickupEvents = mutableListOf<PickupEvent>()

    private var graceDeadlineMs: Long = 0L
    private var graceStartedMs: Long = 0L
    private var liftWallClockMs: Long = 0L
    private var tokenDeadlineMs: Long = 0L

    private var graceFrozenForCall: Boolean = false
    private var frozenGraceRemainingMs: Long = 0L
    private var tokenFrozenForCall: Boolean = false
    private var frozenTokenRemainingMs: Long = 0L

    private val plannedMs: Long = config.plannedSec.coerceAtLeast(0).toLong() * 1000L
    private val graceMs: Long = config.graceSec.coerceAtLeast(0).toLong() * 1000L

    val state: EngineState
        get() = currentState

    val strikes: Int
        get() = strikeCount

    val penaltySec: Int
        get() = penaltyTotalSec

    val graceReturns: Int
        get() = graceReturnCount

    val tokensUsed: Int
        get() = tokenUseCount

    val pickups: List<PickupEvent>
        get() = pickupEvents.toList()

    val lastPenaltySec: Int
        get() = lastStrikePenaltySec

    fun start(): EngineState {
        when (currentState) {
            EngineState.Stop, EngineState.Done -> {
                resetState()
                currentState = EngineState.Arm
            }
            else -> Unit // Already active; ignore duplicate starts.
        }
        return currentState
    }

    fun onFaceDown(): EngineState {
        val now = clock()
        when (currentState) {
            EngineState.Arm -> {
                currentState = EngineState.Run
                runningSegmentStartMs = now
            }

            EngineState.GraceState -> {
                recordNonStrikePickup(now)
                graceReturnCount += 1
                graceDeadlineMs = 0L
                graceFrozenForCall = false
                stopAway(now)
                currentState = EngineState.Run
                runningSegmentStartMs = now
            }

            EngineState.WaitDown -> {
                stopAway(now)
                currentState = EngineState.Run
                runningSegmentStartMs = now
            }

            EngineState.Token -> {
                tokenDeadlineMs = 0L
                tokenFrozenForCall = false
                currentState = EngineState.Run
                runningSegmentStartMs = now
            }

            else -> Unit
        }
        return currentState
    }

    fun onLift(wallClockMillis: Long): EngineState {
        if (currentState != EngineState.Run) return currentState

        val now = clock()
        closeRunningSegment(now)
        currentState = EngineState.GraceState
        graceStartedMs = now
        graceDeadlineMs = now + graceMs
        liftWallClockMs = wallClockMillis
        graceFrozenForCall = false
        startAway(now)
        return currentState
    }

    fun onToken(): EngineState {
        if (currentState != EngineState.GraceState) return currentState

        val now = clock()
        recordNonStrikePickup(now)
        tokenUseCount += 1
        stopAway(now)
        graceDeadlineMs = 0L
        graceFrozenForCall = false
        currentState = EngineState.Token
        tokenDeadlineMs = now + TOKEN_PAUSE_MS
        return currentState
    }

    fun togglePause(): EngineState {
        val now = clock()
        when (currentState) {
            EngineState.Run -> {
                closeRunningSegment(now)
                currentState = EngineState.Pause
            }

            EngineState.Pause -> {
                currentState = EngineState.Run
                runningSegmentStartMs = now
            }

            else -> Unit
        }
        return currentState
    }

    fun tick(): EngineState {
        val now = clock()
        when (currentState) {
            EngineState.Run -> {
                val target = targetMs()
                if (runningElapsed(now) >= target) {
                    // Finish exactly on the planned + penalty boundary.
                    runningAccumMs = target
                    runningSegmentStartMs = null
                    stopAway(now)
                    currentState = EngineState.Done
                }
            }

            EngineState.GraceState -> {
                if (!graceFrozenForCall && now >= graceDeadlineMs) {
                    applyStrike(now)
                }
            }

            EngineState.Token -> {
                if (!tokenFrozenForCall && now >= tokenDeadlineMs) {
                    tokenDeadlineMs = 0L
                    currentState = EngineState.WaitDown
                    // Token time is excluded from away time; WaitingFaceDown
                    // time starts accruing again now.
                    startAway(now)
                }
            }

            else -> Unit
        }
        return currentState
    }

    fun abort(): EngineState {
        if (currentState == EngineState.Done || currentState == EngineState.Stop) {
            return currentState
        }
        val now = clock()
        if (currentState == EngineState.Run) {
            closeRunningSegment(now)
        }
        stopAway(now)
        currentState = EngineState.Stop
        return currentState
    }

    /** Freezes the grace (or token) deadline while a call is in progress. */
    fun pauseGraceForCall() {
        val now = clock()
        when (currentState) {
            EngineState.GraceState -> {
                if (!graceFrozenForCall) {
                    frozenGraceRemainingMs = (graceDeadlineMs - now).coerceAtLeast(0L)
                    graceFrozenForCall = true
                }
            }

            EngineState.Token -> {
                if (!tokenFrozenForCall) {
                    frozenTokenRemainingMs = (tokenDeadlineMs - now).coerceAtLeast(0L)
                    tokenFrozenForCall = true
                }
            }

            else -> Unit
        }
    }

    /** Resumes deadlines frozen by [pauseGraceForCall]. */
    fun resumeGraceAfterCall() {
        val now = clock()
        if (graceFrozenForCall) {
            if (currentState == EngineState.GraceState) {
                graceDeadlineMs = now + frozenGraceRemainingMs
            }
            graceFrozenForCall = false
        }
        if (tokenFrozenForCall) {
            if (currentState == EngineState.Token) {
                tokenDeadlineMs = now + frozenTokenRemainingMs
            }
            tokenFrozenForCall = false
        }
    }

    fun remainingMs(): Long {
        return (targetMs() - runningElapsed(clock())).coerceAtLeast(0L)
    }

    fun faceDownMs(): Long {
        return runningElapsed(clock()).coerceIn(0L, targetMs())
    }

    fun awayMs(): Long {
        return awayAccumMs + activeAwayElapsed(clock())
    }

    fun graceRemainingMs(): Long {
        if (currentState != EngineState.GraceState) return 0L
        if (graceFrozenForCall) return frozenGraceRemainingMs
        return (graceDeadlineMs - clock()).coerceAtLeast(0L)
    }

    fun tokenRemainingMs(): Long {
        if (currentState != EngineState.Token) return 0L
        if (tokenFrozenForCall) return frozenTokenRemainingMs
        return (tokenDeadlineMs - clock()).coerceAtLeast(0L)
    }

    @Suppress("UNUSED_PARAMETER")
    fun metrics(endedAtWallClock: Long): SessionMetrics {
        return SessionMetrics(
            plannedSec = config.plannedSec,
            faceDownSec = faceDownMs(),
            awaySec = awayMs(),
            strikes = strikeCount,
            graceReturns = graceReturnCount,
            tokensUsed = tokenUseCount,
            penaltySec = penaltyTotalSec,
            completed = currentState == EngineState.Done,
            strict = config.strict
        )
    }

    private fun resetState() {
        runningAccumMs = 0L
        runningSegmentStartMs = null
        awayAccumMs = 0L
        awaySegmentStartMs = null
        strikeCount = 0
        penaltyTotalSec = 0
        lastStrikePenaltySec = 0
        graceReturnCount = 0
        tokenUseCount = 0
        pickupEvents.clear()
        graceDeadlineMs = 0L
        graceStartedMs = 0L
        liftWallClockMs = 0L
        tokenDeadlineMs = 0L
        graceFrozenForCall = false
        frozenGraceRemainingMs = 0L
        tokenFrozenForCall = false
        frozenTokenRemainingMs = 0L
    }

    private fun targetMs(): Long = plannedMs + penaltyTotalSec.toLong() * 1000L

    private fun runningElapsed(now: Long): Long {
        val segment = runningSegmentStartMs
            ?.let { (now - it).coerceAtLeast(0L) }
            ?: 0L
        return (runningAccumMs + segment).coerceAtLeast(0L)
    }

    private fun closeRunningSegment(now: Long) {
        val started = runningSegmentStartMs ?: return
        runningAccumMs += (now - started).coerceAtLeast(0L)
        runningSegmentStartMs = null
    }

    private fun startAway(now: Long) {
        if (awaySegmentStartMs == null) {
            awaySegmentStartMs = now
        }
    }

    private fun stopAway(now: Long) {
        val started = awaySegmentStartMs ?: return
        awayAccumMs += (now - started).coerceAtLeast(0L)
        awaySegmentStartMs = null
    }

    private fun activeAwayElapsed(now: Long): Long {
        return awaySegmentStartMs
            ?.let { (now - it).coerceAtLeast(0L) }
            ?: 0L
    }

    private fun recordNonStrikePickup(now: Long) {
        pickupEvents += PickupEvent(
            wallClockMillis = liftWallClockMs,
            durationMs = (now - graceStartedMs).coerceAtLeast(0L),
            wasStrike = false,
            penaltySec = 0
        )
    }

    private fun applyStrike(now: Long) {
        strikeCount += 1
        val penalty = penaltySeconds(strikeCount).coerceAtLeast(0)
        lastStrikePenaltySec = penalty
        penaltyTotalSec += penalty
        pickupEvents += PickupEvent(
            wallClockMillis = liftWallClockMs,
            durationMs = (now - graceStartedMs).coerceAtLeast(0L),
            wasStrike = true,
            penaltySec = penalty
        )
        graceDeadlineMs = 0L
        graceFrozenForCall = false
        currentState = EngineState.WaitDown
        // Away time keeps accruing while the phone is waiting to be put down.
        startAway(graceStartedMs)
    }

    private companion object {
        const val TOKEN_PAUSE_MS = 5L * 60L * 1000L
    }
}
