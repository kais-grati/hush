package com.hush.focus.ui.profile;

import java.util.Objects;

/**
 * Data model that holds quest item values.
 */
public final class QuestItem {

    private final long id;
    private final String type;
    private final int target;
    private final int progress;
    private final int xpReward;
    private final boolean claimed;



    /**
     * Creates a new QuestItem instance.
     *
     * @param id record identifier
     * @param type the type
     * @param target the target
     * @param progress the progress
     * @param xpReward the xp reward
     * @param claimed the claimed
     */
    public QuestItem(long id, String type, int target, int progress, int xpReward, boolean claimed) {
        this.id = id;
        this.type = type;
        this.target = target;
        this.progress = progress;
        this.xpReward = xpReward;
        this.claimed = claimed;
    }

    public long getId() {
        return id;
    }

    public String getType() {
        return type;
    }

    public int getTarget() {
        return target;
    }

    public int getProgress() {
        return progress;
    }

    public int getXpReward() {
        return xpReward;
    }

    public boolean isClaimed() {
        return claimed;
    }

    public boolean isClaimable() {
        return !claimed && progress >= target;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof QuestItem)) {
            return false;
        }
        QuestItem that = (QuestItem) other;
        return id == that.id
                && target == that.target
                && progress == that.progress
                && xpReward == that.xpReward
                && claimed == that.claimed
                && Objects.equals(type, that.type);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, type, target, progress, xpReward, claimed);
    }
}
