package com.hush.focus.data.sync.javaport;

import android.app.job.JobParameters;
import android.app.job.JobService;

import com.hush.focus.app.javaport.JavaAppContainer;
import com.hush.focus.data.local.javaport.AppSettings;
import com.hush.focus.data.local.javaport.Quest;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Ensures daily state and posts the evening quest reminder when needed. */
public final class DailyMaintenanceJobService extends JobService {

    private volatile ExecutorService executor;

    @Override
    public boolean onStartJob(JobParameters params) {
        JavaAppContainer container = JavaAppContainer.get(getApplicationContext());
        ExecutorService work = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "hush-daily-job");
            thread.setDaemon(true);
            return thread;
        });
        executor = work;
        work.execute(() -> {
            try {
                container.getPlayerRepository().ensureInitialized().get();
                String today = LocalDate.now().toString();
                List<Quest> quests = container.getDatabase().questDao().forDate(today);
                boolean incomplete = false;
                for (Quest quest : quests) {
                    if (!quest.claimed && quest.progress < quest.target) {
                        incomplete = true;
                        break;
                    }
                }
                AppSettings settings = container.getSettingsStore().current();
                boolean sessionActive = settings.getActiveSessionSnapshot() != null;
                boolean evening = LocalTime.now().getHour() >= 19;
                if (evening
                        && incomplete
                        && !sessionActive
                        && !today.equals(settings.getLastReminderDate())) {
                    SyncNotifications.postQuestReminder(this);
                    container.getSettingsStore().setLastReminderDate(today).blockingAwait();
                }
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
            } catch (ExecutionException ignored) {
                // The Kotlin coroutine logged and let the job finish as well.
            } finally {
                jobFinished(params, false);
            }
        });
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        cancelWork();
        return true;
    }

    @Override
    public void onDestroy() {
        cancelWork();
        super.onDestroy();
    }

    private void cancelWork() {
        ExecutorService work = executor;
        executor = null;
        if (work != null) {
            work.shutdownNow();
        }
    }
}
