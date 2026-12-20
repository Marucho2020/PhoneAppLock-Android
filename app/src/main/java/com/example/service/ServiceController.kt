package com.example.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.LockConfig
import com.example.util.PermissionHelper

object ServiceController {
    const val CHANNEL_ID = "shieldlock_protection_channel"
    const val NOTIFICATION_ID = 4102
    const val ACTION_LOCK_NOW = "com.example.action.LOCK_NOW"
    const val ACTION_REFRESH_STATE = "com.example.action.REFRESH_STATE"

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notif_channel_name),
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = context.getString(R.string.notif_channel_desc)
                    setShowBadge(false)
                    enableVibration(false)
                    enableLights(false)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun shouldRunService(context: Context, config: LockConfig): Boolean {
        return config.isOnboardingCompleted &&
            config.isMasterEnabled &&
            config.hasPinSet &&
            config.lockedPackages.isNotEmpty() &&
            PermissionHelper.hasUsageStatsPermission(context) &&
            PermissionHelper.hasOverlayPermission(context)
    }

    fun syncService(context: Context, config: LockConfig) {
        if (shouldRunService(context, config)) {
            startOrRefresh(context)
        } else {
            stopService(context)
        }
    }

    fun startOrRefresh(context: Context) {
        ensureNotificationChannel(context)
        val intent = Intent(context, AppLockMonitorService::class.java).apply {
            action = ACTION_REFRESH_STATE
        }
        try {
            ContextCompat.startForegroundService(context, intent)
        } catch (_: Exception) {
            // Avoid ForegroundServiceStartNotAllowedException if blocked by OS background policy
        }
    }

    fun stopService(context: Context) {
        try {
            context.stopService(Intent(context, AppLockMonitorService::class.java))
        } catch (_: Exception) {
            // Ignore
        }
    }
}
