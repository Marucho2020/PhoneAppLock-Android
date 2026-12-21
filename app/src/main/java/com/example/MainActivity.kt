package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ThemeMode
import com.example.ui.AppLockViewModel
import com.example.ui.screens.ShieldLockRoot
import com.example.ui.theme.ShieldLockTheme
import com.example.util.BiometricHelper

class MainActivity : AppCompatActivity() {

    private val viewModel: AppLockViewModel by viewModels()
    private var activeBiometricCancel: (() -> Unit)? = null
    private var resumeEpoch by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val isWindowFocused = LocalWindowInfo.current.isWindowFocused
            val isDark = when (uiState.config.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            var autoPromptedEpoch by remember { mutableIntStateOf(-1) }

            val needsSelfAuth = uiState.isLoaded &&
                uiState.config.isOnboardingCompleted &&
                uiState.config.hasPinSet &&
                uiState.config.isSelfGuardEnabled &&
                !uiState.session.isSelfUnlocked

            LaunchedEffect(needsSelfAuth, isWindowFocused, resumeEpoch) {
                if (needsSelfAuth &&
                    isWindowFocused &&
                    autoPromptedEpoch != resumeEpoch &&
                    uiState.config.isBiometricEnabled &&
                    uiState.permissions.isBiometricAvailable &&
                    viewModel.getRemainingLockoutSeconds() == 0
                ) {
                    autoPromptedEpoch = resumeEpoch
                    triggerSelfBiometric()
                } else if (!needsSelfAuth) {
                    autoPromptedEpoch = -1
                }
            }

            ShieldLockTheme(darkTheme = isDark) {
                ShieldLockRoot(
                    uiState = uiState,
                    viewModel = viewModel,
                    onBiometricUnlockSelf = { triggerSelfBiometric() },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        resumeEpoch++
        viewModel.refreshPermissions()
    }

    override fun onStop() {
        super.onStop()
        cancelActiveBiometric()
        viewModel.onMainStopped()
    }

    override fun onDestroy() {
        cancelActiveBiometric()
        super.onDestroy()
    }

    private fun triggerSelfBiometric() {
        cancelActiveBiometric()
        activeBiometricCancel = BiometricHelper.showPrompt(
            activity = this,
            title = getString(R.string.lock_biometric_title, getString(R.string.app_name)),
            subtitle = getString(R.string.lock_biometric_subtitle),
            negativeButtonText = getString(R.string.lock_biometric_negative),
            onSuccess = {
                activeBiometricCancel = null
                viewModel.onSelfUnlocked()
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
}
