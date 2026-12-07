package com.hush.focus.data.repo.javaport;

import androidx.annotation.Nullable;

import com.hush.focus.data.local.javaport.User;

import java.util.Objects;

/** Java mirror of the Kotlin {@code AuthResult} data class. */
public final class AuthResult {

    @Nullable
    private final User user;
    @Nullable
    private final AuthError error;

    public AuthResult() {
        this(null, null);
    }

    public AuthResult(@Nullable User user, @Nullable AuthError error) {
        this.user = user;
        this.error = error;
    }

    @Nullable
    public User getUser() {
        return user;
    }

    @Nullable
    public AuthError getError() {
        return error;
    }

    public boolean isSuccess() {
        return user != null && error == null;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof AuthResult)) {
            return false;
        }
        AuthResult that = (AuthResult) other;
        return Objects.equals(user, that.user) && error == that.error;
    }

    @Override
    public int hashCode() {
        return Objects.hash(user, error);
    }

    @Override
    public String toString() {
        return "AuthResult(user=" + user + ", error=" + error + ")";
    }
}
