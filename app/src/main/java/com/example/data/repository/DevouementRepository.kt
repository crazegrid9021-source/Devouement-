package com.example.data.repository

import com.example.data.local.DevouementDao
import com.example.data.model.AlarmEntity
import com.example.data.model.CountdownEntity
import com.example.data.model.DateTimeUtils
import com.example.data.model.GoalEntity
import com.example.data.model.HabitEntity
import com.example.data.model.HabitLogEntity
import com.example.data.model.JournalEntryEntity
import com.example.data.model.MilestoneEntity
import com.example.data.model.RecurrenceRule
import com.example.data.model.RoutineEntity
import com.example.data.model.RoutineStepEntity
import com.example.data.model.TaskEntity
import com.example.data.model.TimelineActivityEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ActivityCategory
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

class DevouementRepository(
    private val dao: DevouementDao,
    private val preferencesRepository: UserPreferencesRepository
) {
    val allActivities: Flow<List<TimelineActivityEntity>> = dao.observeAllActivities()
    val allAlarms: Flow<List<AlarmEntity>> = dao.observeAllAlarms()
    val activeHabits: Flow<List<HabitEntity>> = dao.observeActiveHabits()
    val allHabitLogs: Flow<List<HabitLogEntity>> = dao.observeAllHabitLogs()
    val allTasks: Flow<List<TaskEntity>> = dao.observeAllTasks()
    val allGoals: Flow<List<GoalEntity>> = dao.observeAllGoals()
    val allMilestones: Flow<List<MilestoneEntity>> = dao.observeAllMilestones()
    val allRoutines: Flow<List<RoutineEntity>> = dao.observeAllRoutines()
    val allRoutineSteps: Flow<List<RoutineStepEntity>> = dao.observeAllRoutineSteps()
    val allCountdowns: Flow<List<CountdownEntity>> = dao.observeAllCountdowns()
    val allJournalEntries: Flow<List<JournalEntryEntity>> = dao.observeAllJournalEntries()

    // --- Timeline Activities ---
    suspend fun upsertActivity(activity: TimelineActivityEntity): Long = dao.upsertActivity(activity)
    suspend fun deleteActivity(id: Long) = dao.deleteActivityById(id)

    /**
     * Toggles completion on a timeline block and propagates completion seamlessly
     * to any linked Task or linked Habit so modules stay synchronized.
     */
    suspend fun toggleActivityCompletion(activity: TimelineActivityEntity, activeDateEpochDay: Long) {
        val nextCompleted = !activity.isCompleted
        val updated = activity.copy(
            isCompleted = nextCompleted,
            actualMinutes = if (nextCompleted) (activity.actualMinutes ?: activity.durationMinutes) else null
        )
        dao.upsertActivity(updated)

        activity.linkedTaskId?.let { taskId ->
            dao.getTaskById(taskId)?.let { task ->
                dao.upsertTask(
                    task.copy(
                        isCompleted = nextCompleted,
                        completedAt = if (nextCompleted) System.currentTimeMillis() else null
                    )
                )
            }
        }

        activity.linkedHabitId?.let { habitId ->
            val existing = dao.getHabitLog(habitId, activeDateEpochDay)
            if (nextCompleted && existing == null) {
                dao.upsertHabitLog(HabitLogEntity(habitId = habitId, dateEpochDay = activeDateEpochDay))
            } else if (!nextCompleted && existing != null) {
                dao.deleteHabitLog(existing)
            }
        }
    }

    // --- Alarms ---
    suspend fun upsertAlarm(alarm: AlarmEntity): Long = dao.upsertAlarm(alarm)
    suspend fun deleteAlarm(id: Long) = dao.deleteAlarmById(id)
    suspend fun getAllAlarmsOnce(): List<AlarmEntity> = dao.getAllAlarmsOnce()
    suspend fun getAllActivitiesOnce(): List<TimelineActivityEntity> = dao.getAllActivitiesOnce()

    // --- Habits ---
    suspend fun upsertHabit(habit: HabitEntity): Long = dao.upsertHabit(habit)
    suspend fun deleteHabit(id: Long) {
        dao.deleteLogsForHabit(id)
        dao.deleteHabitById(id)
    }

    suspend fun toggleHabitCompletion(habitId: Long, dateEpochDay: Long) {
        val existing = dao.getHabitLog(habitId, dateEpochDay)
        if (existing != null) {
            dao.deleteHabitLog(existing)
        } else {
            dao.upsertHabitLog(HabitLogEntity(habitId = habitId, dateEpochDay = dateEpochDay))
        }
    }

    suspend fun scheduleHabitOnTimeline(habit: HabitEntity, dateEpochDay: Long, startMinute: Int): Long {
        val activity = TimelineActivityEntity(
            title = habit.title,
            description = habit.description,
            dateEpochDay = dateEpochDay,
            startMinute = startMinute.coerceIn(0, 1440 - habit.durationMinutes.coerceAtLeast(15)),
            durationMinutes = habit.durationMinutes.coerceAtLeast(15),
            category = habit.category,
            colorHex = habit.colorHex,
            recurrenceRule = if (habit.targetDaysPerWeek >= 7) RecurrenceRule.DAILY else RecurrenceRule.NONE,
            reminderMinutesBefore = 10,
            linkedHabitId = habit.id,
            linkedGoalId = habit.linkedGoalId
        )
        return dao.upsertActivity(activity)
    }

    // --- Tasks ---
    suspend fun upsertTask(task: TaskEntity): Long = dao.upsertTask(task)
    suspend fun deleteTask(id: Long) = dao.deleteTaskById(id)

    suspend fun toggleTaskCompletion(task: TaskEntity) {
        val next = !task.isCompleted
        dao.upsertTask(
            task.copy(
                isCompleted = next,
                completedAt = if (next) System.currentTimeMillis() else null
            )
        )
        // Sync linked timeline blocks if present
        val linkedActivities = dao.getAllActivitiesOnce().filter { it.linkedTaskId == task.id }
        linkedActivities.forEach { act ->
            dao.upsertActivity(
                act.copy(
                    isCompleted = next,
                    actualMinutes = if (next) act.durationMinutes else null
                )
            )
        }
    }

    suspend fun scheduleTaskOnTimeline(task: TaskEntity, dateEpochDay: Long, startMinute: Int): Long {
        val category = ActivityCategory.fromName(task.category)
        val duration = task.estimatedMinutes.coerceIn(15, 360)
        val activity = TimelineActivityEntity(
            title = task.title,
            description = task.notes,
            dateEpochDay = dateEpochDay,
            startMinute = startMinute.coerceIn(0, 1440 - duration),
            durationMinutes = duration,
            category = category.name,
            colorHex = category.colorLong,
            isCompleted = task.isCompleted,
            actualMinutes = if (task.isCompleted) duration else null,
            reminderMinutesBefore = if (task.reminderEnabled) 10 else null,
            linkedTaskId = task.id,
            linkedGoalId = task.linkedGoalId
        )
        return dao.upsertActivity(activity)
    }

    // --- Goals & Milestones ---
    suspend fun upsertGoal(goal: GoalEntity): Long = dao.upsertGoal(goal)
    suspend fun deleteGoal(id: Long) {
        dao.deleteMilestonesForGoal(id)
        dao.deleteGoalById(id)
    }

    suspend fun upsertMilestone(milestone: MilestoneEntity): Long = dao.upsertMilestone(milestone)
    suspend fun deleteMilestone(id: Long) = dao.deleteMilestoneById(id)

    // --- Routines & Steps ---
    suspend fun upsertRoutine(routine: RoutineEntity): Long = dao.upsertRoutine(routine)
    suspend fun deleteRoutine(id: Long) {
        dao.deleteStepsForRoutine(id)
        dao.deleteRoutineById(id)
    }

    suspend fun upsertRoutineStep(step: RoutineStepEntity): Long = dao.upsertRoutineStep(step)
    suspend fun deleteRoutineStep(id: Long) = dao.deleteRoutineStepById(id)

    suspend fun reorderRoutineSteps(steps: List<RoutineStepEntity>) {
        val reindexed = steps.mapIndexed { idx, step -> step.copy(orderIndex = idx) }
        dao.upsertRoutineSteps(reindexed)
    }

    /**
     * Inserts every step of a routine sequentially onto the Timeline for the selected date.
     */
    suspend fun insertRoutineIntoTimeline(
        routine: RoutineEntity,
        dateEpochDay: Long,
        startMinute: Int
    ): List<Long> {
        val steps = dao.getStepsForRoutineOnce(routine.id)
        if (steps.isEmpty()) {
            val id = dao.upsertActivity(
                TimelineActivityEntity(
                    title = routine.title,
                    description = routine.description,
                    dateEpochDay = dateEpochDay,
                    startMinute = startMinute.coerceIn(0, 1410),
                    durationMinutes = 30,
                    category = routine.category,
                    colorHex = routine.colorHex,
                    reminderMinutesBefore = if (routine.reminderEnabled) 5 else null,
                    linkedRoutineId = routine.id
                )
            )
            return listOf(id)
        }
        var cursor = startMinute.coerceIn(0, 1425)
        val createdIds = mutableListOf<Long>()
        steps.forEachIndexed { index, step ->
            val dur = step.durationMinutes.coerceAtLeast(5)
            if (cursor >= 1440) return@forEachIndexed
            val clampedDur = dur.coerceAtMost(1440 - cursor)
            val id = dao.upsertActivity(
                TimelineActivityEntity(
                    title = "${routine.title}: ${step.title}",
                    description = step.notes,
                    dateEpochDay = dateEpochDay,
                    startMinute = cursor,
                    durationMinutes = clampedDur,
                    category = routine.category,
                    colorHex = routine.colorHex,
                    reminderMinutesBefore = if (index == 0 && routine.reminderEnabled) 5 else null,
                    linkedRoutineId = routine.id
                )
            )
            createdIds += id
            cursor += clampedDur
        }
        return createdIds
    }

    // --- Countdowns ---
    suspend fun upsertCountdown(countdown: CountdownEntity): Long = dao.upsertCountdown(countdown)
    suspend fun deleteCountdown(id: Long) = dao.deleteCountdownById(id)

    // --- Journal ---
    suspend fun upsertJournalEntry(entry: JournalEntryEntity): Long = dao.upsertJournalEntry(entry)
    suspend fun deleteJournalEntry(id: Long) = dao.deleteJournalEntryById(id)

    // --- Backup & Restoration (JSON) ---
    suspend fun exportBackupJson(): String {
        val prefs = preferencesRepository.preferencesFlow.first()
        val root = JSONObject()
        root.put("app", "Devouement")
        root.put("schemaVersion", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val prefsJson = JSONObject().apply {
            put("themeMode", prefs.themeMode.name)
            put("accentPreset", prefs.accentPreset.name)
            put("snapIntervalMinutes", prefs.snapIntervalMinutes)
            put("use24HourFormat", prefs.use24HourFormat)
            put("notificationsEnabled", prefs.notificationsEnabled)
            put("alarmVibrationDefault", prefs.alarmVibrationDefault)
            put("dailyDigestHour", prefs.dailyDigestHour)
        }
        root.put("preferences", prefsJson)

        root.put("activities", JSONArray().apply {
            dao.getAllActivitiesOnce().forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id)
                    put("title", a.title)
                    put("description", a.description)
                    put("dateEpochDay", a.dateEpochDay)
                    put("startMinute", a.startMinute)
                    put("durationMinutes", a.durationMinutes)
                    put("category", a.category)
                    put("colorHex", a.colorHex)
                    put("isCompleted", a.isCompleted)
                    a.actualMinutes?.let { put("actualMinutes", it) }
                    put("recurrenceRule", a.recurrenceRule)
                    a.reminderMinutesBefore?.let { put("reminderMinutesBefore", it) }
                    a.linkedTaskId?.let { put("linkedTaskId", it) }
                    a.linkedHabitId?.let { put("linkedHabitId", it) }
                    a.linkedGoalId?.let { put("linkedGoalId", it) }
                    a.linkedRoutineId?.let { put("linkedRoutineId", it) }
                    put("createdAt", a.createdAt)
                })
            }
        })

        root.put("alarms", JSONArray().apply {
            dao.getAllAlarmsOnce().forEach { al ->
                put(JSONObject().apply {
                    put("id", al.id)
                    put("hour", al.hour)
                    put("minute", al.minute)
                    put("label", al.label)
                    put("isEnabled", al.isEnabled)
                    put("repeatDaysMask", al.repeatDaysMask)
                    put("vibrate", al.vibrate)
                    put("snoozeMinutes", al.snoozeMinutes)
                    al.linkedRoutineId?.let { put("linkedRoutineId", it) }
                    put("createdAt", al.createdAt)
                })
            }
        })

        root.put("habits", JSONArray().apply {
            dao.getAllHabitsOnce().forEach { h ->
                put(JSONObject().apply {
                    put("id", h.id)
                    put("title", h.title)
                    put("description", h.description)
                    put("category", h.category)
                    put("colorHex", h.colorHex)
                    put("targetDaysPerWeek", h.targetDaysPerWeek)
                    h.reminderHour?.let { put("reminderHour", it) }
                    h.reminderMinute?.let { put("reminderMinute", it) }
                    h.linkedGoalId?.let { put("linkedGoalId", it) }
                    put("durationMinutes", h.durationMinutes)
                    put("isArchived", h.isArchived)
                    put("createdAt", h.createdAt)
                })
            }
        })

        root.put("habitLogs", JSONArray().apply {
            dao.getAllHabitLogsOnce().forEach { l ->
                put(JSONObject().apply {
                    put("id", l.id)
                    put("habitId", l.habitId)
                    put("dateEpochDay", l.dateEpochDay)
                    put("isCompleted", l.isCompleted)
                    put("completedAt", l.completedAt)
                })
            }
        })

        root.put("tasks", JSONArray().apply {
            dao.getAllTasksOnce().forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("notes", t.notes)
                    put("priority", t.priority)
                    t.dueDateEpochDay?.let { put("dueDateEpochDay", it) }
                    t.dueMinute?.let { put("dueMinute", it) }
                    put("category", t.category)
                    put("isCompleted", t.isCompleted)
                    t.completedAt?.let { put("completedAt", it) }
                    put("estimatedMinutes", t.estimatedMinutes)
                    put("reminderEnabled", t.reminderEnabled)
                    t.linkedGoalId?.let { put("linkedGoalId", it) }
                    t.linkedMilestoneId?.let { put("linkedMilestoneId", it) }
                    put("createdAt", t.createdAt)
                })
            }
        })

        root.put("goals", JSONArray().apply {
            dao.getAllGoalsOnce().forEach { g ->
                put(JSONObject().apply {
                    put("id", g.id)
                    put("title", g.title)
                    put("description", g.description)
                    put("horizon", g.horizon)
                    put("category", g.category)
                    put("colorHex", g.colorHex)
                    g.targetDateEpochDay?.let { put("targetDateEpochDay", it) }
                    put("isCompleted", g.isCompleted)
                    put("createdAt", g.createdAt)
                })
            }
        })

        root.put("milestones", JSONArray().apply {
            dao.getAllMilestonesOnce().forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id)
                    put("goalId", m.goalId)
                    put("title", m.title)
                    put("isCompleted", m.isCompleted)
                    put("orderIndex", m.orderIndex)
                    m.targetDateEpochDay?.let { put("targetDateEpochDay", it) }
                })
            }
        })

        root.put("routines", JSONArray().apply {
            dao.getAllRoutinesOnce().forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    put("title", r.title)
                    put("description", r.description)
                    put("category", r.category)
                    put("colorHex", r.colorHex)
                    put("defaultStartMinute", r.defaultStartMinute)
                    put("reminderEnabled", r.reminderEnabled)
                    put("createdAt", r.createdAt)
                })
            }
        })

        root.put("routineSteps", JSONArray().apply {
            dao.getAllRoutineStepsOnce().forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("routineId", s.routineId)
                    put("title", s.title)
                    put("durationMinutes", s.durationMinutes)
                    put("orderIndex", s.orderIndex)
                    put("notes", s.notes)
                })
            }
        })

        root.put("countdowns", JSONArray().apply {
            dao.getAllCountdownsOnce().forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("title", c.title)
                    put("notes", c.notes)
                    put("targetDateEpochDay", c.targetDateEpochDay)
                    put("targetMinute", c.targetMinute)
                    put("category", c.category)
                    put("colorHex", c.colorHex)
                    put("recurrence", c.recurrence)
                    put("createdAt", c.createdAt)
                })
            }
        })

        root.put("journalEntries", JSONArray().apply {
            dao.getAllJournalEntriesOnce().forEach { j ->
                put(JSONObject().apply {
                    put("id", j.id)
                    put("dateEpochDay", j.dateEpochDay)
                    put("title", j.title)
                    put("content", j.content)
                    put("mood", j.mood)
                    put("tagsCsv", j.tagsCsv)
                    j.linkedGoalId?.let { put("linkedGoalId", it) }
                    put("createdAt", j.createdAt)
                    put("updatedAt", j.updatedAt)
                })
            }
        })

        return root.toString(2)
    }

    suspend fun importBackupJson(json: String): Result<Int> = runCatching {
        val root = JSONObject(json)
        if (root.optString("app") != "Devouement") {
            throw IllegalArgumentException("File is not a valid Devouement backup.")
        }

        // Clear existing tables before clean restore
        dao.clearActivities()
        dao.clearAlarms()
        dao.clearHabitLogs()
        dao.clearHabits()
        dao.clearTasks()
        dao.clearMilestones()
        dao.clearGoals()
        dao.clearRoutineSteps()
        dao.clearRoutines()
        dao.clearCountdowns()
        dao.clearJournalEntries()

        var restoredCount = 0

        root.optJSONObject("preferences")?.let { p ->
            ThemeMode.entries.firstOrNull { it.name == p.optString("themeMode") }?.let {
                preferencesRepository.setThemeMode(it)
            }
            preferencesRepository.setAccentPreset(AccentPreset.fromName(p.optString("accentPreset")))
            if (p.has("snapIntervalMinutes")) {
                preferencesRepository.setSnapIntervalMinutes(p.optInt("snapIntervalMinutes", 30))
            }
            if (p.has("use24HourFormat")) {
                preferencesRepository.setUse24HourFormat(p.optBoolean("use24HourFormat", false))
            }
            if (p.has("notificationsEnabled")) {
                preferencesRepository.setNotificationsEnabled(p.optBoolean("notificationsEnabled", true))
            }
            if (p.has("alarmVibrationDefault")) {
                preferencesRepository.setAlarmVibrationDefault(p.optBoolean("alarmVibrationDefault", true))
            }
        }

        root.optJSONArray("goals")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                dao.upsertGoal(
                    GoalEntity(
                        id = o.optLong("id", 0),
                        title = o.getString("title"),
                        description = o.optString("description", ""),
                        horizon = o.optString("horizon", "SHORT_TERM"),
                        category = o.optString("category", "LEARNING"),
                        colorHex = o.optLong("colorHex", 0xFF6E62E5),
                        targetDateEpochDay = if (o.has("targetDateEpochDay")) o.getLong("targetDateEpochDay") else null,
                        isCompleted = o.optBoolean("isCompleted", false),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
                restoredCount++
            }
        }

        root.optJSONArray("milestones")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                dao.upsertMilestone(
                    MilestoneEntity(
                        id = o.optLong("id", 0),
                        goalId = o.getLong("goalId"),
                        title = o.getString("title"),
                        isCompleted = o.optBoolean("isCompleted", false),
                        orderIndex = o.optInt("orderIndex", i),
                        targetDateEpochDay = if (o.has("targetDateEpochDay")) o.getLong("targetDateEpochDay") else null
                    )
                )
                restoredCount++
            }
        }

        root.optJSONArray("routines")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                dao.upsertRoutine(
                    RoutineEntity(
                        id = o.optLong("id", 0),
                        title = o.getString("title"),
                        description = o.optString("description", ""),
                        category = o.optString("category", "ROUTINE"),
                        colorHex = o.optLong("colorHex", 0xFF64748B),
                        defaultStartMinute = o.optInt("defaultStartMinute", 420),
                        reminderEnabled = o.optBoolean("reminderEnabled", false),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
                restoredCount++
            }
        }

        root.optJSONArray("routineSteps")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                dao.upsertRoutineStep(
                    RoutineStepEntity(
                        id = o.optLong("id", 0),
                        routineId = o.getLong("routineId"),
                        title = o.getString("title"),
                        durationMinutes = o.optInt("durationMinutes", 10),
                        orderIndex = o.optInt("orderIndex", i),
                        notes = o.optString("notes", "")
                    )
                )
                restoredCount++
            }
        }

        root.optJSONArray("habits")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                dao.upsertHabit(
                    HabitEntity(
                        id = o.optLong("id", 0),
                        title = o.getString("title"),
                        description = o.optString("description", ""),
                        category = o.optString("category", "HEALTH"),
                        colorHex = o.optLong("colorHex", 0xFF22A06B),
                        targetDaysPerWeek = o.optInt("targetDaysPerWeek", 7),
                        reminderHour = if (o.has("reminderHour")) o.getInt("reminderHour") else null,
                        reminderMinute = if (o.has("reminderMinute")) o.getInt("reminderMinute") else null,
                        linkedGoalId = if (o.has("linkedGoalId")) o.getLong("linkedGoalId") else null,
                        durationMinutes = o.optInt("durationMinutes", 30),
                        isArchived = o.optBoolean("isArchived", false),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
                restoredCount++
            }
        }

        root.optJSONArray("habitLogs")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                dao.upsertHabitLog(
                    HabitLogEntity(
                        id = o.optLong("id", 0),
                        habitId = o.getLong("habitId"),
                        dateEpochDay = o.getLong("dateEpochDay"),
                        isCompleted = o.optBoolean("isCompleted", true),
                        completedAt = o.optLong("completedAt", System.currentTimeMillis())
                    )
                )
                restoredCount++
            }
        }

        root.optJSONArray("tasks")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                dao.upsertTask(
                    TaskEntity(
                        id = o.optLong("id", 0),
                        title = o.getString("title"),
                        notes = o.optString("notes", ""),
                        priority = o.optInt("priority", 2),
                        dueDateEpochDay = if (o.has("dueDateEpochDay")) o.getLong("dueDateEpochDay") else null,
                        dueMinute = if (o.has("dueMinute")) o.getInt("dueMinute") else null,
                        category = o.optString("category", "DEEP_WORK"),
                        isCompleted = o.optBoolean("isCompleted", false),
                        completedAt = if (o.has("completedAt")) o.getLong("completedAt") else null,
                        estimatedMinutes = o.optInt("estimatedMinutes", 45),
                        reminderEnabled = o.optBoolean("reminderEnabled", false),
                        linkedGoalId = if (o.has("linkedGoalId")) o.getLong("linkedGoalId") else null,
                        linkedMilestoneId = if (o.has("linkedMilestoneId")) o.getLong("linkedMilestoneId") else null,
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
                restoredCount++
            }
        }

        root.optJSONArray("activities")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                dao.upsertActivity(
                    TimelineActivityEntity(
                        id = o.optLong("id", 0),
                        title = o.getString("title"),
                        description = o.optString("description", ""),
                        dateEpochDay = o.getLong("dateEpochDay"),
                        startMinute = o.getInt("startMinute"),
                        durationMinutes = o.getInt("durationMinutes"),
                        category = o.optString("category", "DEEP_WORK"),
                        colorHex = o.optLong("colorHex", 0xFF3B82F6),
                        isCompleted = o.optBoolean("isCompleted", false),
                        actualMinutes = if (o.has("actualMinutes")) o.getInt("actualMinutes") else null,
                        recurrenceRule = o.optString("recurrenceRule", RecurrenceRule.NONE),
                        reminderMinutesBefore = if (o.has("reminderMinutesBefore")) o.getInt("reminderMinutesBefore") else null,
                        linkedTaskId = if (o.has("linkedTaskId")) o.getLong("linkedTaskId") else null,
                        linkedHabitId = if (o.has("linkedHabitId")) o.getLong("linkedHabitId") else null,
                        linkedGoalId = if (o.has("linkedGoalId")) o.getLong("linkedGoalId") else null,
                        linkedRoutineId = if (o.has("linkedRoutineId")) o.getLong("linkedRoutineId") else null,
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
                restoredCount++
            }
        }

        root.optJSONArray("alarms")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                dao.upsertAlarm(
                    AlarmEntity(
                        id = o.optLong("id", 0),
                        hour = o.getInt("hour"),
                        minute = o.getInt("minute"),
                        label = o.optString("label", "Alarm"),
                        isEnabled = o.optBoolean("isEnabled", true),
                        repeatDaysMask = o.optInt("repeatDaysMask", 0),
                        vibrate = o.optBoolean("vibrate", true),
                        snoozeMinutes = o.optInt("snoozeMinutes", 9),
                        linkedRoutineId = if (o.has("linkedRoutineId")) o.getLong("linkedRoutineId") else null,
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
                restoredCount++
            }
        }

        root.optJSONArray("countdowns")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                dao.upsertCountdown(
                    CountdownEntity(
                        id = o.optLong("id", 0),
                        title = o.getString("title"),
                        notes = o.optString("notes", ""),
                        targetDateEpochDay = o.getLong("targetDateEpochDay"),
                        targetMinute = o.optInt("targetMinute", 540),
                        category = o.optString("category", "PERSONAL"),
                        colorHex = o.optLong("colorHex", 0xFFD97706),
                        recurrence = o.optString("recurrence", "NONE"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
                restoredCount++
            }
        }

        root.optJSONArray("journalEntries")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                dao.upsertJournalEntry(
                    JournalEntryEntity(
                        id = o.optLong("id", 0),
                        dateEpochDay = o.getLong("dateEpochDay"),
                        title = o.getString("title"),
                        content = o.getString("content"),
                        mood = o.optInt("mood", 4),
                        tagsCsv = o.optString("tagsCsv", ""),
                        linkedGoalId = if (o.has("linkedGoalId")) o.getLong("linkedGoalId") else null,
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
                restoredCount++
            }
        }

        restoredCount
    }

    /**
     * Pure helper for computing habit streak in days up to today/yesterday.
     */
    fun calculateHabitStreak(habitId: Long, logs: List<HabitLogEntity>): Int {
        val completedDays = logs
            .filter { it.habitId == habitId && it.isCompleted }
            .map { it.dateEpochDay }
            .toSet()
        if (completedDays.isEmpty()) return 0
        var cursor = DateTimeUtils.todayEpochDay()
        if (cursor !in completedDays) cursor -= 1
        var streak = 0
        while (cursor in completedDays) {
            streak++
            cursor--
        }
        return streak
    }

    /**
     * Pure helper computing holistic Goal completion progress (0f..1f) from Milestones, linked Tasks, and linked Habits.
     */
    fun calculateGoalProgress(
        goal: GoalEntity,
        milestones: List<MilestoneEntity>,
        tasks: List<TaskEntity>,
        habits: List<HabitEntity>,
        habitLogs: List<HabitLogEntity>
    ): Float {
        if (goal.isCompleted) return 1f
        val gMilestones = milestones.filter { it.goalId == goal.id }
        val gTasks = tasks.filter { it.linkedGoalId == goal.id }
        val gHabits = habits.filter { it.linkedGoalId == goal.id }

        val scores = mutableListOf<Float>()
        if (gMilestones.isNotEmpty()) {
            scores += gMilestones.count { it.isCompleted }.toFloat() / gMilestones.size
        }
        if (gTasks.isNotEmpty()) {
            scores += gTasks.count { it.isCompleted }.toFloat() / gTasks.size
        }
        if (gHabits.isNotEmpty()) {
            val today = DateTimeUtils.todayEpochDay()
            val windowStart = today - 6
            val habitConsistency = gHabits.map { h ->
                val count = habitLogs.count {
                    it.habitId == h.id && it.isCompleted && it.dateEpochDay in windowStart..today
                }
                (count.toFloat() / h.targetDaysPerWeek.coerceAtLeast(1)).coerceAtMost(1f)
            }.average().toFloat()
            scores += habitConsistency
        }
        return if (scores.isEmpty()) 0f else scores.average().toFloat().coerceIn(0f, 1f)
    }
}
