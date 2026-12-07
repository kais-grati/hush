package com.hush.focus.session.javaport;

import java.util.Objects;

import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.subjects.BehaviorSubject;

/**
 * Process-wide session state. Java port of the Kotlin object: a replay-one
 * observable (BehaviorSubject, the equivalent of StateFlow) plus a synchronous
 * active check used by services and screens.
 */
public final class SessionStore {

    private static final SessionStore INSTANCE = new SessionStore();

    private final BehaviorSubject<SessionState> state =
            BehaviorSubject.createDefault(new SessionState.Idle());

    private SessionStore() {
    }

    public static SessionStore get() {
        return INSTANCE;
    }

    /** Replays the current state to every new subscriber. */
    public Observable<SessionState> getState() {
        return state.hide();
    }

    public SessionState getStateValue() {
        return state.getValue();
    }

    public void set(SessionState value) {
        SessionState next = Objects.requireNonNull(value, "value");
        // StateFlow does not emit when the new value equals the current one.
        if (!next.equals(getStateValue())) {
            state.onNext(next);
        }
    }

    public boolean isActive() {
        return isSessionActive(getStateValue());
    }

    public static boolean isSessionActive(SessionState state) {
        return state != null
                && !(state instanceof SessionState.Idle
                || state instanceof SessionState.Completed
                || state instanceof SessionState.Aborted);
    }
}
