package com.example

import android.app.Application
import com.example.core.database.ApexVisionDatabase
import com.example.core.datastore.UserPreferencesRepository
import com.example.data.repository.ApexVisionRepository
import com.example.engine.AffirmationTtsPlayer
import com.example.engine.ReminderScheduler

class ApexVisionContainer(application: Application) {
    val database: ApexVisionDatabase by lazy { ApexVisionDatabase.getInstance(application) }
    val preferences: UserPreferencesRepository by lazy { UserPreferencesRepository(application) }
    val repository: ApexVisionRepository by lazy {
        ApexVisionRepository(application, database, preferences)
    }
    val ttsPlayer: AffirmationTtsPlayer by lazy { AffirmationTtsPlayer(application) }
}

class ApexVisionApplication : Application() {
    lateinit var container: ApexVisionContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = ApexVisionContainer(this)
        ReminderScheduler.ensureChannel(this)
    }
}
