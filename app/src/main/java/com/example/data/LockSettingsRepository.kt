package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.shieldLockDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "shield_lock_settings",
)

class LockSettingsRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val MASTER_ENABLED = booleanPreferencesKey("master_enabled")
        val LOCK_MODE = stringPreferencesKey("lock_mode")
        val LOCKED_PACKAGES = stringSetPreferencesKey("locked_packages")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val PIN_LENGTH = intPreferencesKey("pin_length")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val SELF_GUARD_ENABLED = booleanPreferencesKey("self_guard_enabled")
        val START_ON_BOOT_ENABLED = booleanPreferencesKey("start_on_boot_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE_MODE = stringPreferencesKey("language_mode")
        val SETTINGS_TIP_DISMISSED = booleanPreferencesKey("settings_tip_dismissed")
    }

    val configFlow: Flow<LockConfig> = context.shieldLockDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            LockConfig(
                isOnboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                isMasterEnabled = prefs[Keys.MASTER_ENABLED] ?: true,
                lockMode = LockMode.fromKey(prefs[Keys.LOCK_MODE]),
                lockedPackages = prefs[Keys.LOCKED_PACKAGES] ?: emptySet(),
                pinHash = prefs[Keys.PIN_HASH] ?: "",
                pinSalt = prefs[Keys.PIN_SALT] ?: "",
                pinLength = (prefs[Keys.PIN_LENGTH] ?: 4).let { if (it == 6) 6 else 4 },
                isBiometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: true,
                isSelfGuardEnabled = prefs[Keys.SELF_GUARD_ENABLED] ?: true,
                isStartOnBootEnabled = prefs[Keys.START_ON_BOOT_ENABLED] ?: true,
                themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
                languageMode = LanguageMode.fromKey(prefs[Keys.LANGUAGE_MODE]),
                isSettingsTipDismissed = prefs[Keys.SETTINGS_TIP_DISMISSED] ?: false,
            )
        }

    suspend fun getCurrentConfig(): LockConfig = configFlow.first()

    suspend fun savePin(pin: String, pinLength: Int) {
        val salt = PinHasher.generateSaltHex()
        val hash = PinHasher.hashPin(pin, salt)
        context.shieldLockDataStore.edit { prefs ->
            prefs[Keys.PIN_SALT] = salt
            prefs[Keys.PIN_HASH] = hash
            prefs[Keys.PIN_LENGTH] = if (pinLength == 6) 6 else 4
        }
    }

    suspend fun completeOnboarding(biometricEnabled: Boolean) {
        context.shieldLockDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = true
            prefs[Keys.BIOMETRIC_ENABLED] = biometricEnabled
            prefs[Keys.MASTER_ENABLED] = true
            prefs[Keys.SELF_GUARD_ENABLED] = true
        }
    }

    suspend fun setMasterEnabled(enabled: Boolean) {
        context.shieldLockDataStore.edit { prefs ->
            prefs[Keys.MASTER_ENABLED] = enabled
        }
    }

    suspend fun setLockMode(mode: LockMode) {
        context.shieldLockDataStore.edit { prefs ->
            prefs[Keys.LOCK_MODE] = mode.storageKey
        }
    }

    suspend fun toggleLockedPackage(packageName: String, locked: Boolean) {
        context.shieldLockDataStore.edit { prefs ->
            val current = (prefs[Keys.LOCKED_PACKAGES] ?: emptySet()).toMutableSet()
            if (locked) {
                current.add(packageName)
            } else {
                current.remove(packageName)
            }
            prefs[Keys.LOCKED_PACKAGES] = current
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.shieldLockDataStore.edit { prefs ->
            prefs[Keys.BIOMETRIC_ENABLED] = enabled
        }
    }

    suspend fun setSelfGuardEnabled(enabled: Boolean) {
        context.shieldLockDataStore.edit { prefs ->
            prefs[Keys.SELF_GUARD_ENABLED] = enabled
        }
    }

    suspend fun setStartOnBootEnabled(enabled: Boolean) {
        context.shieldLockDataStore.edit { prefs ->
            prefs[Keys.START_ON_BOOT_ENABLED] = enabled
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.shieldLockDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.storageKey
        }
    }

    suspend fun setLanguageMode(mode: LanguageMode) {
        context.shieldLockDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE_MODE] = mode.storageKey
        }
    }

    suspend fun dismissSettingsTip() {
        context.shieldLockDataStore.edit { prefs ->
            prefs[Keys.SETTINGS_TIP_DISMISSED] = true
        }
    }
}
