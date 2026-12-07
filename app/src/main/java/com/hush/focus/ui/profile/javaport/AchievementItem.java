package com.hush.focus.ui.profile.javaport;

import java.util.Objects;

/** Java mirror of the Kotlin {@code AchievementItem} data class. */
public final class AchievementItem {

    private final String id;
    private final boolean unlocked;

    public AchievementItem(String id, boolean unlocked) {
        this.id = id;
        this.unlocked = unlocked;
    }

    public String getId() {
        return id;
    }

    public boolean isUnlocked() {
        return unlocked;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof AchievementItem)) {
            return false;
        }
        AchievementItem that = (AchievementItem) other;
        return unlocked == that.unlocked && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, unlocked);
    }
}
