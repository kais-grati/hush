package com.hush.focus.data.repo;

import androidx.lifecycle.LiveData;

import com.hush.focus.data.local.Achievement;
import com.hush.focus.data.local.AchievementDao;
import com.hush.focus.data.local.HushDatabase;
import com.hush.focus.data.local.PlayerDao;
import com.hush.focus.data.local.PlayerState;
import com.hush.focus.data.local.Quest;
import com.hush.focus.data.local.QuestDao;
import com.hush.focus.data.local.SessionDao;
import com.hush.focus.domain.LevelCurve;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

/**
 * Repository that loads and stores player data.
 */
public final class PlayerRepository {

    private final HushDatabase db;
    private final PlayerDao playerDao;
    private final AchievementDao achievementDao;
    private final QuestDao questDao;
    private final SessionDao sessionDao;
    private final ExecutorService executor;

    private final LiveData<PlayerState> player;
    private final LiveData<List<Achievement>> achievements;



    /**
     * Creates a new PlayerRepository instance.
     *
     * @param db the db
     */
    public PlayerRepository(HushDatabase db) {
        this.db = db;
        this.playerDao = db.playerDao();
        this.achievementDao = db.achievementDao();
        this.questDao = db.questDao();
        this.sessionDao = db.sessionDao();
        this.executor = RepoExecutors.singleThread();
        this.player = playerDao.observe();
        this.achievements = achievementDao.observeAll();
    }

    public LiveData<PlayerState> getPlayer() {
        return player;
    }

    public LiveData<List<Achievement>> getAchievements() {
        return achievements;
    }

    public LiveData<List<Quest>> quests(String dateKey) {
        return questDao.observeForDate(dateKey);
    }



    /**
     * Creates default rows when they are missing.
     *
     * @return a future containing the result
     */
    public CompletableFuture<Void> ensureInitialized() {
        return CompletableFuture.runAsync(this::ensureInitializedBlocking, executor);
    }

    public CompletableFuture<Void> refreshDailyState() {
        return CompletableFuture.runAsync(this::ensureInitializedBlocking, executor);
    }



    /**
     * Ensures daily quests.
     *
     * @return a future containing the result
     */
    public CompletableFuture<Void> ensureDailyQuests() {
        return CompletableFuture.runAsync(
                () -> QuestSeeder.ensureForDate(questDao, LocalDate.now().toString()),
                executor
        );
    }



    /**
     * Claims quest.
     *
     * @param id record identifier
     * @return a future containing the result
     */
    public CompletableFuture<ClaimResult> claimQuest(long id) {
        return CompletableFuture.supplyAsync(() -> db.runInTransaction(() -> {
            Quest quest = questDao.get(id);
            if (quest == null || quest.claimed || quest.progress < quest.target) {
                return new ClaimResult(false);
            }
            PlayerState player = playerDao.get();
            if (player == null) {
                return new ClaimResult(false);
            }
            long newXp = player.xp + quest.xpReward;
            int oldLevel = Math.max(player.level, 1);
            int newLevel = LevelCurve.levelForXp(newXp);
            player.xp = newXp;
            player.level = newLevel;
            playerDao.upsert(player);
            quest.claimed = true;
            questDao.update(quest);

            List<String> unlocked = new ArrayList<>();
            long now = System.currentTimeMillis();
            if (newLevel >= 5 && achievementDao.unlock("level_5", now) > 0) {
                unlocked.add("level_5");
            }
            if (newLevel >= 10 && achievementDao.unlock("level_10", now) > 0) {
                unlocked.add("level_10");
            }
            return new ClaimResult(true, quest.xpReward, newLevel, newLevel > oldLevel, unlocked);
        }), executor);
    }



    /**
     * Consumes one emergency token immediately. The UI observes PlayerState, so the count in the
     * Grace state updates before the session ends. The daily refill is applied here as well, so a
     * token used just after midnight is still deducted from the fresh allowance.
     *
     * @return a future containing the result
     */
    public CompletableFuture<Boolean> consumeToken() {
        return CompletableFuture.supplyAsync(() -> db.runInTransaction(() -> {
            String todayKey = LocalDate.now().toString();
            PlayerState player = playerDao.get();
            if (player == null) {
                return false;
            }
            int available = todayKey.equals(player.tokensDate) ? player.tokens : 2;
            if (available <= 0) {
                return false;
            }
            player.tokens = available - 1;
            player.tokensDate = todayKey;
            playerDao.upsert(player);
            return true;
        }), executor);
    }

    public CompletableFuture<Integer> completedCount() {
        return CompletableFuture.supplyAsync(sessionDao::completedCount, executor);
    }

    public CompletableFuture<Integer> distinctSoundCount() {
        return CompletableFuture.supplyAsync(sessionDao::distinctSoundCount, executor);
    }

    public CompletableFuture<Integer> totalGraceReturns() {
        return CompletableFuture.supplyAsync(sessionDao::totalGraceReturns, executor);
    }

    public CompletableFuture<PlayerState> playerOnce() {
        return CompletableFuture.supplyAsync(playerDao::get, executor);
    }



    /**
     * Ensures initialized blocking.
     */
    private void ensureInitializedBlocking() {
        String todayKey = LocalDate.now().toString();
        PlayerState initial = new PlayerState();
        initial.tokensDate = todayKey;
        playerDao.insertIfAbsent(initial);

        PlayerState player = playerDao.get();
        if (player != null && !todayKey.equals(player.tokensDate)) {
            player.tokens = 2;
            player.tokensDate = todayKey;
            playerDao.upsert(player);
        }
        AchievementCatalog.seedIfNeeded(achievementDao);
        QuestSeeder.ensureForDate(questDao, todayKey);
    }
}
