package com.example.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.DevouementDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val type = intent.getStringExtra(NotificationHelper.EXTRA_TYPE) ?: NotificationHelper.TYPE_ALARM
        val id = intent.getLongExtra(NotificationHelper.EXTRA_ALARM_ID, 0L)
        val title = intent.getStringExtra(NotificationHelper.EXTRA_TITLE) ?: "Devouement"
        val body = intent.getStringExtra(NotificationHelper.EXTRA_BODY) ?: "Scheduled reminder"
        val vibrate = intent.getBooleanExtra(NotificationHelper.EXTRA_VIBRATE, true)
        val snoozeMinutes = intent.getIntExtra(NotificationHelper.EXTRA_SNOOZE_MINUTES, 9)

        when (type) {
            NotificationHelper.TYPE_ALARM -> {
                NotificationHelper.showAlarmNotification(
                    context = context,
                    alarmId = id,
                    label = title,
                    snoozeMinutes = snoozeMinutes,
                    vibrate = vibrate
                )
                // If repeating alarm, schedule next occurrence; if one-shot, disable in Room
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val dao = DevouementDatabase.getInstance(context).dao()
                        val alarm = dao.getAlarmById(id)
                        if (alarm != null) {
                            if (alarm.repeatDaysMask != 0 && alarm.isEnabled) {
                                AlarmScheduler(context).scheduleAlarm(alarm)
                            } else if (alarm.repeatDaysMask == 0 && !title.contains("(Snoozed)")) {
                                dao.upsertAlarm(alarm.copy(isEnabled = false))
                            }
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
            NotificationHelper.TYPE_HABIT -> {
                NotificationHelper.showReminderNotification(
                    context = context,
                    notificationId = (30_000 + (id % 50_000)).toInt(),
                    title = title,
                    body = body
                )
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val dao = DevouementDatabase.getInstance(context).dao()
                        val habit = dao.getAllHabitsOnce().firstOrNull { it.id == id }
                        if (habit != null) {
                            AlarmScheduler(context).scheduleHabitReminder(habit)
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
            else -> {
                NotificationHelper.showReminderNotification(
                    context = context,
                    notificationId = (20_000 + (id % 50_000)).toInt(),
                    title = title,
                    body = body
                )
            }
        }
    }
}

class AlarmActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val notifId = intent.getIntExtra(NotificationHelper.EXTRA_NOTIFICATION_ID, -1)
        if (notifId != -1) {
            NotificationHelper.cancelNotification(context, notifId)
        }
        when (intent.action) {
            NotificationHelper.ACTION_SNOOZE -> {
                val alarmId = intent.getLongExtra(NotificationHelper.EXTRA_ALARM_ID, 0L)
                val label = intent.getStringExtra(NotificationHelper.EXTRA_TITLE) ?: "Alarm"
                val snoozeMinutes = intent.getIntExtra(NotificationHelper.EXTRA_SNOOZE_MINUTES, 9)
                val vibrate = intent.getBooleanExtra(NotificationHelper.EXTRA_VIBRATE, true)
                AlarmScheduler(context).scheduleSnooze(alarmId, label, snoozeMinutes, vibrate)
            }
            NotificationHelper.ACTION_DISMISS -> {
                // Notification cancelled above
            }
        }
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    AlarmScheduler(context).rescheduleAllFromDatabase()
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
