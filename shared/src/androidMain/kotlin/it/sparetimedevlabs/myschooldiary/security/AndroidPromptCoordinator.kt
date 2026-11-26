package it.sparetimedevlabs.myschooldiary.security

import androidx.biometric.BiometricPrompt
import javax.crypto.Cipher

sealed interface AndroidPromptResult {
    data class Success(val cipher: Cipher?) : AndroidPromptResult
    data object Cancelled : AndroidPromptResult
    data object LockedOut : AndroidPromptResult
    data object NotAvailable : AndroidPromptResult
    data object KeyInvalidated : AndroidPromptResult
    data class Failure(val code: Int, val message: String) : AndroidPromptResult
}

fun mapBiometricErrorCodeToOutcome(errorCode: Int): AuthOutcome<Nothing> {
    return when (errorCode) {
        BiometricPrompt.ERROR_USER_CANCELED,
        BiometricPrompt.ERROR_NEGATIVE_BUTTON,
        BiometricPrompt.ERROR_CANCELED -> AuthOutcome.Cancelled

        BiometricPrompt.ERROR_LOCKOUT,
        BiometricPrompt.ERROR_LOCKOUT_PERMANENT -> AuthOutcome.LockedOut

        BiometricPrompt.ERROR_NO_BIOMETRICS,
        BiometricPrompt.ERROR_HW_NOT_PRESENT,
        BiometricPrompt.ERROR_HW_UNAVAILABLE -> AuthOutcome.NotAvailable

        else -> AuthOutcome.Cancelled
    }
}

interface AndroidPromptCoordinator {
    suspend fun authenticateWithCrypto(cipher: Cipher): AndroidPromptResult
    suspend fun authenticateWithLegacyPin(): AndroidPromptResult
}
