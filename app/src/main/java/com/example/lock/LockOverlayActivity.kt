package com.example.lock

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.example.R
import com.example.ShieldLockApp
import com.example.data.LockConfig
import com.example.data.PinHasher
import com.example.data.ThemeMode
import com.example.service.ServiceController
import com.example.ui.screens.LockScreenContent
import com.example.ui.theme.ShieldLockTheme
import com.example.util.BiometricHelper
import com.example.util.PermissionHelper
import kotlinx.coroutines.launch

class LockOverlayActivity : AppCompatActivity() {

    private lateinit var app: ShieldLockApp
    private var targetPackage by mutableStateOf("")
    private var targetLabel by mutableStateOf("")
    private var configState by mutableStateOf(LockConfig())
    private var biometricPromptedForPackage: String? = null
    private var activeBiometricCancel: (() -> Unit)? = null
    private var unlocked = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Prevent screenshots/recents preview from leaking lock screen details
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()

        app = application as ShieldLockApp
        readIntent(intent)

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    PermissionHelper.goHome(this@LockOverlayActivity)
                    finish()
                }
            },
        )

        lifecycleScope.launch {
            app.settingsRepository.configFlow.collect { cfg ->
                configState = cfg
                maybeTriggerBiometric()
            }
        }

        setContent {
            val isDark = when (configState.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val bioAvailable = configState.isBiometricEnabled && PermissionHelper.isBiometricAvailable(this)

            ShieldLockTheme(darkTheme = isDark) {
                LockScreenContent(
                    isSelfGuard = false,
                    appLabel = targetLabel.ifBlank { getString(R.string.app_name) },
                    targetPackage = targetPackage.ifBlank { null },
                    lockMode = configState.lockMode,
                    pinLength = configState.pinLength,
                    showBiometricButton = bioAvailable,
                    verifyPin = { enteredPin ->
                        PinHasher.verifyPin(
                            pin = enteredPin,
                            storedHashHex = configState.pinHash,
                            saltHex = configState.pinSalt,
                        )
                    },
                    getRemainingLockoutSeconds = {
                        app.sessionLockManager.getRemainingLockoutSeconds()
                    },
                    onUnlockSuccess = { handleUnlockSuccess() },
                    onPinFailed = { app.sessionLockManager.recordFailedPinAttempt() },
                    onBiometricClick = { launchBiometricPrompt() },
                    onBackToHome = {
                        PermissionHelper.goHome(this)
                        finish()
                    },
                )
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            maybeTriggerBiometric()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        cancelActiveBiometric()
        unlocked = false
        readIntent(intent)
        biometricPromptedForPackage = null
        maybeTriggerBiometric()
    }

    override fun onStop() {
        super.onStop()
        cancelActiveBiometric()
    }

    override fun onDestroy() {
        cancelActiveBiometric()
        super.onDestroy()
    }

    private fun readIntent(intent: Intent?) {
        val pkg = intent?.getStringExtra(EXTRA_TARGET_PACKAGE).orEmpty()
        targetPackage = pkg
        targetLabel = if (pkg.isNotBlank()) app.installedAppsRepository.loadAppLabel(pkg) else ""
    }

    private fun maybeTriggerBiometric() {
        if (unlocked || isFinishing || isDestroyed || !hasWindowFocus()) return
        val pkg = targetPackage
        if (pkg.isBlank() || biometricPromptedForPackage == pkg) return
        if (!configState.hasPinSet || !configState.isBiometricEnabled) return
        if (app.sessionLockManager.getRemainingLockoutSeconds() > 0) return
        if (!PermissionHelper.isBiometricAvailable(this)) return

        biometricPromptedForPackage = pkg
        window.decorView.post {
            if (!unlocked && !isFinishing && !isDestroyed && hasWindowFocus()) {
                launchBiometricPrompt()
            }
        }
    }

    private fun launchBiometricPrompt() {
        if (unlocked || isFinishing || isDestroyed) return
        cancelActiveBiometric()
        val label = targetLabel.ifBlank { getString(R.string.app_name) }
        activeBiometricCancel = BiometricHelper.showPrompt(
            activity = this,
            title = getString(R.string.lock_biometric_title, label),
            subtitle = getString(R.string.lock_biometric_subtitle),
            negativeButtonText = getString(R.string.lock_biometric_negative),
            onSuccess = {
                activeBiometricCancel = null
                handleUnlockSuccess()
            },
            onFallbackToPin = {
                activeBiometricCancel = null
            },
        )
    }

    private fun cancelActiveBiometric() {
        activeBiometricCancel?.invoke()
        activeBiometricCancel = null
    }

    private fun handleUnlockSuccess() {
        if (unlocked) return
        unlocked = true
        cancelActiveBiometric()
        app.sessionLockManager.onAppUnlocked(targetPackage, configState.lockMode)
        ServiceController.startOrRefresh(this)
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }

    companion object {
        const val EXTRA_TARGET_PACKAGE = "extra_target_package"
    }
}
