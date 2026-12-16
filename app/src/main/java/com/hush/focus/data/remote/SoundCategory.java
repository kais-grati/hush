package com.hush.focus.data.remote;

import java.util.Objects;

/**
 * Search query plus the display and unlock metadata stored on the sound.
 */
public final class SoundCategory {

    private final String query;
    private final String category;
    private final String groupTag;
    private final int requiredLevel;



    /**
     * Creates a new SoundCategory instance.
     *
     * @param query the query
     * @param category the category
     * @param groupTag the group tag
     * @param requiredLevel the required level
     */
    public SoundCategory(String query, String category, String groupTag, int requiredLevel) {
        this.query = query;
        this.category = category;
        this.groupTag = groupTag;
        this.requiredLevel = requiredLevel;
    }

    public String getQuery() {
        return query;
    }

    public String getCategory() {
        return category;
    }

    public String getGroupTag() {
        return groupTag;
    }

    public int getRequiredLevel() {
        return requiredLevel;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof SoundCategory)) {
            return false;
        }
        SoundCategory that = (SoundCategory) other;
        return requiredLevel == that.requiredLevel
                && Objects.equals(query, that.query)
                && Objects.equals(category, that.category)
                && Objects.equals(groupTag, that.groupTag);
    }

    @Override
    public int hashCode() {
        return Objects.hash(query, category, groupTag, requiredLevel);
    }

    @Override
    public String toString() {
        return "SoundCategory(query=" + query
                + ", category=" + category
                + ", groupTag=" + groupTag
                + ", requiredLevel=" + requiredLevel
                + ")";
    }
}
