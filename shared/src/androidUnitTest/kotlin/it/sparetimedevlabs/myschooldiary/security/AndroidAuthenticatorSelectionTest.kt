package it.sparetimedevlabs.myschooldiary.security

import org.junit.Assert.assertEquals
import org.junit.Test

class AndroidAuthenticatorSelectionTest {

    @Test
    fun returnsNotAvailableWhenDeviceIsNotSecureAcrossAllApiLevels() {
        assertEquals(
            AndroidAuthenticatorMode.NOT_AVAILABLE,
            AndroidAuthenticatorSelection.selectMode(
                apiLevel = 34,
                canAuthenticateBiometricStrong = true,
                isDeviceSecure = false
            )
        )
        assertEquals(
            AndroidAuthenticatorMode.NOT_AVAILABLE,
            AndroidAuthenticatorSelection.selectMode(
                apiLevel = 28,
                canAuthenticateBiometricStrong = true,
                isDeviceSecure = false
            )
        )
        assertEquals(
            AndroidAuthenticatorMode.NOT_AVAILABLE,
            AndroidAuthenticatorSelection.selectMode(
                apiLevel = 26,
                canAuthenticateBiometricStrong = false,
                isDeviceSecure = false
            )
        )
    }

    @Test
    fun selectsBiometricOrCredentialOnApi30PlusWhenDeviceIsSecure() {
        val resultApi30 = AndroidAuthenticatorSelection.selectMode(
            apiLevel = 30,
            canAuthenticateBiometricStrong = false,
            isDeviceSecure = true
        )
        assertEquals(AndroidAuthenticatorMode.BIOMETRIC_OR_CREDENTIAL_API30, resultApi30)

        val resultApi34 = AndroidAuthenticatorSelection.selectMode(
            apiLevel = 34,
            canAuthenticateBiometricStrong = true,
            isDeviceSecure = true
        )
        assertEquals(AndroidAuthenticatorMode.BIOMETRIC_OR_CREDENTIAL_API30, resultApi34)
    }

    @Test
    fun selectsBiometricStrongOnApi26To29WhenBiometricsEnrolled() {
        val resultApi29 = AndroidAuthenticatorSelection.selectMode(
            apiLevel = 29,
            canAuthenticateBiometricStrong = true,
            isDeviceSecure = true
        )
        assertEquals(AndroidAuthenticatorMode.BIOMETRIC_STRONG_API26_29, resultApi29)

        val resultApi26 = AndroidAuthenticatorSelection.selectMode(
            apiLevel = 26,
            canAuthenticateBiometricStrong = true,
            isDeviceSecure = true
        )
        assertEquals(AndroidAuthenticatorMode.BIOMETRIC_STRONG_API26_29, resultApi26)
    }

    @Test
    fun selectsDevicePinLegacyOnApi26To29WhenDeviceIsSecureWithoutBiometrics() {
        val resultApi28 = AndroidAuthenticatorSelection.selectMode(
            apiLevel = 28,
            canAuthenticateBiometricStrong = false,
            isDeviceSecure = true
        )
        assertEquals(AndroidAuthenticatorMode.DEVICE_PIN_LEGACY_API26_29, resultApi28)

        val resultApi26 = AndroidAuthenticatorSelection.selectMode(
            apiLevel = 26,
            canAuthenticateBiometricStrong = false,
            isDeviceSecure = true
        )
        assertEquals(AndroidAuthenticatorMode.DEVICE_PIN_LEGACY_API26_29, resultApi26)
    }
}
