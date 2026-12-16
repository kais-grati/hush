package com.hush.focus.domain;

/**
 * Data model that holds quest blueprint values.
 */
public final class QuestBlueprint {
    private final String type;
    private final int target;
    private final int xpReward;

    public QuestBlueprint(String type, int target, int xpReward) {
        this.type = type;
        this.target = target;
        this.xpReward = xpReward;
    }

    public String getType() {
        return type;
    }

    public int getTarget() {
        return target;
    }

    public int getXpReward() {
        return xpReward;
    }



    /**
     * Returns a copy of this value.
     *
     * @param type the type
     * @param target the target
     * @param xpReward the xp reward
     * @return the resulting value
     */
    public QuestBlueprint copy(String type, int target, int xpReward) {
        return new QuestBlueprint(type, target, xpReward);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof QuestBlueprint)) {
            return false;
        }
        QuestBlueprint that = (QuestBlueprint) other;
        return target == that.target
                && xpReward == that.xpReward
                && (type == null ? that.type == null : type.equals(that.type));
    }

    @Override
    public int hashCode() {
        int result = type == null ? 0 : type.hashCode();
        result = 31 * result + Integer.hashCode(target);
        result = 31 * result + Integer.hashCode(xpReward);
        return result;
    }

    @Override
    public String toString() {
        return "QuestBlueprint("
                + "type=" + type
                + ", target=" + target
                + ", xpReward=" + xpReward
                + ")";
    }
}
