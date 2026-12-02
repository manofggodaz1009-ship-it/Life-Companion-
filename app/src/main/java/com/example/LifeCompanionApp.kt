package com.example

import android.app.Application
import com.example.data.AppDatabase
import com.example.data.SettingsDataStore
import com.example.notifications.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class LifeCompanionApp : Application() {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val database by lazy { AppDatabase.getInstance(this) }
    val settingsStore by lazy { SettingsDataStore(this) }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createNotificationChannels(this)
        applicationScope.launch {
            database.ensureDefaultUserProfile()
        }
    }
}
