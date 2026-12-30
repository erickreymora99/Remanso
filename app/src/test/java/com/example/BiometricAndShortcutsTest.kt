package com.example

import com.example.data.RemansoSettings
import com.example.security.BiometricHelper
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BiometricAndShortcutsTest {

    @Test
    fun shouldAutoPromptBiometric_requiresAllFourConditions() {
        assertTrue(
            BiometricHelper.shouldAutoPromptBiometric(
                isLocked = true,
                isPinEnabled = true,
                biometricEnabled = true,
                canAuthenticate = true
            )
        )
        assertFalse(
            BiometricHelper.shouldAutoPromptBiometric(
                isLocked = false,
                isPinEnabled = true,
                biometricEnabled = true,
                canAuthenticate = true
            )
        )
        assertFalse(
            BiometricHelper.shouldAutoPromptBiometric(
                isLocked = true,
                isPinEnabled = false,
                biometricEnabled = true,
                canAuthenticate = true
            )
        )
        assertFalse(
            BiometricHelper.shouldAutoPromptBiometric(
                isLocked = true,
                isPinEnabled = true,
                biometricEnabled = false,
                canAuthenticate = true
            )
        )
        assertFalse(
            BiometricHelper.shouldAutoPromptBiometric(
                isLocked = true,
                isPinEnabled = true,
                biometricEnabled = true,
                canAuthenticate = false
            )
        )
    }

    @Test
    fun remansoSettings_defaultsBiometricEnabledTrue() {
        val defaults = RemansoSettings()
        assertTrue(defaults.biometricEnabled)
        assertFalse(defaults.isPinEnabled)
    }
}
