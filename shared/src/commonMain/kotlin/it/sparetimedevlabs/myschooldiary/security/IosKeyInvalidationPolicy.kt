package it.sparetimedevlabs.myschooldiary.security

enum class InvalidationAction {
    PROCEED,
    KEEP_ITEM,
    DELETE_ITEM,
    ABORT,
}

data class PolicyDecision(
    val action: InvalidationAction,
    val outcome: AuthOutcome<Nothing>? = null,
)

object IosKeyInvalidationPolicy {

    // Common OSStatus and LAError constants for cross-platform policy evaluation
    const val ERR_SEC_SUCCESS = 0
    const val ERR_SEC_USER_CANCEL = -128
    const val ERR_SEC_AUTH_FAILED = -25293
    const val ERR_SEC_ITEM_NOT_FOUND = -25300

    const val LA_ERROR_USER_CANCEL = -2
    const val LA_ERROR_SYSTEM_CANCEL = -4
    const val LA_ERROR_PASSCODE_NOT_SET = -5
    const val LA_ERROR_BIOMETRY_NOT_ENROLLED = -7
    const val LA_ERROR_BIOMETRY_LOCKOUT = -8
    const val LA_ERROR_APP_CANCEL = -9

    const val MODE_BIOMETRY = "BIOMETRY"
    const val MODE_PASSCODE_ONLY = "PASSCODE_ONLY"

    fun evaluatePreUnlock(
        enrolledQuickUnlock: Boolean,
        enrolledMode: String?,
        enrolledDomainState: String?,
        isPasscodeSet: Boolean,
        isBiometryEnrolled: Boolean,
        currentDomainState: String?,
    ): PolicyDecision {
        if (!isPasscodeSet) {
            return if (enrolledQuickUnlock) {
                // Passcode was removed after enrollment -> key is invalidated
                PolicyDecision(InvalidationAction.DELETE_ITEM, AuthOutcome.KeyInvalidated)
            } else {
                PolicyDecision(InvalidationAction.ABORT, AuthOutcome.NotAvailable)
            }
        }

        if (enrolledQuickUnlock && enrolledMode == MODE_BIOMETRY) {
            if (!isBiometryEnrolled) {
                // Biometrics were removed -> key invalidated
                return PolicyDecision(InvalidationAction.DELETE_ITEM, AuthOutcome.KeyInvalidated)
            }
            if (enrolledDomainState != null && currentDomainState != enrolledDomainState) {
                // Biometric domain state drifted (fingerprint/face added or changed) -> key invalidated
                return PolicyDecision(InvalidationAction.DELETE_ITEM, AuthOutcome.KeyInvalidated)
            }
        }

        return PolicyDecision(InvalidationAction.PROCEED)
    }

    fun evaluatePostQuery(
        status: Int,
        enrolledQuickUnlock: Boolean,
        isBiometryLockout: Boolean = false,
    ): PolicyDecision {
        return when (status) {
            ERR_SEC_SUCCESS -> {
                PolicyDecision(InvalidationAction.PROCEED)
            }

            ERR_SEC_USER_CANCEL,
            LA_ERROR_USER_CANCEL,
            LA_ERROR_SYSTEM_CANCEL,
            LA_ERROR_APP_CANCEL -> {
                // User or system cancelled: preserve stored item
                PolicyDecision(InvalidationAction.KEEP_ITEM, AuthOutcome.Cancelled)
            }

            ERR_SEC_ITEM_NOT_FOUND -> {
                if (enrolledQuickUnlock) {
                    // Item was expected but not found in Keychain -> key invalidated
                    PolicyDecision(InvalidationAction.DELETE_ITEM, AuthOutcome.KeyInvalidated)
                } else {
                    PolicyDecision(InvalidationAction.ABORT, AuthOutcome.NotAvailable)
                }
            }

            LA_ERROR_BIOMETRY_LOCKOUT -> {
                // Biometric lockout: preserve item
                PolicyDecision(InvalidationAction.KEEP_ITEM, AuthOutcome.LockedOut)
            }

            ERR_SEC_AUTH_FAILED -> {
                if (isBiometryLockout) {
                    PolicyDecision(InvalidationAction.KEEP_ITEM, AuthOutcome.LockedOut)
                } else {
                    // Transient auth failure: MUST NEVER delete item
                    PolicyDecision(InvalidationAction.KEEP_ITEM, AuthOutcome.Cancelled)
                }
            }

            LA_ERROR_PASSCODE_NOT_SET -> {
                if (enrolledQuickUnlock) {
                    PolicyDecision(InvalidationAction.DELETE_ITEM, AuthOutcome.KeyInvalidated)
                } else {
                    PolicyDecision(InvalidationAction.ABORT, AuthOutcome.NotAvailable)
                }
            }

            else -> {
                PolicyDecision(InvalidationAction.KEEP_ITEM, AuthOutcome.Cancelled)
            }
        }
    }
}
