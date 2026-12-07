package com.hush.focus.data.sync

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import androidx.core.content.getSystemService
import java.util.concurrent.TimeUnit

object JobScheduling {
    const val JOB_SYNC_PERIODIC = 1001
    const val JOB_SYNC_NOW = 1002
    const val JOB_DAILY = 1003

    fun schedulePeriodic(context: Context) {
        val scheduler = context.getSystemService<JobScheduler>() ?: return
        val info = JobInfo.Builder(
            JOB_SYNC_PERIODIC,
            ComponentName(context, SyncJobService::class.java)
        )
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setRequiresBatteryNotLow(true)
            .setPersisted(true)
            .setPeriodic(TimeUnit.HOURS.toMillis(6))
            .build()
        scheduler.cancel(JOB_SYNC_PERIODIC)
        scheduler.schedule(info)
    }

    fun requestImmediateSync(context: Context) {
        val scheduler = context.getSystemService<JobScheduler>() ?: return
        val info = JobInfo.Builder(
            JOB_SYNC_NOW,
            ComponentName(context, SyncJobService::class.java)
        )
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setOverrideDeadline(TimeUnit.SECONDS.toMillis(30))
            .build()
        scheduler.cancel(JOB_SYNC_NOW)
        scheduler.schedule(info)
    }

    fun scheduleDailyMaintenance(context: Context) {
        val scheduler = context.getSystemService<JobScheduler>() ?: return
        val info = JobInfo.Builder(
            JOB_DAILY,
            ComponentName(context, DailyMaintenanceJobService::class.java)
        )
            .setPersisted(true)
            .setPeriodic(TimeUnit.HOURS.toMillis(3))
            .build()
        scheduler.cancel(JOB_DAILY)
        scheduler.schedule(info)
    }

    fun scheduleAll(context: Context) {
        schedulePeriodic(context)
        scheduleDailyMaintenance(context)
    }
}
