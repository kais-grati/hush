package com.hush.focus.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FaceDownDetectorTest {

    private class FakeClock(var now: Long = 0L) {
        fun advance(deltaMs: Long) {
            now += deltaMs
        }
    }

    private fun detector(clock: FakeClock) = FaceDownDetector(clock = clock::now)

    private fun enterFaceDown(clock: FakeClock, detector: FaceDownDetector) {
        var transition = Transition.NONE
        for (i in 0..20) {
            if (i > 0) clock.advance(50)
            transition = detector.onSample(0f, 0f, -9.81f)
        }
        assertEquals(Transition.ENTERED_FACE_DOWN, transition)
        assertTrue(detector.isFaceDown)
    }

    @Test
    fun steadyFaceDownEntersAfterOneSecond() {
        val clock = FakeClock()
        val detector = detector(clock)

        for (i in 0..19) {
            if (i > 0) clock.advance(50)
            assertEquals(Transition.NONE, detector.onSample(0f, 0f, -9.81f))
        }
        clock.advance(50)
        assertEquals(Transition.ENTERED_FACE_DOWN, detector.onSample(0f, 0f, -9.81f))
        assertTrue(detector.isFaceDown)
    }

    @Test
    fun tableBumpDoesNotEnterFaceDown() {
        val clock = FakeClock()
        val detector = detector(clock)

        var entered = false
        for (i in 0..60) {
            if (i > 0) clock.advance(50)
            val z = if (i == 10 || i == 11) 45f else 9.81f
            val x = if (i == 10) 30f else 0f
            val transition = detector.onSample(x, 0f, z)
            if (transition == Transition.ENTERED_FACE_DOWN) entered = true
        }

        assertFalse(entered)
        assertFalse(detector.isFaceDown)
    }

    @Test
    fun liftAfterFaceDownExitsAfterThreeHundredMillis() {
        val clock = FakeClock()
        val detector = detector(clock)
        enterFaceDown(clock, detector)

        clock.advance(50)
        assertEquals(Transition.NONE, detector.onSample(0f, 0f, 9.81f))

        clock.advance(250)
        assertEquals(Transition.NONE, detector.onSample(0f, 0f, 9.81f))

        clock.advance(50)
        assertEquals(Transition.EXITED_FACE_DOWN, detector.onSample(0f, 0f, 9.81f))
        assertFalse(detector.isFaceDown)
    }

    @Test
    fun shortLiftDoesNotExit() {
        val clock = FakeClock()
        val detector = detector(clock)
        enterFaceDown(clock, detector)

        // Two lifted samples are smoothed away before the 300 ms exit hold
        // can complete once the phone is put back down.
        repeat(2) {
            clock.advance(50)
            assertEquals(Transition.NONE, detector.onSample(0f, 0f, 9.81f))
        }

        repeat(20) {
            clock.advance(50)
            assertEquals(Transition.NONE, detector.onSample(0f, 0f, -9.81f))
        }

        assertTrue(detector.isFaceDown)
    }

    @Test
    fun jitterDoesNotCauseFalseTransitions() {
        val clock = FakeClock()
        val detector = detector(clock)

        var transition = Transition.NONE
        for (i in 0..20) {
            if (i > 0) clock.advance(50)
            val z = -9.81f + if (i % 2 == 0) 0.05f else -0.05f
            val x = 0.4f * if (i % 3 == 0) 1f else -1f
            transition = detector.onSample(x, -0.2f, z)
        }
        assertEquals(Transition.ENTERED_FACE_DOWN, transition)

        repeat(20) {
            clock.advance(50)
            val z = -9.81f + if (it % 2 == 0) 0.05f else -0.05f
            assertEquals(Transition.NONE, detector.onSample(0.4f, -0.2f, z))
        }
        assertTrue(detector.isFaceDown)
    }

    @Test
    fun proximityShortensRequiredHoldToSixHundredMillis() {
        val clock = FakeClock()
        val detector = detector(clock)

        assertEquals(Transition.NONE, detector.onSample(0f, 0f, -9.81f, proximityNear = false))

        clock.advance(550)
        assertEquals(Transition.NONE, detector.onSample(0f, 0f, -9.81f, proximityNear = false))

        clock.advance(50)
        assertEquals(Transition.ENTERED_FACE_DOWN, detector.onSample(0f, 0f, -9.81f, proximityNear = true))
        assertTrue(detector.isFaceDown)
    }

    @Test
    fun proximityFromStartNeedsOnlySixHundredMillis() {
        val clock = FakeClock()
        val detector = detector(clock)

        assertEquals(Transition.NONE, detector.onSample(0f, 0f, -9.81f, proximityNear = true))
        clock.advance(599)
        assertEquals(Transition.NONE, detector.onSample(0f, 0f, -9.81f, proximityNear = true))
        clock.advance(1)
        assertEquals(Transition.ENTERED_FACE_DOWN, detector.onSample(0f, 0f, -9.81f, proximityNear = true))
    }

    @Test
    fun conditionBreakResetsEnterCandidate() {
        val clock = FakeClock()
        val detector = detector(clock)

        detector.onSample(0f, 0f, -9.81f)
        clock.advance(800)
        detector.onSample(0f, 0f, -9.81f)
        // Orientation breaks before the hold completes.
        clock.advance(50)
        detector.onSample(0f, 0f, 9.81f)

        // Let the filter settle back into the face-down range. The first
        // qualifying sample is at t = 1100 and starts a fresh hold.
        repeat(5) {
            clock.advance(50)
            detector.onSample(0f, 0f, -9.81f)
        }

        clock.advance(999)
        assertEquals(Transition.NONE, detector.onSample(0f, 0f, -9.81f))
        clock.advance(1)
        assertEquals(Transition.ENTERED_FACE_DOWN, detector.onSample(0f, 0f, -9.81f))
    }

    @Test
    fun resetClearsState() {
        val clock = FakeClock()
        val detector = detector(clock)
        enterFaceDown(clock, detector)

        detector.reset()
        assertFalse(detector.isFaceDown)

        clock.advance(50)
        assertEquals(Transition.NONE, detector.onSample(0f, 0f, -9.81f))
        clock.advance(1000)
        assertEquals(Transition.ENTERED_FACE_DOWN, detector.onSample(0f, 0f, -9.81f))
    }
}
