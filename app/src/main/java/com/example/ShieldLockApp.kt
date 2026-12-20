package com.example

import android.app.Application
import com.example.data.InstalledAppsRepository
import com.example.data.LockSettingsRepository
import com.example.data.SessionLockManager
import com.example.service.ServiceController

class ShieldLockApp : Application() {

    lateinit var settingsRepository: LockSettingsRepository
        private set

    lateinit var sessionLockManager: SessionLockManager
        private set

    lateinit var installedAppsRepository: InstalledAppsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        settingsRepository = LockSettingsRepository(this)
        sessionLockManager = SessionLockManager()
        installedAppsRepository = InstalledAppsRepository(this)
        ServiceController.ensureNotificationChannel(this)
    }
}
