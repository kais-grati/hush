package com.hush.focus.data.sync.javaport;

import android.app.job.JobParameters;
import android.app.job.JobService;

import com.hush.focus.app.javaport.JavaAppContainer;
import com.hush.focus.data.repo.javaport.SyncResult;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Runs a sound sync in a background job. */
public final class SyncJobService extends JobService {

    private volatile ExecutorService executor;

    @Override
    public boolean onStartJob(JobParameters params) {
        JavaAppContainer container = JavaAppContainer.get(getApplicationContext());
        ExecutorService work = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "hush-sync-job");
            thread.setDaemon(true);
            return thread;
        });
        executor = work;
        work.execute(() -> {
            try {
                SyncResult ignored = container.getSoundRepository().sync().get();
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
            } catch (ExecutionException ignored) {
                // sync() reports failures as SyncResult instead of throwing.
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
