package com.hush.focus.data.repo;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import com.hush.focus.data.local.Achievement;
import com.hush.focus.data.local.AchievementDao;
import com.hush.focus.data.local.HushDatabase;
import com.hush.focus.data.local.Pickup;
import com.hush.focus.data.local.PickupDao;
import com.hush.focus.data.local.PlayerDao;
import com.hush.focus.data.local.PlayerState;
import com.hush.focus.data.local.Quest;
import com.hush.focus.data.local.QuestDao;
import com.hush.focus.data.local.Session;
import com.hush.focus.data.local.SessionDao;
import com.hush.focus.domain.AchievementContext;
import com.hush.focus.domain.AchievementEvaluator;
import com.hush.focus.domain.LevelCurve;
import com.hush.focus.domain.ScoreCalculator;
import com.hush.focus.domain.StreakCalculator;
import com.hush.focus.domain.StreakResult;
import com.hush.focus.domain.XpCalculator;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

/**
 * Repository that loads and stores session data.
 */
public final class SessionRepository {

    private final HushDatabase db;
    private final SessionDao sessionDao;
    private final PickupDao pickupDao;
    private final PlayerDao playerDao;
    private final AchievementDao achievementDao;
    private final QuestDao questDao;
    private final ExecutorService executor;

    private final LiveData<List<Session>> sessions;
    private final LiveData<List<Session>> completedSessions;



    /**
     * Creates a new SessionRepository instance.
     *
     * @param db the db
     */
    public SessionRepository(HushDatabase db) {
        this.db = db;
        this.sessionDao = db.sessionDao();
        this.pickupDao = db.pickupDao();
        this.playerDao = db.playerDao();
        this.achievementDao = db.achievementDao();
        this.questDao = db.questDao();
        this.executor = RepoExecutors.singleThread();
        this.sessions = sessionDao.observeAll();
        this.completedSessions = sessionDao.observeCompleted();
    }

    public LiveData<List<Session>> getSessions() {
        return sessions;
    }

    public LiveData<List<Session>> getCompletedSessions() {
        return completedSessions;
    }

    public LiveData<Session> session(long id) {
        return sessionDao.observe(id);
    }

    public LiveData<List<Pickup>> pickups(long sessionId) {
        return pickupDao.observeForSession(sessionId);
    }

    public CompletableFuture<List<Session>> allSessionsOnce() {
        return CompletableFuture.supplyAsync(sessionDao::getAllOnce, executor);
    }

    public CompletableFuture<List<Pickup>> pickupsOnce() {
        return CompletableFuture.supplyAsync(pickupDao::getAllOnce, executor);
    }

    public CompletableFuture<Session> latestCompleted() {
        return CompletableFuture.supplyAsync(sessionDao::latestCompleted, executor);
    }

    public CompletableFuture<Void> updateNote(long sessionId, @Nullable String note) {
        return CompletableFuture.runAsync(() -> sessionDao.updateNote(sessionId, note), executor);
    }

    public CompletableFuture<Void> delete(long sessionId) {
        return CompletableFuture.runAsync(() -> sessionDao.deleteById(sessionId), executor);
    }



    /**
     * Finishes the session and records the result.
     *
     * @param draft session draft
     * @return a future containing the result
     */
    public CompletableFuture<FinishResult> finish(SessionDraft draft) {
        return CompletableFuture.supplyAsync(() -> db.runInTransaction(() -> {
            LocalDate today = LocalDate.now();
            String todayKey = today.toString();
            long now = System.currentTimeMillis();
            int score = ScoreCalculator.score(
                    draft.getFaceDownSec(),
                    draft.getAwaySec(),
                    draft.getStrikes()
            );
            PlayerState oldPlayer = playerDao.get();
            if (oldPlayer == null) {
                oldPlayer = defaultPlayer(todayKey);
            }
            int cleanAfter = draft.getStrikes() == 0
                    ? oldPlayer.consecutiveCleanSessions + 1
                    : 0;
            long xpEarned = XpCalculator.xpEarned(draft.getFaceDownSec(), cleanAfter);
            long newXp = oldPlayer.xp + xpEarned;
            int oldLevel = Math.max(oldPlayer.level, 1);
            int newLevel = LevelCurve.levelForXp(newXp);

            Session previous = sessionDao.latestCompletedBefore(draft.getStartedAt());
            Long daysSince = null;
            if (previous != null) {
                LocalDate previousDate = Instant.ofEpochMilli(previous.endedAt)
                        .atZone(ZoneId.systemDefault())
                        .toLocalDate();
                daysSince = Math.max(ChronoUnit.DAYS.between(previousDate, today), 0L);
            }

            Session session = new Session();
            session.soundId = draft.getSoundId();
            session.startedAt = draft.getStartedAt();
            session.endedAt = draft.getEndedAt();
            session.plannedSec = draft.getPlannedSec();
            session.faceDownSec = draft.getFaceDownSec();
            session.awaySec = draft.getAwaySec();
            session.strikes = draft.getStrikes();
            session.graceReturns = draft.getGraceReturns();
            session.tokensUsed = draft.getTokensUsed();
            session.penaltySec = draft.getPenaltySec();
            session.score = score;
            session.xpEarned = xpEarned;
            session.strict = draft.isStrict();
            session.completed = true;
            session.note = null;
            long sessionId = sessionDao.insert(session);
            insertPickups(draft.getPickups(), sessionId);

            boolean qualified = score >= 50;
            StreakResult streakResult = qualified
                    ? StreakCalculator.applyQualifiedDay(
                            oldPlayer.streak,
                            oldPlayer.bestStreak,
                            oldPlayer.freezes,
                            oldPlayer.lastStreakDate,
                            today)
                    : null;

            int tokensLeft = todayKey.equals(oldPlayer.tokensDate) ? oldPlayer.tokens : 2;
            if (streakResult != null) {
                oldPlayer.streak = streakResult.getStreak();
                oldPlayer.bestStreak = streakResult.getBestStreak();
                oldPlayer.lastStreakDate = streakResult.getLastStreakDate();
                oldPlayer.freezes = streakResult.getFreezes();
            }
            oldPlayer.xp = newXp;
            oldPlayer.level = newLevel;
            oldPlayer.tokens = tokensLeft;
            oldPlayer.tokensDate = todayKey;
            oldPlayer.consecutiveCleanSessions = cleanAfter;
            playerDao.upsert(oldPlayer);

            updateQuests(todayKey, draft, score);

            Set<String> previouslyUnlocked = new HashSet<>();
            for (Achievement achievement : achievementDao.getAllOnce()) {
                if (achievement.unlockedAt != null) {
                    previouslyUnlocked.add(achievement.id);
                }
            }
            int totalGrace = sessionDao.totalGraceReturns();
            List<String> newlyUnlockedIds = AchievementEvaluator.evaluate(
                    new AchievementContext(
                            draft.getPlannedSec(),
                            draft.getStrikes(),
                            draft.getStartedAt(),
                            draft.getGraceReturns(),
                            totalGrace,
                            cleanAfter,
                            newLevel,
                            daysSince,
                            previouslyUnlocked
                    )
            );
            List<String> unlocked = new ArrayList<>();
            for (String id : newlyUnlockedIds) {
                if (achievementDao.unlock(id, now) > 0) {
                    unlocked.add(id);
                }
            }

            return new FinishResult(
                    sessionId,
                    score,
                    xpEarned,
                    oldLevel,
                    newLevel,
                    oldPlayer.streak,
                    unlocked
            );
        }), executor);
    }



