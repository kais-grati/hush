package com.hush.focus.session.javaport;

import androidx.annotation.Nullable;

/**
 * Observable state of the focus session. Java port of the Kotlin sealed
 * interface with one record per state so payloads and equality stay the same.
 */
public sealed interface SessionState
        permits SessionState.Idle,
        SessionState.Arming,
        SessionState.Running,
        SessionState.Grace,
        SessionState.WaitingFaceDown,
        SessionState.TokenPause,
        SessionState.Paused,
        SessionState.Completed,
        SessionState.Aborted {

    record Idle() implements SessionState {
    }

    record Arming(@Nullable Long soundId, int plannedSec) implements SessionState {
    }

    record Running(long remainingMs, int strikes, int penaltySec) implements SessionState {
    }

    record Grace(long graceRemainingMs, int strikes) implements SessionState {
    }

    record WaitingFaceDown(int strikes, int addedSec) implements SessionState {
    }

    record TokenPause(long remainingPauseMs) implements SessionState {
    }

    record Paused(long remainingMs, int strikes) implements SessionState {
    }

    record Completed(long sessionId) implements SessionState {
    }

    record Aborted(String reason) implements SessionState {
    }

    default boolean isActive() {
        return SessionStore.isSessionActive(this);
    }
}
