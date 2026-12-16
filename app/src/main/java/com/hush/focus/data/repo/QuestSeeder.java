package com.hush.focus.data.repo;

import com.hush.focus.data.local.Quest;
import com.hush.focus.data.local.QuestDao;
import com.hush.focus.domain.QuestBlueprint;
import com.hush.focus.domain.QuestGenerator;

import java.util.ArrayList;
import java.util.List;

/**
 * Inserts the generated daily quests once per date.
 */
public final class QuestSeeder {

    private QuestSeeder() {
    }



    /**
     * Ensures for date.
     *
     * @param dao the dao
     * @param dateKey date key
     */
    public static void ensureForDate(QuestDao dao, String dateKey) {
        if (!dao.forDate(dateKey).isEmpty()) {
            return;
        }
        List<Quest> quests = new ArrayList<>();
        for (QuestBlueprint blueprint : QuestGenerator.questsFor(dateKey)) {
            Quest quest = new Quest();
            quest.type = blueprint.getType();
            quest.target = blueprint.getTarget();
            quest.progress = 0;
            quest.dateKey = dateKey;
            quest.xpReward = blueprint.getXpReward();
            quest.claimed = false;
            quests.add(quest);
        }
        dao.insertAll(quests);
    }
}
