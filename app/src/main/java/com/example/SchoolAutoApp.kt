package com.example

import android.app.Application
import com.example.data.local.AppPreferences
import com.example.data.local.SchoolAutoDatabase
import com.example.data.local.SchoolAutoRepository
import com.example.data.remote.SyncRepository
import com.example.work.ReminderWorker
import com.example.work.SyncWorker

class SchoolAutoApp : Application() {
    lateinit var database: SchoolAutoDatabase
        private set
    lateinit var preferences: AppPreferences
        private set
    lateinit var repository: SchoolAutoRepository
        private set
    lateinit var syncRepository: SyncRepository
        private set

    override fun onCreate() {
        super.onCreate()
        com.example.security.AppIntegrityGuard.verify(this)
        com.example.data.remote.SupabaseClientProvider.init(this)
        database = SchoolAutoDatabase.getInstance(this)
        preferences = AppPreferences(this)
        repository = SchoolAutoRepository(database.dao(), preferences)
        syncRepository = SyncRepository(this, database.dao(), preferences)
        runCatching {
            SyncWorker.schedulePeriodic(this)
            ReminderWorker.schedule(this)
        }
    }
}
