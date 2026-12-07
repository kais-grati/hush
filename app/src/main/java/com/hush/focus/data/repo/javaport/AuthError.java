package com.hush.focus.data.repo.javaport;

/** Reasons a local register/login attempt can fail. */
public enum AuthError {
    EMPTY,
    SHORT_PASSWORD,
    NAME_TAKEN,
    WRONG_CREDENTIALS
}
