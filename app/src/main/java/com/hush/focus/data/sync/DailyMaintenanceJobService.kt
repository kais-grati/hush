package com.hush.focus.data.sync

import android.app.job.JobParameters
import android.app.job.JobService
import com.hush.focus.HushApplication
import com.hush.focus.session.HushNotifications
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

class DailyMaintenanceJobService : JobService() {

    private var scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartJob(params: JobParameters?): Boolean {
        val container = (application as HushApplication).container
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch {
            try {
                container.playerRepository.ensureInitialized()
                val today = LocalDate.now().toString()
                val quests = container.database.questDao().forDate(today)
                val incomplete = quests.any { !it.claimed && it.progress < it.target }
                val settings = container.settingsStore.current()
                val sessionActive = settings.activeSessionSnapshot != null
                val evening = LocalTime.now().hour >= 19
                if (evening && incomplete && !sessionActive && settings.lastReminderDate != today) {
                    HushNotifications.postQuestReminder(this@DailyMaintenanceJobService)
                    container.settingsStore.setLastReminderDate(today)
                }
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        scope.cancel()
        return true
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
