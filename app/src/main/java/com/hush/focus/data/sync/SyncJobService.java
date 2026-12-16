package com.hush.focus.data.sync;

import android.app.job.JobParameters;
import android.app.job.JobService;

import com.hush.focus.app.AppContainer;
import com.hush.focus.data.repo.SyncResult;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Runs a sound sync in a background job.
 */
public final class SyncJobService extends JobService {

    private volatile ExecutorService executor;



    /**
     * Handles start job.
     *
     * @param params the params
     * @return true when the condition holds
     */
    @Override
    public boolean onStartJob(JobParameters params) {
        AppContainer container = AppContainer.get(getApplicationContext());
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

            } finally {
                jobFinished(params, false);
            }
        });
        return true;
    }



    /**
     * Handles stop job.
     *
     * @param params the params
     * @return true when the condition holds
     */
    @Override
    public boolean onStopJob(JobParameters params) {
        cancelWork();
        return true;
    }



    /**
     * Releases resources when the component is destroyed.
     */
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
