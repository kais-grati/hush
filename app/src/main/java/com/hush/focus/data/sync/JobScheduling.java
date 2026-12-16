package com.hush.focus.data.sync;

import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;

import java.util.concurrent.TimeUnit;

/**
 * Schedules the sound sync and the daily quest-maintenance job.
 */
public final class JobScheduling {

    public static final int JOB_SYNC_PERIODIC = 1001;
    public static final int JOB_SYNC_NOW = 1002;
    public static final int JOB_DAILY = 1003;

    private JobScheduling() {
    }



    /**
     * Schedules periodic.
     *
     * @param context application context
     */
    public static void schedulePeriodic(Context context) {
        JobScheduler scheduler = context.getSystemService(JobScheduler.class);
        if (scheduler == null) {
            return;
        }
        JobInfo info = new JobInfo.Builder(
                JOB_SYNC_PERIODIC,
                new ComponentName(context, SyncJobService.class)
        )
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setRequiresBatteryNotLow(true)
                .setPersisted(true)
                .setPeriodic(TimeUnit.HOURS.toMillis(6))
                .build();
        scheduler.cancel(JOB_SYNC_PERIODIC);
        scheduler.schedule(info);
    }



    /**
     * Requests immediate sync.
     *
     * @param context application context
     */
    public static void requestImmediateSync(Context context) {
        JobScheduler scheduler = context.getSystemService(JobScheduler.class);
        if (scheduler == null) {
            return;
        }
        JobInfo info = new JobInfo.Builder(
                JOB_SYNC_NOW,
                new ComponentName(context, SyncJobService.class)
        )
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setOverrideDeadline(TimeUnit.SECONDS.toMillis(30))
                .build();
        scheduler.cancel(JOB_SYNC_NOW);
        scheduler.schedule(info);
    }



    /**
     * Schedules daily maintenance.
     *
     * @param context application context
     */
    public static void scheduleDailyMaintenance(Context context) {
        JobScheduler scheduler = context.getSystemService(JobScheduler.class);
        if (scheduler == null) {
            return;
        }
        JobInfo info = new JobInfo.Builder(
                JOB_DAILY,
                new ComponentName(context, DailyMaintenanceJobService.class)
        )
                .setPersisted(true)
                .setPeriodic(TimeUnit.HOURS.toMillis(3))
                .build();
        scheduler.cancel(JOB_DAILY);
        scheduler.schedule(info);
    }

    public static void scheduleAll(Context context) {
        schedulePeriodic(context);
        scheduleDailyMaintenance(context);
    }
}
