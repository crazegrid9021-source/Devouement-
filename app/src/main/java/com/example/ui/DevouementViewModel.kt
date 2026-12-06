package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.AlarmEntity
import com.example.data.model.CountdownEntity
import com.example.data.model.DateTimeUtils
import com.example.data.model.GoalEntity
import com.example.data.model.HabitEntity
import com.example.data.model.HabitLogEntity
import com.example.data.model.JournalEntryEntity
import com.example.data.model.MilestoneEntity
import com.example.data.model.RoutineEntity
import com.example.data.model.RoutineStepEntity
import com.example.data.model.TaskEntity
import com.example.data.model.TimelineActivityEntity
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.DevouementRepository
import com.example.system.AlarmScheduler
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DevouementViewModel(
    val repository: DevouementRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val alarmScheduler: AlarmScheduler
) : ViewModel() {

    val preferences: StateFlow<UserPreferences?> = preferencesRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _selectedDateEpochDay = MutableStateFlow(DateTimeUtils.todayEpochDay())
    val selectedDateEpochDay: StateFlow<Long> = _selectedDateEpochDay.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val activities: StateFlow<List<TimelineActivityEntity>> = repository.allActivities
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val alarms: StateFlow<List<AlarmEntity>> = repository.allAlarms
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val habits: StateFlow<List<HabitEntity>> = repository.activeHabits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val habitLogs: StateFlow<List<HabitLogEntity>> = repository.allHabitLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<TaskEntity>> = repository.allTasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val goals: StateFlow<List<GoalEntity>> = repository.allGoals
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val milestones: StateFlow<List<MilestoneEntity>> = repository.allMilestones
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val routines: StateFlow<List<RoutineEntity>> = repository.allRoutines
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val routineSteps: StateFlow<List<RoutineStepEntity>> = repository.allRoutineSteps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val countdowns: StateFlow<List<CountdownEntity>> = repository.allCountdowns
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val journalEntries: StateFlow<List<JournalEntryEntity>> = repository.allJournalEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectDate(epochDay: Long) {
        _selectedDateEpochDay.value = epochDay
    }

    fun showMessage(msg: String) {
        _statusMessage.value = msg
    }

    fun clearMessage() {
        _statusMessage.value = null
    }

    fun canScheduleExactAlarms(): Boolean = alarmScheduler.canScheduleExactAlarms()

    // --- Preferences ---
    fun completeIntro() {
        viewModelScope.launch { preferencesRepository.setHasCompletedIntro(true) }
    }

    fun saveLastRoute(route: String) {
        viewModelScope.launch { preferencesRepository.setLastRoute(route) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setAccentPreset(preset: AccentPreset) {
        viewModelScope.launch { preferencesRepository.setAccentPreset(preset) }
    }

    fun setSnapInterval(minutes: Int) {
        viewModelScope.launch { preferencesRepository.setSnapIntervalMinutes(minutes) }
    }

    fun setUse24HourFormat(use24Hour: Boolean) {
        viewModelScope.launch { preferencesRepository.setUse24HourFormat(use24Hour) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setNotificationsEnabled(enabled) }
    }

    fun setAlarmVibrationDefault(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAlarmVibrationDefault(enabled) }
    }

    fun setDailyDigestHour(hour: Int) {
        viewModelScope.launch { preferencesRepository.setDailyDigestHour(hour) }
    }

    // --- Timeline ---
    fun saveActivity(activity: TimelineActivityEntity) {
        viewModelScope.launch {
            val id = repository.upsertActivity(activity)
            val saved = activity.copy(id = if (activity.id == 0L) id else activity.id)
            if (preferences.value?.notificationsEnabled != false) {
                alarmScheduler.scheduleActivityReminder(saved)
            }
        }
    }

    fun deleteActivity(id: Long) {
        viewModelScope.launch {
            alarmScheduler.cancelActivityReminder(id)
            repository.deleteActivity(id)
            showMessage("Activity removed")
        }
    }

    fun toggleActivityCompletion(activity: TimelineActivityEntity, activeDate: Long) {
        viewModelScope.launch {
            repository.toggleActivityCompletion(activity, activeDate)
            if (!activity.isCompleted) {
                alarmScheduler.cancelActivityReminder(activity.id)
            }
        }
    }

    // --- Alarms ---
    fun saveAlarm(alarm: AlarmEntity) {
        viewModelScope.launch {
            val id = repository.upsertAlarm(alarm)
            val saved = alarm.copy(id = if (alarm.id == 0L) id else alarm.id)
            if (saved.isEnabled) {
                alarmScheduler.scheduleAlarm(saved)
                showMessage("Alarm scheduled for ${DateTimeUtils.formatTime(saved.hour * 60 + saved.minute, preferences.value?.use24HourFormat == true)}")
            } else {
                alarmScheduler.cancelAlarm(saved.id)
            }
        }
    }

    fun toggleAlarm(alarm: AlarmEntity) {
        saveAlarm(alarm.copy(isEnabled = !alarm.isEnabled))
    }

    fun deleteAlarm(id: Long) {
        viewModelScope.launch {
            alarmScheduler.cancelAlarm(id)
            repository.deleteAlarm(id)
            showMessage("Alarm deleted")
        }
    }

    // --- Habits ---
    fun saveHabit(habit: HabitEntity) {
        viewModelScope.launch {
            val id = repository.upsertHabit(habit)
            val saved = habit.copy(id = if (habit.id == 0L) id else habit.id)
            if (preferences.value?.notificationsEnabled != false) {
                alarmScheduler.scheduleHabitReminder(saved)
            }
        }
    }

    fun deleteHabit(id: Long) {
        viewModelScope.launch {
            alarmScheduler.cancelHabitReminder(id)
            repository.deleteHabit(id)
            showMessage("Habit deleted")
        }
    }

    fun toggleHabitOnDate(habitId: Long, epochDay: Long) {
        viewModelScope.launch { repository.toggleHabitCompletion(habitId, epochDay) }
    }

    fun scheduleHabitOnTimeline(habit: HabitEntity, dateEpochDay: Long, startMinute: Int) {
        viewModelScope.launch {
            val id = repository.scheduleHabitOnTimeline(habit, dateEpochDay, startMinute)
            val saved = TimelineActivityEntity(
                id = id,
                title = habit.title,
                description = habit.description,
                dateEpochDay = dateEpochDay,
                startMinute = startMinute,
                durationMinutes = habit.durationMinutes.coerceAtLeast(15),
                category = habit.category,
                colorHex = habit.colorHex,
                reminderMinutesBefore = 10,
                linkedHabitId = habit.id,
                linkedGoalId = habit.linkedGoalId
            )
            alarmScheduler.scheduleActivityReminder(saved)
            showMessage("Scheduled \"${habit.title}\" on Timeline")
        }
    }

    // --- Tasks ---
    fun saveTask(task: TaskEntity) {
        viewModelScope.launch { repository.upsertTask(task) }
    }

    fun toggleTask(task: TaskEntity) {
        viewModelScope.launch { repository.toggleTaskCompletion(task) }
    }

    fun deleteTask(id: Long) {
        viewModelScope.launch {
            repository.deleteTask(id)
            showMessage("Task deleted")
        }
    }

    fun scheduleTaskOnTimeline(task: TaskEntity, dateEpochDay: Long, startMinute: Int) {
        viewModelScope.launch {
            val id = repository.scheduleTaskOnTimeline(task, dateEpochDay, startMinute)
            if (task.reminderEnabled) {
                alarmScheduler.scheduleActivityReminder(
                    TimelineActivityEntity(
                        id = id,
                        title = task.title,
                        dateEpochDay = dateEpochDay,
                        startMinute = startMinute,
                        durationMinutes = task.estimatedMinutes.coerceIn(15, 360),
                        reminderMinutesBefore = 10
                    )
                )
            }
            showMessage("Added \"${task.title}\" to Timeline")
        }
    }

    // --- Goals & Milestones ---
    fun saveGoal(goal: GoalEntity) {
        viewModelScope.launch { repository.upsertGoal(goal) }
    }

    fun deleteGoal(id: Long) {
        viewModelScope.launch {
            repository.deleteGoal(id)
            showMessage("Goal deleted")
        }
    }

    fun saveMilestone(milestone: MilestoneEntity) {
        viewModelScope.launch { repository.upsertMilestone(milestone) }
    }

    fun deleteMilestone(id: Long) {
        viewModelScope.launch { repository.deleteMilestone(id) }
    }

    // --- Routines & Steps ---
    fun saveRoutine(routine: RoutineEntity, onSaved: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.upsertRoutine(routine)
            onSaved(if (routine.id == 0L) id else routine.id)
        }
    }

    fun deleteRoutine(id: Long) {
        viewModelScope.launch {
            repository.deleteRoutine(id)
            showMessage("Routine deleted")
        }
    }

    fun saveRoutineStep(step: RoutineStepEntity) {
        viewModelScope.launch { repository.upsertRoutineStep(step) }
    }

    fun deleteRoutineStep(id: Long) {
        viewModelScope.launch { repository.deleteRoutineStep(id) }
    }

    fun reorderRoutineSteps(steps: List<RoutineStepEntity>) {
        viewModelScope.launch { repository.reorderRoutineSteps(steps) }
    }

    fun insertRoutineIntoTimeline(routine: RoutineEntity, dateEpochDay: Long, startMinute: Int) {
        viewModelScope.launch {
            val ids = repository.insertRoutineIntoTimeline(routine, dateEpochDay, startMinute)
            showMessage("Inserted ${ids.size} block${if (ids.size == 1) "" else "s"} from \"${routine.title}\"")
        }
    }

    // --- Countdowns ---
    fun saveCountdown(countdown: CountdownEntity) {
        viewModelScope.launch { repository.upsertCountdown(countdown) }
    }

    fun deleteCountdown(id: Long) {
        viewModelScope.launch {
            repository.deleteCountdown(id)
            showMessage("Countdown deleted")
        }
    }

    // --- Journal ---
    fun saveJournalEntry(entry: JournalEntryEntity) {
        viewModelScope.launch {
            repository.upsertJournalEntry(entry.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    fun deleteJournalEntry(id: Long) {
        viewModelScope.launch {
            repository.deleteJournalEntry(id)
            showMessage("Journal entry deleted")
        }
    }

    // --- Backup & Restore ---
    suspend fun buildBackupJson(): String = repository.exportBackupJson()

    fun restoreFromJson(json: String) {
        viewModelScope.launch {
            val result = repository.importBackupJson(json)
            result.onSuccess { count ->
                alarmScheduler.rescheduleAllFromDatabase()
                showMessage("Restored $count records from backup")
            }.onFailure { err ->
                showMessage("Restore failed: ${err.localizedMessage ?: "Invalid file"}")
            }
        }
    }

    class Factory(
        private val repository: DevouementRepository,
        private val preferencesRepository: UserPreferencesRepository,
        private val alarmScheduler: AlarmScheduler
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DevouementViewModel(repository, preferencesRepository, alarmScheduler) as T
        }
    }
}
