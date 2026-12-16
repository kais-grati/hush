package com.hush.focus.session;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

import io.reactivex.rxjava3.observers.TestObserver;

/**
 * Tests for session store behavior.
 */
public class SessionStoreTest {

    @Before
    public void reset() {
        SessionStore.get().set(new SessionState.Idle());
    }



    /**
     * Tests active states are only the running ones.
     */
    @Test
    public void activeStatesAreOnlyTheRunningOnes() {
        assertFalse(SessionStore.get().isActive());

        SessionStore.get().set(new SessionState.Arming(null, 1500));
        assertTrue(SessionStore.get().isActive());

        SessionStore.get().set(new SessionState.Running(1000L, 0, 0));
        assertTrue(SessionStore.get().isActive());

        SessionStore.get().set(new SessionState.Grace(5000L, 1));
        assertTrue(SessionStore.get().isActive());

        SessionStore.get().set(new SessionState.WaitingFaceDown(1, 30));
        assertTrue(SessionStore.get().isActive());

        SessionStore.get().set(new SessionState.TokenPause(300_000L));
        assertTrue(SessionStore.get().isActive());

        SessionStore.get().set(new SessionState.Paused(5000L, 2));
        assertTrue(SessionStore.get().isActive());

        SessionStore.get().set(new SessionState.Completed(4L));
        assertFalse(SessionStore.get().isActive());

        SessionStore.get().set(new SessionState.Aborted("ended"));
        assertFalse(SessionStore.get().isActive());
    }



    /**
     * Tests state replays to new subscribers.
     */
    @Test
    public void stateReplaysToNewSubscribers() {
        SessionStore.get().set(new SessionState.Paused(5000L, 2));
        TestObserver<SessionState> observer = SessionStore.get().getState().test();
        observer.assertValueCount(1);
        assertTrue(observer.values().get(0) instanceof SessionState.Paused);
        observer.dispose();
    }
}
