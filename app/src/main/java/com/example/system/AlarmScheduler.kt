package com.example.system

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.MainActivity
import com.example.data.local.DevouementDatabase
import com.example.data.model.AlarmEntity
import com.example.data.model.DateTimeUtils
import com.example.data.model.HabitEntity
import com.example.data.model.TimelineActivityEntity
import java.util.Calendar

class AlarmScheduler(private val context: Context) {
    private val alarmManager: AlarmManager =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleAlarm(alarm: AlarmEntity) {
        if (!alarm.isEnabled) {
            cancelAlarm(alarm.id)
            return
        }
        val triggerAt = computeNextAlarmTriggerMillis(alarm) ?: return
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(NotificationHelper.EXTRA_TYPE, NotificationHelper.TYPE_ALARM)
            putExtra(NotificationHelper.EXTRA_ALARM_ID, alarm.id)
            putExtra(NotificationHelper.EXTRA_TITLE, alarm.label)
            putExtra(NotificationHelper.EXTRA_VIBRATE, alarm.vibrate)
            putExtra(NotificationHelper.EXTRA_SNOOZE_MINUTES, alarm.snoozeMinutes)
        }
        val requestCode = alarmRequestCode(alarm.id)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        scheduleExactOrFallback(triggerAt, pendingIntent, isAlarmClock = true)
    }

    fun scheduleSnooze(alarmId: Long, label: String, snoozeMinutes: Int, vibrate: Boolean) {
        val triggerAt = System.currentTimeMillis() + snoozeMinutes.coerceAtLeast(1) * 60_000L
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(NotificationHelper.EXTRA_TYPE, NotificationHelper.TYPE_ALARM)
            putExtra(NotificationHelper.EXTRA_ALARM_ID, alarmId)
            putExtra(NotificationHelper.EXTRA_TITLE, "$label (Snoozed)")
            putExtra(NotificationHelper.EXTRA_VIBRATE, vibrate)
            putExtra(NotificationHelper.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarmRequestCode(alarmId) + 500_000,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleExactOrFallback(triggerAt, pendingIntent, isAlarmClock = true)
    }

    fun cancelAlarm(alarmId: Long) {
        val intent = Intent(context, AlarmReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            alarmRequestCode(alarmId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    fun scheduleActivityReminder(activity: TimelineActivityEntity) {
        val before = activity.reminderMinutesBefore
        if (before == null || activity.isCompleted) {
            cancelActivityReminder(activity.id)
            return
        }
        val startMillis = DateTimeUtils.millisAt(activity.dateEpochDay, activity.startMinute)
        val triggerAt = startMillis - before * 60_000L
        if (triggerAt <= System.currentTimeMillis()) return

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(NotificationHelper.EXTRA_TYPE, NotificationHelper.TYPE_ACTIVITY)
            putExtra(NotificationHelper.EXTRA_ALARM_ID, activity.id)
            putExtra(NotificationHelper.EXTRA_TITLE, activity.title)
            putExtra(
                NotificationHelper.EXTRA_BODY,
                if (before == 0) "Starting now on your Timeline" else "Starting in ${before}m"
            )
        }
        val pi = PendingIntent.getBroadcast(
            context,
            activityRequestCode(activity.id),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleExactOrFallback(triggerAt, pi, isAlarmClock = false)
    }

    fun cancelActivityReminder(activityId: Long) {
        val intent = Intent(context, AlarmReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            activityRequestCode(activityId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    fun scheduleHabitReminder(habit: HabitEntity) {
        val h = habit.reminderHour
        val m = habit.reminderMinute
        if (h == null || m == null || habit.isArchived) {
            cancelHabitReminder(habit.id)
            return
        }
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, h)
            set(Calendar.MINUTE, m)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(NotificationHelper.EXTRA_TYPE, NotificationHelper.TYPE_HABIT)
            putExtra(NotificationHelper.EXTRA_ALARM_ID, habit.id)
            putExtra(NotificationHelper.EXTRA_TITLE, habit.title)
            putExtra(NotificationHelper.EXTRA_BODY, "Time to check in on your habit")
        }
        val pi = PendingIntent.getBroadcast(
            context,
            habitRequestCode(habit.id),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleExactOrFallback(cal.timeInMillis, pi, isAlarmClock = false)
    }

    fun cancelHabitReminder(habitId: Long) {
        val intent = Intent(context, AlarmReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            habitRequestCode(habitId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    private fun scheduleExactOrFallback(
        triggerAtMillis: Long,
        pendingIntent: PendingIntent,
        isAlarmClock: Boolean
    ) {
        runCatching {
            if (canScheduleExactAlarms()) {
                if (isAlarmClock) {
                    val showIntent = PendingIntent.getActivity(
                        context,
                        0,
                        Intent(context, MainActivity::class.java),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    alarmManager.setAlarmClock(
                        AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                        pendingIntent
                    )
                } else {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                }
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        }
    }

    fun computeNextAlarmTriggerMillis(alarm: AlarmEntity, nowMillis: Long = System.currentTimeMillis()): Long? {
        val base = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, alarm.hour.coerceIn(0, 23))
            set(Calendar.MINUTE, alarm.minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (alarm.repeatDaysMask == 0) {
            if (base.timeInMillis <= nowMillis) {
                base.add(Calendar.DAY_OF_YEAR, 1)
            }
            return base.timeInMillis
        }
        for (offset in 0..7) {
            val candidate = (base.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offset)
            }
            val dowBit = when (candidate.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                Calendar.SATURDAY -> 5
                Calendar.SUNDAY -> 6
                else -> 0
            }
            val matchesDay = (alarm.repeatDaysMask and (1 shl dowBit)) != 0
            if (matchesDay && candidate.timeInMillis > nowMillis) {
                return candidate.timeInMillis
            }
        }
        return null
    }

    suspend fun rescheduleAllFromDatabase() {
        val dao = DevouementDatabase.getInstance(context).dao()
        dao.getAllAlarmsOnce().filter { it.isEnabled }.forEach { scheduleAlarm(it) }
        val today = DateTimeUtils.todayEpochDay()
        dao.getAllActivitiesOnce()
            .filter { !it.isCompleted && it.reminderMinutesBefore != null && it.dateEpochDay >= today }
            .forEach { scheduleActivityReminder(it) }
        dao.getAllHabitsOnce()
            .filter { !it.isArchived && it.reminderHour != null && it.reminderMinute != null }
            .forEach { scheduleHabitReminder(it) }
    }

    private fun alarmRequestCode(id: Long): Int = (100_000 + (id % 90_000)).toInt()
    private fun activityRequestCode(id: Long): Int = (200_000 + (id % 90_000)).toInt()
    private fun habitRequestCode(id: Long): Int = (300_000 + (id % 90_000)).toInt()
}
