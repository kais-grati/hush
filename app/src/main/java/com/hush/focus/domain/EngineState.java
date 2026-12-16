package com.hush.focus.domain;

/**
 * Session state machine states. singleton with no payload, so an enum preserves the same identity
 * semantics, names and toString() with less code.
 */
public enum EngineState {
    Arm,
    Run,
    GraceState,
    WaitDown,
    Token,
    Pause,
    Done,
    Stop
}
