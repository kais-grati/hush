package com.hush.focus.data.repo;

import com.hush.focus.R;
import com.hush.focus.data.local.Achievement;
import com.hush.focus.data.local.AchievementDao;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Seeds the fixed achievement rows and maps ids to their notification names. Screens keep their
 * own presentation.
 */
public final class AchievementCatalog {

    private static final String[] IDS = {
            "first_flip",
            "monk_mode",
            "night_owl",
            "early_bird",
            "iron_phone",
            "phoenix",
            "comeback",
            "level_5",
            "level_10"
    };

    private AchievementCatalog() {
    }

    public static String[] allIds() {
        return IDS.clone();
    }



    /**
     * Description resource for a catalog id, or 0 when the id is unknown.
     *
     * @param id record identifier
     * @return the numeric result
     */
    public static int descriptionRes(String id) {
        switch (id) {
            case "first_flip":
                return R.string.achievement_first_flip_desc;
            case "monk_mode":
                return R.string.achievement_monk_mode_desc;
            case "night_owl":
                return R.string.achievement_night_owl_desc;
            case "early_bird":
                return R.string.achievement_early_bird_desc;
            case "iron_phone":
                return R.string.achievement_iron_phone_desc;
            case "phoenix":
                return R.string.achievement_phoenix_desc;
            case "comeback":
                return R.string.achievement_comeback_desc;
            case "level_5":
                return R.string.achievement_level_5_desc;
            case "level_10":
                return R.string.achievement_level_10_desc;
            default:
                return 0;
        }
    }



    /**
     * Display-name resource for a catalog id, or 0 when the id is unknown. Needed by
     * notifications; the screens keep their own presentation.
     *
     * @param id record identifier
     * @return the numeric result
     */
    public static int nameRes(String id) {
        switch (id) {
            case "first_flip":
                return R.string.achievement_first_flip;
            case "monk_mode":
                return R.string.achievement_monk_mode;
            case "night_owl":
                return R.string.achievement_night_owl;
            case "early_bird":
                return R.string.achievement_early_bird;
            case "iron_phone":
                return R.string.achievement_iron_phone;
            case "phoenix":
                return R.string.achievement_phoenix;
            case "comeback":
                return R.string.achievement_comeback;
            case "level_5":
                return R.string.achievement_level_5;
            case "level_10":
                return R.string.achievement_level_10;
            default:
                return 0;
        }
    }



    /**
     * Seed if needed.
     *
     * @param dao the dao
     */
    public static void seedIfNeeded(AchievementDao dao) {
        Set<String> existing = new HashSet<>();
        for (Achievement achievement : dao.getAllOnce()) {
            existing.add(achievement.id);
        }
        List<Achievement> missing = new ArrayList<>();
        for (String id : IDS) {
            if (!existing.contains(id)) {
                Achievement achievement = new Achievement();
                achievement.id = id;
                missing.add(achievement);
            }
        }
        if (!missing.isEmpty()) {
            dao.insertAll(missing);
        }
    }
}
