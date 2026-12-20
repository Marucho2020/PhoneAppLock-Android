package com.example

import com.example.data.LockConfig
import com.example.data.LockMode
import com.example.data.PinHasher
import com.example.data.SessionLockManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShieldLockCoreTest {

    @Test
    fun pinHasher_verifiesCorrectPinAndRejectsWrongPin() {
        val salt = PinHasher.generateSaltHex()
        val hash = PinHasher.hashPin("2580", salt)

        assertTrue(PinHasher.verifyPin("2580", hash, salt))
        assertFalse(PinHasher.verifyPin("2581", hash, salt))
        assertFalse(PinHasher.verifyPin("", hash, salt))
        assertNotEquals(hash, PinHasher.hashPin("2580", PinHasher.generateSaltHex()))
    }

    @Test
    fun sessionUnlockMode_unlocksAllAppsUntilLockAllNow() {
        val manager = SessionLockManager()
        val config = LockConfig(
            isOnboardingCompleted = true,
            isMasterEnabled = true,
            lockMode = LockMode.SESSION_UNTIL_SCREEN_OFF,
            lockedPackages = setOf("com.work.chat", "com.work.mail"),
            pinHash = "abc",
            pinSalt = "def",
        )

        assertTrue(manager.shouldLockApp("com.work.chat", config))
        assertTrue(manager.shouldLockApp("com.work.mail", config))
        assertFalse(manager.shouldLockApp("com.game.kids", config))

        manager.onAppUnlocked("com.work.chat", LockMode.SESSION_UNTIL_SCREEN_OFF)
        assertFalse(manager.shouldLockApp("com.work.chat", config))
        assertFalse(manager.shouldLockApp("com.work.mail", config))

        // Screen off -> lockAllNow()
        manager.lockAllNow()
        assertTrue(manager.shouldLockApp("com.work.chat", config))
        assertTrue(manager.shouldLockApp("com.work.mail", config))
    }

    @Test
    fun instantRelockMode_locksImmediatelyOnExit() {
        val manager = SessionLockManager()
        val config = LockConfig(
            isOnboardingCompleted = true,
            isMasterEnabled = true,
            lockMode = LockMode.RE_LOCK_ON_EXIT,
            lockedPackages = setOf("com.work.chat", "com.work.mail"),
            pinHash = "abc",
            pinSalt = "def",
        )

        manager.onAppUnlocked("com.work.chat", LockMode.RE_LOCK_ON_EXIT)
        assertFalse(manager.shouldLockApp("com.work.chat", config))
        assertTrue(manager.shouldLockApp("com.work.mail", config))

        // Switching to Home or another app re-locks chat immediately
        manager.onForegroundAppChanged("com.android.launcher", "com.example", LockMode.RE_LOCK_ON_EXIT)
        assertTrue(manager.shouldLockApp("com.work.chat", config))
    }

    @Test
    fun failedPinAttempts_trigger30SecondLockout() {
        var now = 100_000L
        val manager = SessionLockManager(clockMs = { now })

        repeat(4) {
            manager.recordFailedPinAttempt()
            assertEquals(0, manager.getRemainingLockoutSeconds())
        }
        manager.recordFailedPinAttempt()
        assertEquals(30, manager.getRemainingLockoutSeconds())

        now += 10_000L
        assertEquals(20, manager.getRemainingLockoutSeconds())

        now += 25_000L
        assertEquals(0, manager.getRemainingLockoutSeconds())
    }
}
