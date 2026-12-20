package com.example.data

enum class LockMode(val storageKey: String) {
    SESSION_UNTIL_SCREEN_OFF("session"),
    RE_LOCK_ON_EXIT("instant");

    companion object {
        fun fromKey(key: String?): LockMode =
            entries.firstOrNull { it.storageKey == key } ?: SESSION_UNTIL_SCREEN_OFF
    }
}

enum class ThemeMode(val storageKey: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.storageKey == key } ?: SYSTEM
    }
}

enum class LanguageMode(val storageKey: String) {
    SYSTEM("system"),
    VI("vi"),
    EN("en");

    companion object {
        fun fromKey(key: String?): LanguageMode =
            entries.firstOrNull { it.storageKey == key } ?: SYSTEM
    }
}

data class LockConfig(
    val isOnboardingCompleted: Boolean = false,
    val isMasterEnabled: Boolean = true,
    val lockMode: LockMode = LockMode.SESSION_UNTIL_SCREEN_OFF,
    val lockedPackages: Set<String> = emptySet(),
    val pinHash: String = "",
    val pinSalt: String = "",
    val pinLength: Int = 4,
    val isBiometricEnabled: Boolean = true,
    val isSelfGuardEnabled: Boolean = true,
    val isStartOnBootEnabled: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val languageMode: LanguageMode = LanguageMode.SYSTEM,
    val isSettingsTipDismissed: Boolean = false,
) {
    val hasPinSet: Boolean get() = pinHash.isNotBlank() && pinSalt.isNotBlank()
}

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val isSystemApp: Boolean,
    val isSettingsApp: Boolean = false,
)

data class PermissionStatus(
    val hasUsageAccess: Boolean = false,
    val hasOverlayPermission: Boolean = false,
    val hasNotificationPermission: Boolean = true,
    val isIgnoringBatteryOptimizations: Boolean = false,
    val isBiometricAvailable: Boolean = false,
) {
    val hasCorePermissions: Boolean
        get() = hasUsageAccess && hasOverlayPermission

    val allRecommendedReady: Boolean
        get() = hasUsageAccess && hasOverlayPermission && hasNotificationPermission && isIgnoringBatteryOptimizations
}

data class SessionState(
    val isSessionUnlocked: Boolean = false,
    val temporarilyUnlockedPackage: String? = null,
    val isSelfUnlocked: Boolean = false,
    val failedAttempts: Int = 0,
    val lockoutUntilEpochMs: Long = 0L,
    val lastUnlockedEpochMs: Long = 0L,
)
