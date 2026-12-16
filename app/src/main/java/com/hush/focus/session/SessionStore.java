package com.hush.focus.session;

import java.util.Objects;

import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.subjects.BehaviorSubject;

/**
 * Persistent store for session preferences.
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



    /**
     * Replays the current state to every new subscriber.
     *
     * @return the resulting value
     */
    public Observable<SessionState> getState() {
        return state.hide();
    }

    public SessionState getStateValue() {
        return state.getValue();
    }



    /**
     * Publishes a new session state to observers.
     *
     * @param value value to apply
     */
    public void set(SessionState value) {
        SessionState next = Objects.requireNonNull(value, "value");

        if (!next.equals(getStateValue())) {
            state.onNext(next);
        }
    }

    public boolean isActive() {
        return isSessionActive(getStateValue());
    }



    /**
     * Returns whether session active.
     *
     * @param state state to render
     * @return true when the condition holds
     */
    public static boolean isSessionActive(SessionState state) {
        return state != null
                && !(state instanceof SessionState.Idle
                || state instanceof SessionState.Completed
                || state instanceof SessionState.Aborted);
    }
}
