package com.hush.focus.session;

import androidx.annotation.Nullable;

/**
 * Data model that holds session state values.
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



    /**
     * Sync status variant for an idle state.
     */
    record Idle() implements SessionState {
    }



    /**
     * Session state while waiting for the phone to be placed face-down.
     */
    record Arming(@Nullable Long soundId, int plannedSec) implements SessionState {
    }



    /**
     * Session state while the focus timer is running.
     */
    record Running(long remainingMs, int strikes, int penaltySec) implements SessionState {
    }



    /**
     * Session state during the grace period after a pickup.
     */
    record Grace(long graceRemainingMs, int strikes) implements SessionState {
    }



    /**
     * Session state while waiting for the phone to be put back down.
     */
    record WaitingFaceDown(int strikes, int addedSec) implements SessionState {
    }



    /**
     * Session state during a token-funded pause.
     */
    record TokenPause(long remainingPauseMs) implements SessionState {
    }



    /**
     * Session state while manually paused.
     */
    record Paused(long remainingMs, int strikes) implements SessionState {
    }



    /**
     * Session state after the session finishes.
     */
    record Completed(long sessionId) implements SessionState {
    }



    /**
     * Session state after the session is aborted.
     */
    record Aborted(String reason) implements SessionState {
    }

    default boolean isActive() {
        return SessionStore.isSessionActive(this);
    }
}
