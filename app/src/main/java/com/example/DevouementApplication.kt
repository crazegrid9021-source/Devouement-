package com.example

import android.app.Application
import com.example.data.local.DevouementDatabase
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.DevouementRepository
import com.example.system.AlarmScheduler
import com.example.system.DevouementWorker
import com.example.system.NotificationHelper

class DevouementApplication : Application() {
    lateinit var database: DevouementDatabase
        private set
    lateinit var preferencesRepository: UserPreferencesRepository
        private set
    lateinit var repository: DevouementRepository
        private set
    lateinit var alarmScheduler: AlarmScheduler
        private set

    override fun onCreate() {
        super.onCreate()
        database = DevouementDatabase.getInstance(this)
        preferencesRepository = UserPreferencesRepository(this)
        repository = DevouementRepository(database.dao(), preferencesRepository)
        alarmScheduler = AlarmScheduler(this)
        NotificationHelper.createChannels(this)
        DevouementWorker.schedulePeriodic(this)
    }
}
