package com.example.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.ShieldLockApp
import com.example.data.LockConfig
import com.example.data.LockMode
import com.example.data.SessionState
import com.example.lock.LockOverlayActivity
import com.example.util.PermissionHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Ultra-lightweight, event-driven foreground service for local app locking.
 *
 * Battery optimization design:
 * 1. Zero polling when screen is off (cancelled immediately on ACTION_SCREEN_OFF).
 * 2. Zero polling in Mode 1 (Session Unlock) once the user unlocks for the session.
 * 3. Stops completely when master protection is paused or locked list is empty.
 * 4. Reads only small incremental UsageEvents windows when actively guarding.
 */
class AppLockMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var monitorJob: Job? = null
    private var observerJob: Job? = null

    private lateinit var app: ShieldLockApp
    private lateinit var usageStatsManager: UsageStatsManager
    private lateinit var powerManager: PowerManager
    private lateinit var notificationManager: NotificationManager

    @Volatile
    private var isScreenInteractive: Boolean = true

    @Volatile
    private var currentConfig: LockConfig = LockConfig()

    @Volatile
    private var currentSession: SessionState = SessionState()

    @Volatile
    private var lastLaunchedPackage: String? = null

    @Volatile
    private var lastLaunchElapsedMs: Long = 0L

    private var lastEventTimestampMs: Long = 0L

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    isScreenInteractive = false
                    stopMonitoringLoop()
                    app.sessionLockManager.lockAllNow()
                    lastLaunchedPackage = null
                    updateNotification()
                }

                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                    isScreenInteractive = powerManager.isInteractive
                    lastEventTimestampMs = System.currentTimeMillis() - 1_500L
                    lastLaunchedPackage = null
                    evaluateMonitoringState()
                    updateNotification()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        app = application as ShieldLockApp
        usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        isScreenInteractive = powerManager.isInteractive
        lastEventTimestampMs = System.currentTimeMillis() - 1_000L

        ServiceController.ensureNotificationChannel(this)
        promoteToForeground(buildNotification(currentConfig, currentSession))
        registerScreenReceiver()
        observeState()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ServiceController.ACTION_LOCK_NOW) {
            app.sessionLockManager.lockAllNow()
            lastLaunchedPackage = null
            lastEventTimestampMs = System.currentTimeMillis() - 1_000L
            evaluateMonitoringState()
            updateNotification()
        } else {
            promoteToForeground(buildNotification(currentConfig, currentSession))
            evaluateMonitoringState()
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        stopMonitoringLoop()
        observerJob?.cancel()
        try {
            unregisterReceiver(screenReceiver)
        } catch (_: Exception) {
            // Receiver not registered
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun promoteToForeground(notification: Notification) {
        try {
            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else {
                0
            }
            ServiceCompat.startForeground(this, ServiceController.NOTIFICATION_ID, notification, type)
        } catch (_: Exception) {
            stopSelf()
        }
    }

    private fun registerScreenReceiver() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(
            this,
            screenReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    private fun observeState() {
        observerJob = serviceScope.launch {
            combine(
                app.settingsRepository.configFlow,
                app.sessionLockManager.sessionState,
            ) { config, session -> config to session }
                .collect { (config, session) ->
                    currentConfig = config
                    currentSession = session

                    if (!ServiceController.shouldRunService(this@AppLockMonitorService, config)) {
                        stopMonitoringLoop()
                        stopSelf()
                        return@collect
                    }

                    updateNotification()
                    evaluateMonitoringState()
                }
        }
    }

    private fun evaluateMonitoringState() {
        val config = currentConfig
        val session = currentSession

        val shouldStopPolling = !isScreenInteractive ||
            !config.isMasterEnabled ||
            config.lockedPackages.isEmpty() ||
            !config.hasPinSet ||
            !PermissionHelper.hasUsageStatsPermission(this) ||
            (config.lockMode == LockMode.SESSION_UNTIL_SCREEN_OFF && session.isSessionUnlocked)

        if (shouldStopPolling) {
            stopMonitoringLoop()
        } else if (monitorJob?.isActive != true) {
            startMonitoringLoop()
        }
    }

    private fun startMonitoringLoop() {
        monitorJob?.cancel()
        lastEventTimestampMs = System.currentTimeMillis() - 1_200L

        monitorJob = serviceScope.launch {
            while (isActive) {
                checkForegroundEvents()
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    private fun stopMonitoringLoop() {
        monitorJob?.cancel()
        monitorJob = null
    }

    private fun checkForegroundEvents() {
        if (!isScreenInteractive) return
        val config = currentConfig
        if (!config.isMasterEnabled || config.lockedPackages.isEmpty()) return

        val now = System.currentTimeMillis()
        val queryStart = if (lastEventTimestampMs <= 0L || now - lastEventTimestampMs > 60_000L) {
            now - 2_000L
        } else {
            lastEventTimestampMs - 200L
        }

        val events = try {
            usageStatsManager.queryEvents(queryStart, now)
        } catch (_: Exception) {
            return
        }

        var latestForegroundPkg: String? = null
        var latestEventTime = lastEventTimestampMs
        val event = UsageEvents.Event()

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val isResume = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
            } else {
                @Suppress("DEPRECATION")
                event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            }

            if (isResume && event.timeStamp >= latestEventTime) {
                val pkg = event.packageName ?: continue
                // Ignore transient system UI overlays (notification shade, biometric sheet)
                if (pkg in IGNORED_TRANSIENT_PACKAGES) continue
                latestEventTime = event.timeStamp
                latestForegroundPkg = pkg
            }
        }

        lastEventTimestampMs = maxOf(lastEventTimestampMs, now - 500L)

        val fgPkg = latestForegroundPkg ?: return
        handleForegroundPackage(fgPkg, config)
    }

    private fun handleForegroundPackage(foregroundPackage: String, config: LockConfig) {
        val ownPackage = packageName
        if (foregroundPackage == ownPackage) return

        // Update Mode 2 state when moving away from the temporarily unlocked app
        app.sessionLockManager.onForegroundAppChanged(
            foregroundPackage = foregroundPackage,
            ownPackageName = ownPackage,
            lockMode = config.lockMode,
        )

        val shouldLock = app.sessionLockManager.shouldLockApp(foregroundPackage, config)
        if (!shouldLock) {
            lastLaunchedPackage = null
            return
        }

        val elapsed = SystemClock.elapsedRealtime()
        if (foregroundPackage == lastLaunchedPackage && elapsed - lastLaunchElapsedMs < RELAUNCH_DEBOUNCE_MS) {
            return
        }

        lastLaunchedPackage = foregroundPackage
        lastLaunchElapsedMs = elapsed
        launchLockOverlay(foregroundPackage)
    }

    private fun launchLockOverlay(targetPackage: String) {
        val intent = Intent(this, LockOverlayActivity::class.java).apply {
            putExtra(LockOverlayActivity.EXTRA_TARGET_PACKAGE, targetPackage)
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION,
            )
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
            // Silently skip if overlay blocked temporarily by OS
        }
    }

    private fun updateNotification() {
        try {
            notificationManager.notify(
                ServiceController.NOTIFICATION_ID,
                buildNotification(currentConfig, currentSession),
            )
        } catch (_: Exception) {
            // Ignore notification errors if permission revoked
        }
    }

    private fun buildNotification(config: LockConfig, session: SessionState): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            100,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val lockNowIntent = PendingIntent.getBroadcast(
            this,
            101,
            Intent(this, NotificationActionReceiver::class.java).apply {
                action = ServiceController.ACTION_LOCK_NOW
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val isUnlockedSession = config.lockMode == LockMode.SESSION_UNTIL_SCREEN_OFF && session.isSessionUnlocked
        val title = if (isUnlockedSession) {
            getString(R.string.notif_title_session_open)
        } else {
            getString(R.string.notif_title_guarding)
        }
        val body = if (isUnlockedSession) {
            getString(R.string.notif_body_session_open)
        } else {
            getString(R.string.notif_body_guarding, config.lockedPackages.size)
        }

        val builder = NotificationCompat.Builder(this, ServiceController.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)

        if (isUnlockedSession || session.temporarilyUnlockedPackage != null) {
            builder.addAction(
                R.drawable.ic_stat_shield,
                getString(R.string.notif_action_lock_now),
                lockNowIntent,
            )
        }

        return builder.build()
    }

    companion object {
        private const val POLL_INTERVAL_MS = 350L
        private const val RELAUNCH_DEBOUNCE_MS = 900L
        private val IGNORED_TRANSIENT_PACKAGES = setOf(
            "com.android.systemui",
            "com.google.android.permissioncontroller",
            "android",
        )
    }
}
