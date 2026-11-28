package com.adeelit.pdf.core.common

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockStateMachineTest {

    private class AppLockStateMachine {
        private var _isLocked: Boolean = false
        val isLocked: Boolean get() = _isLocked

        fun onLockTriggered() {
            _isLocked = true
        }

        fun onAuthenticationSucceeded() {
            _isLocked = false
        }

        fun onAuthenticationCancelledOrFailed() {
            _isLocked = true
        }

        fun checkBackgroundTimeout(backgroundTimestamp: Long, appLockEnabled: Boolean, currentTime: Long) {
            if (appLockEnabled && backgroundTimestamp > 0 && (currentTime - backgroundTimestamp) >= 60_000) {
                _isLocked = true
            }
        }
    }

    @Test
    fun initialState_isUnlocked() {
        val stateMachine = AppLockStateMachine()
        assertFalse(stateMachine.isLocked)
    }

    @Test
    fun triggerLock_isLocked() {
        val stateMachine = AppLockStateMachine()
        stateMachine.onLockTriggered()
        assertTrue(stateMachine.isLocked)
    }

    @Test
    fun authSuccess_unlocksApp() {
        val stateMachine = AppLockStateMachine()
        stateMachine.onLockTriggered()
        assertTrue(stateMachine.isLocked)

        stateMachine.onAuthenticationSucceeded()
        assertFalse(stateMachine.isLocked)
    }

    @Test
    fun authCancelled_remainsLocked() {
        val stateMachine = AppLockStateMachine()
        stateMachine.onLockTriggered()
        assertTrue(stateMachine.isLocked)

        stateMachine.onAuthenticationCancelledOrFailed()
        assertTrue(stateMachine.isLocked)
    }

    @Test
    fun backgroundOver60s_triggersLock() {
        val stateMachine = AppLockStateMachine()
        val bgTime = 1_000_000L
        val currentTime = bgTime + 65_000L // 65 seconds later

        stateMachine.checkBackgroundTimeout(bgTime, appLockEnabled = true, currentTime = currentTime)
        assertTrue(stateMachine.isLocked)
    }

    @Test
    fun backgroundUnder60s_doesNotTriggerLock() {
        val stateMachine = AppLockStateMachine()
        val bgTime = 1_000_000L
        val currentTime = bgTime + 30_000L // 30 seconds later

        stateMachine.checkBackgroundTimeout(bgTime, appLockEnabled = true, currentTime = currentTime)
        assertFalse(stateMachine.isLocked)
    }
}
