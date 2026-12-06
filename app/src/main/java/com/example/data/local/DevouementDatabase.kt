package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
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

@Database(
    entities = [
        TimelineActivityEntity::class,
        AlarmEntity::class,
        HabitEntity::class,
        HabitLogEntity::class,
        TaskEntity::class,
        GoalEntity::class,
        MilestoneEntity::class,
        RoutineEntity::class,
        RoutineStepEntity::class,
        CountdownEntity::class,
        JournalEntryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class DevouementDatabase : RoomDatabase() {
    abstract fun dao(): DevouementDao

    companion object {
        @Volatile
        private var INSTANCE: DevouementDatabase? = null

        fun getInstance(context: Context): DevouementDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DevouementDatabase::class.java,
                    "devouement_life_os.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
