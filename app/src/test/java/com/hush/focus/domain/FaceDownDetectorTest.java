package com.hush.focus.domain;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Tests for face down detector behavior.
 */
public class FaceDownDetectorTest {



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

    private FaceDownDetector detector(FakeClock clock) {
        return new FaceDownDetector(clock::getNow);
    }



    /**
     * Tests enter face down.
     *
     * @param clock monotonic clock
     * @param detector the detector
     */
    private void enterFaceDown(FakeClock clock, FaceDownDetector detector) {
        Transition transition = Transition.NONE;
        for (int i = 0; i <= 20; i++) {
            if (i > 0) {
                clock.advance(50);
            }
            transition = detector.onSample(0f, 0f, -9.81f);
        }
        assertEquals(Transition.ENTERED_FACE_DOWN, transition);
        assertTrue(detector.isFaceDown());
    }



    /**
     * Tests steady face down enters after one second.
     */
    @Test
    public void steadyFaceDownEntersAfterOneSecond() {
        FakeClock clock = new FakeClock();
        FaceDownDetector detector = detector(clock);

        for (int i = 0; i <= 19; i++) {
            if (i > 0) {
                clock.advance(50);
            }
            assertEquals(Transition.NONE, detector.onSample(0f, 0f, -9.81f));
        }
        clock.advance(50);
        assertEquals(Transition.ENTERED_FACE_DOWN, detector.onSample(0f, 0f, -9.81f));
        assertTrue(detector.isFaceDown());
    }



    /**
     * Tests table bump does not enter face down.
     */
    @Test
    public void tableBumpDoesNotEnterFaceDown() {
        FakeClock clock = new FakeClock();
        FaceDownDetector detector = detector(clock);

        boolean entered = false;
        for (int i = 0; i <= 60; i++) {
            if (i > 0) {
                clock.advance(50);
            }
            float z = (i == 10 || i == 11) ? 45f : 9.81f;
            float x = (i == 10) ? 30f : 0f;
            Transition transition = detector.onSample(x, 0f, z);
            if (transition == Transition.ENTERED_FACE_DOWN) {
                entered = true;
            }
        }

        assertFalse(entered);
        assertFalse(detector.isFaceDown());
    }



    /**
     * Tests lift after face down exits after three hundred millis.
     */
    @Test
    public void liftAfterFaceDownExitsAfterThreeHundredMillis() {
        FakeClock clock = new FakeClock();
        FaceDownDetector detector = detector(clock);
        enterFaceDown(clock, detector);

        clock.advance(50);
        assertEquals(Transition.NONE, detector.onSample(0f, 0f, 9.81f));

        clock.advance(250);
        assertEquals(Transition.NONE, detector.onSample(0f, 0f, 9.81f));

        clock.advance(50);
        assertEquals(Transition.EXITED_FACE_DOWN, detector.onSample(0f, 0f, 9.81f));
        assertFalse(detector.isFaceDown());
    }



    /**
     * Tests short lift does not exit.
     */
    @Test
    public void shortLiftDoesNotExit() {
        FakeClock clock = new FakeClock();
        FaceDownDetector detector = detector(clock);
        enterFaceDown(clock, detector);

        for (int i = 0; i < 2; i++) {
            clock.advance(50);
            assertEquals(Transition.NONE, detector.onSample(0f, 0f, 9.81f));
        }

        for (int i = 0; i < 20; i++) {
            clock.advance(50);
            assertEquals(Transition.NONE, detector.onSample(0f, 0f, -9.81f));
        }

        assertTrue(detector.isFaceDown());
    }



    /**
     * Tests jitter does not cause false transitions.
     */
    @Test
    public void jitterDoesNotCauseFalseTransitions() {
        FakeClock clock = new FakeClock();
        FaceDownDetector detector = detector(clock);

        Transition transition = Transition.NONE;
        for (int i = 0; i <= 20; i++) {
            if (i > 0) {
                clock.advance(50);
            }
            float z = -9.81f + (i % 2 == 0 ? 0.05f : -0.05f);
            float x = 0.4f * (i % 3 == 0 ? 1f : -1f);
            transition = detector.onSample(x, -0.2f, z);
        }
        assertEquals(Transition.ENTERED_FACE_DOWN, transition);

        for (int i = 0; i < 20; i++) {
            clock.advance(50);
            float z = -9.81f + (i % 2 == 0 ? 0.05f : -0.05f);
            assertEquals(Transition.NONE, detector.onSample(0.4f, -0.2f, z));
        }
        assertTrue(detector.isFaceDown());
    }



    /**
     * Tests proximity shortens required hold to six hundred millis.
     */
    @Test
    public void proximityShortensRequiredHoldToSixHundredMillis() {
        FakeClock clock = new FakeClock();
        FaceDownDetector detector = detector(clock);

        assertEquals(Transition.NONE, detector.onSample(0f, 0f, -9.81f, false));

        clock.advance(550);
        assertEquals(Transition.NONE, detector.onSample(0f, 0f, -9.81f, false));

        clock.advance(50);
        assertEquals(Transition.ENTERED_FACE_DOWN, detector.onSample(0f, 0f, -9.81f, true));
        assertTrue(detector.isFaceDown());
    }



    /**
     * Tests proximity from start needs only six hundred millis.
     */
    @Test
    public void proximityFromStartNeedsOnlySixHundredMillis() {
        FakeClock clock = new FakeClock();
        FaceDownDetector detector = detector(clock);

        assertEquals(Transition.NONE, detector.onSample(0f, 0f, -9.81f, true));
        clock.advance(599);
        assertEquals(Transition.NONE, detector.onSample(0f, 0f, -9.81f, true));
        clock.advance(1);
        assertEquals(Transition.ENTERED_FACE_DOWN, detector.onSample(0f, 0f, -9.81f, true));
    }



    /**
     * Tests condition break resets enter candidate.
     */
    @Test
    public void conditionBreakResetsEnterCandidate() {
        FakeClock clock = new FakeClock();
        FaceDownDetector detector = detector(clock);

        detector.onSample(0f, 0f, -9.81f);
        clock.advance(800);
        detector.onSample(0f, 0f, -9.81f);

        clock.advance(50);
        detector.onSample(0f, 0f, 9.81f);

        for (int i = 0; i < 5; i++) {
            clock.advance(50);
            detector.onSample(0f, 0f, -9.81f);
        }

        clock.advance(999);
        assertEquals(Transition.NONE, detector.onSample(0f, 0f, -9.81f));
        clock.advance(1);
        assertEquals(Transition.ENTERED_FACE_DOWN, detector.onSample(0f, 0f, -9.81f));
    }



    /**
     * Tests reset clears state.
     */
    @Test
    public void resetClearsState() {
        FakeClock clock = new FakeClock();
        FaceDownDetector detector = detector(clock);
        enterFaceDown(clock, detector);

        detector.reset();
        assertFalse(detector.isFaceDown());

        clock.advance(50);
        assertEquals(Transition.NONE, detector.onSample(0f, 0f, -9.81f));
        clock.advance(1000);
        assertEquals(Transition.ENTERED_FACE_DOWN, detector.onSample(0f, 0f, -9.81f));
    }
}
