package com.hush.focus.ui.profile;

import com.hush.focus.data.repo.ClaimResult;

/**
 * Event emitted by the profile screen.
 */
public sealed interface ProfileEvent permits ProfileEvent.QuestClaimed, ProfileEvent.SignedOut {



    /**
     * Profile event for claiming a quest reward.
     */
    record QuestClaimed(ClaimResult result) implements ProfileEvent {
    }



    /**
     * Profile event for signing out.
     */
    record SignedOut() implements ProfileEvent {
    }
}
