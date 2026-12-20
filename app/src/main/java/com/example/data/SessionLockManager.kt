package com.example.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Coordinates in-memory unlock sessions across the main UI, lock screen overlay,
 * and background monitor service.
 *
 * - Mode 1 ([LockMode.SESSION_UNTIL_SCREEN_OFF]): Unlocking any single locked app
 *   unlocks ALL protected apps until the screen turns off or the user taps "Lock now".
 * - Mode 2 ([LockMode.RE_LOCK_ON_EXIT]): Only the single authenticated app remains
 *   unlocked while it stays in the foreground; exiting it re-locks immediately.
 */
class SessionLockManager(
    private val clockMs: () -> Long = { System.currentTimeMillis() },
) {
    private val _sessionState = MutableStateFlow(SessionState())
    val sessionState: StateFlow<SessionState> = _sessionState.asStateFlow()

    fun shouldLockApp(packageName: String, config: LockConfig): Boolean {
        if (!config.isMasterEnabled) return false
        if (!config.hasPinSet) return false
        if (packageName !in config.lockedPackages) return false

        val state = _sessionState.value
        return when (config.lockMode) {
            LockMode.SESSION_UNTIL_SCREEN_OFF -> !state.isSessionUnlocked
            LockMode.RE_LOCK_ON_EXIT -> state.temporarilyUnlockedPackage != packageName
        }
    }

    fun onAppUnlocked(packageName: String, lockMode: LockMode) {
        val now = clockMs()
        _sessionState.update { state ->
            when (lockMode) {
                LockMode.SESSION_UNTIL_SCREEN_OFF -> state.copy(
                    isSessionUnlocked = true,
                    temporarilyUnlockedPackage = packageName,
                    isSelfUnlocked = true,
                    failedAttempts = 0,
                    lockoutUntilEpochMs = 0L,
                    lastUnlockedEpochMs = now,
                )

                LockMode.RE_LOCK_ON_EXIT -> state.copy(
                    isSessionUnlocked = false,
                    temporarilyUnlockedPackage = packageName,
                    failedAttempts = 0,
                    lockoutUntilEpochMs = 0L,
                    lastUnlockedEpochMs = now,
                )
            }
        }
    }

    fun onSelfUnlocked(lockMode: LockMode) {
        val now = clockMs()
        _sessionState.update { state ->
            state.copy(
                isSelfUnlocked = true,
                isSessionUnlocked = if (lockMode == LockMode.SESSION_UNTIL_SCREEN_OFF) {
                    true
                } else {
                    state.isSessionUnlocked
                },
                failedAttempts = 0,
                lockoutUntilEpochMs = 0L,
                lastUnlockedEpochMs = now,
            )
        }
    }

    fun onForegroundAppChanged(foregroundPackage: String, ownPackageName: String, lockMode: LockMode) {
        if (foregroundPackage == ownPackageName) return
        if (lockMode == LockMode.RE_LOCK_ON_EXIT) {
            val unlocked = _sessionState.value.temporarilyUnlockedPackage
            if (unlocked != null && unlocked != foregroundPackage) {
                _sessionState.update { it.copy(temporarilyUnlockedPackage = null) }
            }
        }
    }

    fun onLockModeChanged(newMode: LockMode) {
        // Switching lock modes resets session state safely so expectations are always clear.
        lockAllNow()
    }

    fun lockAllNow() {
        _sessionState.update {
            it.copy(
                isSessionUnlocked = false,
                temporarilyUnlockedPackage = null,
                isSelfUnlocked = false,
            )
        }
    }

    fun lockSelfOnly() {
        _sessionState.update { it.copy(isSelfUnlocked = false) }
    }

    fun recordFailedPinAttempt(): Int {
        var newAttempts = 0
        val now = clockMs()
        _sessionState.update { state ->
            newAttempts = state.failedAttempts + 1
            val lockoutUntil = if (newAttempts >= MAX_ATTEMPTS) {
                now + LOCKOUT_DURATION_MS
            } else {
                state.lockoutUntilEpochMs
            }
            state.copy(
                failedAttempts = newAttempts,
                lockoutUntilEpochMs = lockoutUntil,
            )
        }
        return newAttempts
    }

    fun resetFailedAttempts() {
        _sessionState.update {
            it.copy(failedAttempts = 0, lockoutUntilEpochMs = 0L)
        }
    }

    fun getRemainingLockoutSeconds(): Int {
        val remainingMs = _sessionState.value.lockoutUntilEpochMs - clockMs()
        if (remainingMs <= 0L) return 0
        return ((remainingMs + 999L) / 1000L).toInt()
    }

    companion object {
        const val MAX_ATTEMPTS = 5
        const val LOCKOUT_DURATION_MS = 30_000L
    }
}
