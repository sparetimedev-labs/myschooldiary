package it.sparetimedevlabs.myschooldiary.security

import kotlin.test.Test
import kotlin.test.assertEquals

class IosKeyInvalidationPolicyTest {

    @Test
    fun preUnlockAbortsWithNotAvailableWhenPasscodeNotSetBeforeEnrollment() {
        val decision = IosKeyInvalidationPolicy.evaluatePreUnlock(
            enrolledQuickUnlock = false,
            enrolledMode = null,
            enrolledDomainState = null,
            isPasscodeSet = false,
            isBiometryEnrolled = false,
            currentDomainState = null,
        )

        assertEquals(InvalidationAction.ABORT, decision.action)
        assertEquals(AuthOutcome.NotAvailable, decision.outcome)
    }

    @Test
    fun preUnlockDeletesItemWithKeyInvalidatedWhenPasscodeRemovedAfterEnrollment() {
        val decision = IosKeyInvalidationPolicy.evaluatePreUnlock(
            enrolledQuickUnlock = true,
            enrolledMode = IosKeyInvalidationPolicy.MODE_BIOMETRY,
            enrolledDomainState = "saved_domain_state",
            isPasscodeSet = false,
            isBiometryEnrolled = true,
            currentDomainState = "saved_domain_state",
        )

        assertEquals(InvalidationAction.DELETE_ITEM, decision.action)
        assertEquals(AuthOutcome.KeyInvalidated, decision.outcome)
    }

    @Test
    fun preUnlockDeletesItemWhenBiometricsUnenrolledInBiometryMode() {
        val decision = IosKeyInvalidationPolicy.evaluatePreUnlock(
            enrolledQuickUnlock = true,
            enrolledMode = IosKeyInvalidationPolicy.MODE_BIOMETRY,
            enrolledDomainState = "state_123",
            isPasscodeSet = true,
            isBiometryEnrolled = false,
            currentDomainState = null,
        )

        assertEquals(InvalidationAction.DELETE_ITEM, decision.action)
        assertEquals(AuthOutcome.KeyInvalidated, decision.outcome)
    }

    @Test
    fun preUnlockDeletesItemWhenBiometricDomainStateDrifts() {
        val decision = IosKeyInvalidationPolicy.evaluatePreUnlock(
            enrolledQuickUnlock = true,
            enrolledMode = IosKeyInvalidationPolicy.MODE_BIOMETRY,
            enrolledDomainState = "state_original",
            isPasscodeSet = true,
            isBiometryEnrolled = true,
            currentDomainState = "state_new_fingerprint_added",
        )

        assertEquals(InvalidationAction.DELETE_ITEM, decision.action)
        assertEquals(AuthOutcome.KeyInvalidated, decision.outcome)
    }

    @Test
    fun preUnlockProceedsWhenPasscodeAndMatchingBiometricsAreIntact() {
        val decision = IosKeyInvalidationPolicy.evaluatePreUnlock(
            enrolledQuickUnlock = true,
            enrolledMode = IosKeyInvalidationPolicy.MODE_BIOMETRY,
            enrolledDomainState = "state_stable",
            isPasscodeSet = true,
            isBiometryEnrolled = true,
            currentDomainState = "state_stable",
        )

        assertEquals(InvalidationAction.PROCEED, decision.action)
        assertEquals(null, decision.outcome)
    }

    @Test
    fun preUnlockProceedsInPasscodeOnlyModeWithoutBiometrics() {
        val decision = IosKeyInvalidationPolicy.evaluatePreUnlock(
            enrolledQuickUnlock = true,
            enrolledMode = IosKeyInvalidationPolicy.MODE_PASSCODE_ONLY,
            enrolledDomainState = null,
            isPasscodeSet = true,
            isBiometryEnrolled = false,
            currentDomainState = null,
        )

        assertEquals(InvalidationAction.PROCEED, decision.action)
        assertEquals(null, decision.outcome)
    }

    @Test
    fun postQueryUserCancelPreservesItemAndReturnsCancelled() {
        val cancelCodes = listOf(
            IosKeyInvalidationPolicy.ERR_SEC_USER_CANCEL,
            IosKeyInvalidationPolicy.LA_ERROR_USER_CANCEL,
            IosKeyInvalidationPolicy.LA_ERROR_SYSTEM_CANCEL,
            IosKeyInvalidationPolicy.LA_ERROR_APP_CANCEL,
        )

        for (code in cancelCodes) {
            val decision = IosKeyInvalidationPolicy.evaluatePostQuery(
                status = code,
                enrolledQuickUnlock = true,
            )
            assertEquals(InvalidationAction.KEEP_ITEM, decision.action)
            assertEquals(AuthOutcome.Cancelled, decision.outcome)
        }
    }

    @Test
    fun postQueryItemNotFoundDeletesEnrollmentWhenEnrolled() {
        val decision = IosKeyInvalidationPolicy.evaluatePostQuery(
            status = IosKeyInvalidationPolicy.ERR_SEC_ITEM_NOT_FOUND,
            enrolledQuickUnlock = true,
        )

        assertEquals(InvalidationAction.DELETE_ITEM, decision.action)
        assertEquals(AuthOutcome.KeyInvalidated, decision.outcome)
    }

    @Test
    fun postQueryItemNotFoundAbortsWhenNotEnrolled() {
        val decision = IosKeyInvalidationPolicy.evaluatePostQuery(
            status = IosKeyInvalidationPolicy.ERR_SEC_ITEM_NOT_FOUND,
            enrolledQuickUnlock = false,
        )

        assertEquals(InvalidationAction.ABORT, decision.action)
        assertEquals(AuthOutcome.NotAvailable, decision.outcome)
    }

    @Test
    fun postQueryTransientAuthFailedNeverDeletesItem() {
        val decision = IosKeyInvalidationPolicy.evaluatePostQuery(
            status = IosKeyInvalidationPolicy.ERR_SEC_AUTH_FAILED,
            enrolledQuickUnlock = true,
            isBiometryLockout = false,
        )

        assertEquals(InvalidationAction.KEEP_ITEM, decision.action)
        assertEquals(AuthOutcome.Cancelled, decision.outcome)
    }

    @Test
    fun postQueryBiometryLockoutPreservesItemAndReturnsLockedOut() {
        val decisionDirectLockout = IosKeyInvalidationPolicy.evaluatePostQuery(
            status = IosKeyInvalidationPolicy.LA_ERROR_BIOMETRY_LOCKOUT,
            enrolledQuickUnlock = true,
        )
        assertEquals(InvalidationAction.KEEP_ITEM, decisionDirectLockout.action)
        assertEquals(AuthOutcome.LockedOut, decisionDirectLockout.outcome)

        val decisionAuthFailedLockout = IosKeyInvalidationPolicy.evaluatePostQuery(
            status = IosKeyInvalidationPolicy.ERR_SEC_AUTH_FAILED,
            enrolledQuickUnlock = true,
            isBiometryLockout = true,
        )
        assertEquals(InvalidationAction.KEEP_ITEM, decisionAuthFailedLockout.action)
        assertEquals(AuthOutcome.LockedOut, decisionAuthFailedLockout.outcome)
    }
}
