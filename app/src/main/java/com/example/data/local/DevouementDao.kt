package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.AlarmEntity
import com.example.data.model.CountdownEntity
import com.example.data.model.GoalEntity
import com.example.data.model.HabitEntity
import com.example.data.model.HabitLogEntity
import com.example.data.model.JournalEntryEntity
import com.example.data.model.MilestoneEntity
import com.example.data.model.RoutineEntity
import com.example.data.model.RoutineStepEntity
import com.example.data.model.TaskEntity
import com.example.data.model.TimelineActivityEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DevouementDao {
    // Timeline Activities
    @Query("SELECT * FROM timeline_activities ORDER BY dateEpochDay ASC, startMinute ASC")
    fun observeAllActivities(): Flow<List<TimelineActivityEntity>>

    @Query("SELECT * FROM timeline_activities ORDER BY dateEpochDay ASC, startMinute ASC")
    suspend fun getAllActivitiesOnce(): List<TimelineActivityEntity>

    @Query("SELECT * FROM timeline_activities WHERE id = :id LIMIT 1")
    suspend fun getActivityById(id: Long): TimelineActivityEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertActivity(activity: TimelineActivityEntity): Long

    @Update
    suspend fun updateActivity(activity: TimelineActivityEntity)

    @Query("DELETE FROM timeline_activities WHERE id = :id")
    suspend fun deleteActivityById(id: Long)

    @Query("DELETE FROM timeline_activities")
    suspend fun clearActivities()

    // Alarms
    @Query("SELECT * FROM alarms ORDER BY hour ASC, minute ASC")
    fun observeAllAlarms(): Flow<List<AlarmEntity>>

    @Query("SELECT * FROM alarms ORDER BY hour ASC, minute ASC")
    suspend fun getAllAlarmsOnce(): List<AlarmEntity>

    @Query("SELECT * FROM alarms WHERE id = :id LIMIT 1")
    suspend fun getAlarmById(id: Long): AlarmEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlarm(alarm: AlarmEntity): Long

    @Query("DELETE FROM alarms WHERE id = :id")
    suspend fun deleteAlarmById(id: Long)

    @Query("DELETE FROM alarms")
    suspend fun clearAlarms()

    // Habits & Logs
    @Query("SELECT * FROM habits WHERE isArchived = 0 ORDER BY createdAt ASC")
    fun observeActiveHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits ORDER BY createdAt ASC")
    suspend fun getAllHabitsOnce(): List<HabitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabit(habit: HabitEntity): Long

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteHabitById(id: Long)

    @Query("DELETE FROM habits")
    suspend fun clearHabits()

    @Query("SELECT * FROM habit_logs ORDER BY dateEpochDay DESC")
    fun observeAllHabitLogs(): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs")
    suspend fun getAllHabitLogsOnce(): List<HabitLogEntity>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND dateEpochDay = :epochDay LIMIT 1")
    suspend fun getHabitLog(habitId: Long, epochDay: Long): HabitLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabitLog(log: HabitLogEntity): Long

    @Delete
    suspend fun deleteHabitLog(log: HabitLogEntity)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId")
    suspend fun deleteLogsForHabit(habitId: Long)

    @Query("DELETE FROM habit_logs")
    suspend fun clearHabitLogs()

    // Tasks
    @Query("SELECT * FROM tasks ORDER BY isCompleted ASC, priority DESC, dueDateEpochDay ASC")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks")
    suspend fun getAllTasksOnce(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getTaskById(id: Long): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: TaskEntity): Long

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTaskById(id: Long)

    @Query("DELETE FROM tasks")
    suspend fun clearTasks()

    // Goals & Milestones
    @Query("SELECT * FROM goals ORDER BY isCompleted ASC, targetDateEpochDay ASC, createdAt DESC")
    fun observeAllGoals(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals")
    suspend fun getAllGoalsOnce(): List<GoalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoal(goal: GoalEntity): Long

    @Query("DELETE FROM goals WHERE id = :id")
    suspend fun deleteGoalById(id: Long)

    @Query("DELETE FROM goals")
    suspend fun clearGoals()

    @Query("SELECT * FROM milestones ORDER BY orderIndex ASC, id ASC")
    fun observeAllMilestones(): Flow<List<MilestoneEntity>>

    @Query("SELECT * FROM milestones")
    suspend fun getAllMilestonesOnce(): List<MilestoneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMilestone(milestone: MilestoneEntity): Long

    @Query("DELETE FROM milestones WHERE id = :id")
    suspend fun deleteMilestoneById(id: Long)

    @Query("DELETE FROM milestones WHERE goalId = :goalId")
    suspend fun deleteMilestonesForGoal(goalId: Long)

    @Query("DELETE FROM milestones")
    suspend fun clearMilestones()

    // Routines & Steps
    @Query("SELECT * FROM routines ORDER BY defaultStartMinute ASC, createdAt ASC")
    fun observeAllRoutines(): Flow<List<RoutineEntity>>

    @Query("SELECT * FROM routines")
    suspend fun getAllRoutinesOnce(): List<RoutineEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoutine(routine: RoutineEntity): Long

    @Query("DELETE FROM routines WHERE id = :id")
    suspend fun deleteRoutineById(id: Long)

    @Query("DELETE FROM routines")
    suspend fun clearRoutines()

    @Query("SELECT * FROM routine_steps ORDER BY orderIndex ASC, id ASC")
    fun observeAllRoutineSteps(): Flow<List<RoutineStepEntity>>

    @Query("SELECT * FROM routine_steps WHERE routineId = :routineId ORDER BY orderIndex ASC, id ASC")
    suspend fun getStepsForRoutineOnce(routineId: Long): List<RoutineStepEntity>

    @Query("SELECT * FROM routine_steps")
    suspend fun getAllRoutineStepsOnce(): List<RoutineStepEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoutineStep(step: RoutineStepEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoutineSteps(steps: List<RoutineStepEntity>)

    @Query("DELETE FROM routine_steps WHERE id = :id")
    suspend fun deleteRoutineStepById(id: Long)

    @Query("DELETE FROM routine_steps WHERE routineId = :routineId")
    suspend fun deleteStepsForRoutine(routineId: Long)

    @Query("DELETE FROM routine_steps")
    suspend fun clearRoutineSteps()

    // Countdowns
    @Query("SELECT * FROM countdowns ORDER BY targetDateEpochDay ASC, targetMinute ASC")
    fun observeAllCountdowns(): Flow<List<CountdownEntity>>

    @Query("SELECT * FROM countdowns")
    suspend fun getAllCountdownsOnce(): List<CountdownEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCountdown(countdown: CountdownEntity): Long

    @Query("DELETE FROM countdowns WHERE id = :id")
    suspend fun deleteCountdownById(id: Long)

    @Query("DELETE FROM countdowns")
    suspend fun clearCountdowns()

    // Journal Entries
    @Query("SELECT * FROM journal_entries ORDER BY dateEpochDay DESC, updatedAt DESC")
    fun observeAllJournalEntries(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries")
    suspend fun getAllJournalEntriesOnce(): List<JournalEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJournalEntry(entry: JournalEntryEntity): Long

    @Query("DELETE FROM journal_entries WHERE id = :id")
    suspend fun deleteJournalEntryById(id: Long)

    @Query("DELETE FROM journal_entries")
    suspend fun clearJournalEntries()
}
