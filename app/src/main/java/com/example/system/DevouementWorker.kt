package com.example.system

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.DevouementDatabase
import com.example.data.model.DateTimeUtils
import com.example.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class DevouementWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return runCatching {
            val prefs = UserPreferencesRepository(applicationContext).preferencesFlow.first()
            val scheduler = AlarmScheduler(applicationContext)
            scheduler.rescheduleAllFromDatabase()

            if (prefs.notificationsEnabled) {
                val dao = DevouementDatabase.getInstance(applicationContext).dao()
                val today = DateTimeUtils.todayEpochDay()
                val activitiesToday = dao.getAllActivitiesOnce().count {
                    DateTimeUtils.matchesRecurrence(it, today) && !it.isCompleted
                }
                val openTasks = dao.getAllTasksOnce().count { !it.isCompleted }
                if (activitiesToday > 0 || openTasks > 0) {
                    NotificationHelper.showReminderNotification(
                        context = applicationContext,
                        notificationId = 9001,
                        title = "Devouement Daily Focus",
                        body = "$activitiesToday timeline blocks and $openTasks active tasks awaiting your focus.",
                        channelId = NotificationHelper.CHANNEL_DIGEST
                    )
                }
            }
            Result.success()
        }.getOrElse { Result.retry() }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "devouement_daily_sync_worker"

        fun schedulePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<DevouementWorker>(
                repeatInterval = 12,
                repeatIntervalTimeUnit = TimeUnit.HOURS
            ).build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
