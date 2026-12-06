package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object RecurrenceRule {
    const val NONE = "NONE"
    const val DAILY = "DAILY"
    const val WEEKDAYS = "WEEKDAYS"
    const val WEEKLY = "WEEKLY"
    val all = listOf(NONE, DAILY, WEEKDAYS, WEEKLY)
    fun label(rule: String): String = when (rule) {
        DAILY -> "Daily"
        WEEKDAYS -> "Weekdays"
        WEEKLY -> "Weekly"
        else -> "Once"
    }
}

object CountdownRecurrence {
    const val NONE = "NONE"
    const val WEEKLY = "WEEKLY"
    const val MONTHLY = "MONTHLY"
    const val YEARLY = "YEARLY"
    val all = listOf(NONE, WEEKLY, MONTHLY, YEARLY)
    fun label(rule: String): String = when (rule) {
        WEEKLY -> "Weekly"
        MONTHLY -> "Monthly"
        YEARLY -> "Yearly"
        else -> "One-time"
    }
}

object GoalHorizon {
    const val SHORT_TERM = "SHORT_TERM"
    const val LONG_TERM = "LONG_TERM"
}

enum class TaskPriority(val level: Int, val label: String) {
    LOW(1, "Low"),
    MEDIUM(2, "Medium"),
    HIGH(3, "High"),
    URGENT(4, "Urgent");

    companion object {
        fun fromLevel(level: Int): TaskPriority = entries.firstOrNull { it.level == level } ?: MEDIUM
    }
}

@Entity(tableName = "timeline_activities")
data class TimelineActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val dateEpochDay: Long,
    val startMinute: Int,
    val durationMinutes: Int,
    val category: String = "DEEP_WORK",
    val colorHex: Long = 0xFF3B82F6,
    val isCompleted: Boolean = false,
    val actualMinutes: Int? = null,
    val recurrenceRule: String = RecurrenceRule.NONE,
    val reminderMinutesBefore: Int? = null,
    val linkedTaskId: Long? = null,
    val linkedHabitId: Long? = null,
    val linkedGoalId: Long? = null,
    val linkedRoutineId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hour: Int,
    val minute: Int,
    val label: String = "Alarm",
    val isEnabled: Boolean = true,
    /** Bitmask: bit 0=Mon, 1=Tue, 2=Wed, 3=Thu, 4=Fri, 5=Sat, 6=Sun */
    val repeatDaysMask: Int = 0,
    val vibrate: Boolean = true,
    val snoozeMinutes: Int = 9,
    val linkedRoutineId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val category: String = "HEALTH",
    val colorHex: Long = 0xFF22A06B,
    val targetDaysPerWeek: Int = 7,
    val reminderHour: Int? = null,
    val reminderMinute: Int? = null,
    val linkedGoalId: Long? = null,
    val durationMinutes: Int = 30,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "habit_logs",
    indices = [Index(value = ["habitId", "dateEpochDay"], unique = true)]
)
data class HabitLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val dateEpochDay: Long,
    val isCompleted: Boolean = true,
    val completedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val priority: Int = TaskPriority.MEDIUM.level,
    val dueDateEpochDay: Long? = null,
    val dueMinute: Int? = null,
    val category: String = "DEEP_WORK",
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val estimatedMinutes: Int = 45,
    val reminderEnabled: Boolean = false,
    val linkedGoalId: Long? = null,
    val linkedMilestoneId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val horizon: String = GoalHorizon.SHORT_TERM,
    val category: String = "LEARNING",
    val colorHex: Long = 0xFF6E62E5,
    val targetDateEpochDay: Long? = null,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "milestones")
data class MilestoneEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val goalId: Long,
    val title: String,
    val isCompleted: Boolean = false,
    val orderIndex: Int = 0,
    val targetDateEpochDay: Long? = null
)

@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val category: String = "ROUTINE",
    val colorHex: Long = 0xFF64748B,
    val defaultStartMinute: Int = 420, // 07:00
    val reminderEnabled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "routine_steps")
data class RoutineStepEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long,
    val title: String,
    val durationMinutes: Int = 10,
    val orderIndex: Int = 0,
    val notes: String = ""
)

@Entity(tableName = "countdowns")
data class CountdownEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val targetDateEpochDay: Long,
    val targetMinute: Int = 540, // 09:00
    val category: String = "PERSONAL",
    val colorHex: Long = 0xFFD97706,
    val recurrence: String = CountdownRecurrence.NONE,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val title: String,
    val content: String,
    val mood: Int = 4, // 1..5
    val tagsCsv: String = "",
    val linkedGoalId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
