package com.hush.focus.ui.profile.javaport;

import com.hush.focus.data.repo.javaport.ClaimResult;

/** Java equivalent of the Kotlin {@code ProfileEvent} sealed interface. */
public sealed interface ProfileEvent permits ProfileEvent.QuestClaimed, ProfileEvent.SignedOut {

    record QuestClaimed(ClaimResult result) implements ProfileEvent {
    }

    record SignedOut() implements ProfileEvent {
    }
}
