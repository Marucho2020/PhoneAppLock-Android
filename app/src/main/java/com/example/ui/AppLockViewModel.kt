package com.example.ui

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ShieldLockApp
import com.example.data.InstalledAppInfo
import com.example.data.LanguageMode
import com.example.data.LockConfig
import com.example.data.LockMode
import com.example.data.PermissionStatus
import com.example.data.PinHasher
import com.example.data.SessionState
import com.example.data.ThemeMode
import com.example.service.ServiceController
import com.example.util.PermissionHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppFilter {
    ALL, LOCKED, UNLOCKED
}

data class MainUiState(
    val isLoaded: Boolean = false,
    val config: LockConfig = LockConfig(),
    val session: SessionState = SessionState(),
    val permissions: PermissionStatus = PermissionStatus(),
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val isLoadingApps: Boolean = true,
    val searchQuery: String = "",
    val selectedFilter: AppFilter = AppFilter.ALL,
    val settingsPackageName: String = "com.android.settings",
)

class AppLockViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as ShieldLockApp
    private val settingsRepo = app.settingsRepository
    private val sessionManager = app.sessionLockManager
    private val appsRepo = app.installedAppsRepository

    private val permissionsFlow = MutableStateFlow(PermissionHelper.checkAll(application))
    private val installedAppsFlow = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val isLoadingAppsFlow = MutableStateFlow(true)
    private val searchQueryFlow = MutableStateFlow("")
    private val selectedFilterFlow = MutableStateFlow(AppFilter.ALL)
    private val settingsPackageName = appsRepo.resolveSystemSettingsPackage()

    private val extrasFlow = combine(
        permissionsFlow,
        installedAppsFlow,
        isLoadingAppsFlow,
        searchQueryFlow,
        selectedFilterFlow,
    ) { perms, apps, loading, query, filter ->
        ExtrasBundle(perms, apps, loading, query, filter)
    }

    val uiState: StateFlow<MainUiState> = combine(
        settingsRepo.configFlow,
        sessionManager.sessionState,
        extrasFlow,
    ) { config, session, extras ->
        MainUiState(
            isLoaded = true,
            config = config,
            session = session,
            permissions = extras.permissions,
            installedApps = extras.apps,
            isLoadingApps = extras.isLoadingApps,
            searchQuery = extras.searchQuery,
            selectedFilter = extras.selectedFilter,
            settingsPackageName = settingsPackageName,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = MainUiState(settingsPackageName = settingsPackageName),
    )

    init {
        loadApps()
    }

    fun loadApps() {
        viewModelScope.launch {
            isLoadingAppsFlow.value = true
            installedAppsFlow.value = appsRepo.loadLaunchableApps()
            isLoadingAppsFlow.value = false
        }
    }

    fun refreshPermissions() {
        val status = PermissionHelper.checkAll(app)
        permissionsFlow.value = status
        viewModelScope.launch {
            val config = settingsRepo.getCurrentConfig()
            ServiceController.syncService(app, config)
        }
    }

    fun completeOnboarding(pin: String, pinLength: Int, enableBiometric: Boolean) {
        viewModelScope.launch {
            settingsRepo.savePin(pin, pinLength)
            settingsRepo.completeOnboarding(enableBiometric)
            sessionManager.onSelfUnlocked(LockMode.SESSION_UNTIL_SCREEN_OFF)
            val updated = settingsRepo.getCurrentConfig()
            ServiceController.syncService(app, updated)
        }
    }

    fun setMasterEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setMasterEnabled(enabled)
            if (!enabled) {
                sessionManager.lockAllNow()
                sessionManager.onSelfUnlocked(settingsRepo.getCurrentConfig().lockMode)
            }
            val updated = settingsRepo.getCurrentConfig()
            ServiceController.syncService(app, updated)
        }
    }

    fun setLockMode(mode: LockMode) {
        viewModelScope.launch {
            settingsRepo.setLockMode(mode)
            sessionManager.onLockModeChanged(mode)
            // Keep ShieldLock itself unlocked while the user is actively interacting inside it
            sessionManager.onSelfUnlocked(mode)
            val updated = settingsRepo.getCurrentConfig()
            ServiceController.syncService(app, updated)
        }
    }

    fun toggleLockedPackage(packageName: String, locked: Boolean) {
        viewModelScope.launch {
            settingsRepo.toggleLockedPackage(packageName, locked)
            val updated = settingsRepo.getCurrentConfig()
            ServiceController.syncService(app, updated)
        }
    }

    fun lockSettingsApp() {
        toggleLockedPackage(settingsPackageName, true)
    }

    fun dismissSettingsTip() {
        viewModelScope.launch {
            settingsRepo.dismissSettingsTip()
        }
    }

    fun lockAllNow() {
        sessionManager.lockAllNow()
        // Keep current ShieldLock screen usable until user leaves/closes app
        sessionManager.lockSelfOnly()
        viewModelScope.launch {
            val updated = settingsRepo.getCurrentConfig()
            ServiceController.syncService(app, updated)
        }
    }

    fun lockSessionFromDashboard() {
        sessionManager.lockAllNow()
        viewModelScope.launch {
            val current = settingsRepo.getCurrentConfig()
            // Keep user inside ShieldLock right after pressing Lock now on Dashboard
            sessionManager.onSelfUnlocked(LockMode.RE_LOCK_ON_EXIT)
            ServiceController.syncService(app, current)
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setBiometricEnabled(enabled)
        }
    }

    fun setSelfGuardEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setSelfGuardEnabled(enabled)
        }
    }

    fun setStartOnBootEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setStartOnBootEnabled(enabled)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsRepo.setThemeMode(mode)
        }
    }

    fun setLanguageMode(mode: LanguageMode) {
        viewModelScope.launch {
            settingsRepo.setLanguageMode(mode)
            applyLocale(mode)
        }
    }

    fun cycleQuickLanguage() {
        val current = uiState.value.config.languageMode
        val next = when (current) {
            LanguageMode.VI -> LanguageMode.EN
            LanguageMode.EN -> LanguageMode.VI
            LanguageMode.SYSTEM -> {
                val sysLang = app.resources.configuration.locales.get(0)?.language ?: "en"
                if (sysLang == "vi") LanguageMode.EN else LanguageMode.VI
            }
        }
        setLanguageMode(next)
    }

    fun updateSearchQuery(query: String) {
        searchQueryFlow.value = query
    }

    fun updateFilter(filter: AppFilter) {
        selectedFilterFlow.value = filter
    }

    fun verifyPin(enteredPin: String): Boolean {
        val cfg = uiState.value.config
        return PinHasher.verifyPin(enteredPin, cfg.pinHash, cfg.pinSalt)
    }

    fun changePin(newPin: String, pinLength: Int) {
        viewModelScope.launch {
            settingsRepo.savePin(newPin, pinLength)
        }
    }

    fun onSelfUnlocked() {
        sessionManager.onSelfUnlocked(uiState.value.config.lockMode)
        viewModelScope.launch {
            ServiceController.syncService(app, settingsRepo.getCurrentConfig())
        }
    }

    fun onSelfPinFailed(): Int = sessionManager.recordFailedPinAttempt()

    fun getRemainingLockoutSeconds(): Int = sessionManager.getRemainingLockoutSeconds()

    fun onMainStopped() {
        // Re-arm self-guard when user leaves ShieldLock so next open requires authentication
        if (uiState.value.config.isSelfGuardEnabled) {
            sessionManager.lockSelfOnly()
        }
    }

    private fun applyLocale(mode: LanguageMode) {
        val localeList = when (mode) {
            LanguageMode.SYSTEM -> LocaleListCompat.getEmptyLocaleList()
            LanguageMode.VI -> LocaleListCompat.forLanguageTags("vi")
            LanguageMode.EN -> LocaleListCompat.forLanguageTags("en")
        }
        AppCompatDelegate.setApplicationLocales(localeList)
    }

    private data class ExtrasBundle(
        val permissions: PermissionStatus,
        val apps: List<InstalledAppInfo>,
        val isLoadingApps: Boolean,
        val searchQuery: String,
        val selectedFilter: AppFilter,
    )
}
