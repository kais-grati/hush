package com.hush.focus.domain.javaport;

/**
 * Session state machine states.
 *
 * <p>Kotlin models these as a sealed interface of data objects. Every state is a
 * singleton with no payload, so an enum preserves the same identity semantics,
 * names and {@code toString()} with less code.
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