    /**
     * Aborts the current session and persists the draft.
     *
     * @param draft session draft
     * @return a future containing the result
     */
    public CompletableFuture<Long> abort(SessionDraft draft) {
        return CompletableFuture.supplyAsync(() -> db.runInTransaction(() -> {
            Session session = new Session();
            session.soundId = draft.getSoundId();
            session.startedAt = draft.getStartedAt();
            session.endedAt = draft.getEndedAt();
            session.plannedSec = draft.getPlannedSec();
            session.faceDownSec = draft.getFaceDownSec();
            session.awaySec = draft.getAwaySec();
            session.strikes = draft.getStrikes();
            session.graceReturns = draft.getGraceReturns();
            session.tokensUsed = draft.getTokensUsed();
            session.penaltySec = draft.getPenaltySec();
            session.score = 0;
            session.xpEarned = 0;
            session.strict = draft.isStrict();
            session.completed = false;
            session.note = null;
            long sessionId = sessionDao.insert(session);
            insertPickups(draft.getPickups(), sessionId);

            return sessionId;
        }), executor);
    }



    /**
     * Insert pickups.
     *
     * @param drafts the drafts collection
     * @param sessionId the session id
     */
    private void insertPickups(List<PickupDraft> drafts, long sessionId) {
        if (drafts.isEmpty()) {
            return;
        }
        List<Pickup> pickups = new ArrayList<>(drafts.size());
        for (PickupDraft draft : drafts) {
            Pickup pickup = new Pickup();
            pickup.sessionId = sessionId;
            pickup.timestamp = draft.getTimestamp();
            pickup.durationMs = draft.getDurationMs();
            pickup.wasStrike = draft.isWasStrike();
            pickup.penaltySec = draft.getPenaltySec();
            pickups.add(pickup);
        }
        pickupDao.insertAll(pickups);
    }



    /**
     * Updates quests.
     *
     * @param dateKey date key
     * @param draft session draft
     * @param score session score
     */
    private void updateQuests(String dateKey, SessionDraft draft, int score) {
        QuestSeeder.ensureForDate(questDao, dateKey);
        List<Quest> quests = questDao.forDate(dateKey);
        for (Quest quest : quests) {
            int progress = -1;
            if ("complete_sessions".equals(quest.type)) {
                progress = Math.min(quest.progress + 1, quest.target);
            } else if ("try_new_sound".equals(quest.type)) {
                Long soundId = draft.getSoundId();
                if (soundId != null && sessionDao.completedCountForSound(soundId) == 1) {
                    progress = quest.target;
                }
            } else if ("low_strikes".equals(quest.type)) {
                if (draft.getStrikes() <= 1 && score >= 50) {
                    progress = quest.target;
                }
            }

            if (progress >= 0 && progress != quest.progress) {
                quest.progress = progress;
                questDao.update(quest);
            }
        }
    }



    /**
     * Default player.
     *
     * @param todayKey the today key
     * @return the resulting value
     */
    private static PlayerState defaultPlayer(String todayKey) {
        PlayerState player = new PlayerState();
        player.xp = 0;
        player.level = 1;
        player.streak = 0;
        player.bestStreak = 0;
        player.lastStreakDate = null;
        player.freezes = 0;
        player.tokens = 2;
        player.tokensDate = todayKey;
        player.consecutiveCleanSessions = 0;
        return player;
    }
}
