package it.sparetimedevlabs.myschooldiary.security

enum class AndroidAuthenticatorMode {
    BIOMETRIC_OR_CREDENTIAL_API30,
    BIOMETRIC_STRONG_API26_29,
    DEVICE_PIN_LEGACY_API26_29,
    NOT_AVAILABLE,
}

object AndroidAuthenticatorSelection {

    fun selectMode(
        apiLevel: Int,
        canAuthenticateBiometricStrong: Boolean,
        isDeviceSecure: Boolean,
    ): AndroidAuthenticatorMode {
        if (!isDeviceSecure) {
            return AndroidAuthenticatorMode.NOT_AVAILABLE
        }

        return if (apiLevel >= 30) {
            AndroidAuthenticatorMode.BIOMETRIC_OR_CREDENTIAL_API30
        } else {
            if (canAuthenticateBiometricStrong) {
                AndroidAuthenticatorMode.BIOMETRIC_STRONG_API26_29
            } else {
                AndroidAuthenticatorMode.DEVICE_PIN_LEGACY_API26_29
            }
        }
    }
}
