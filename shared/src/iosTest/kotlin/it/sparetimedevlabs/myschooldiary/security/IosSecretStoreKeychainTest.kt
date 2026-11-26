package it.sparetimedevlabs.myschooldiary.security

import it.sparetimedevlabs.myschooldiary.didup.CredenzialiArgo
import kotlinx.coroutines.runBlocking
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IosSecretStoreKeychainTest {

    private val testService = "it.sparetimedevlabs.myschooldiary.test.secret"
    private lateinit var sessionStore: IosSessionStore

    @BeforeTest
    fun setUp() {
        sessionStore = IosSessionStore(serviceName = "$testService.session")
        sessionStore.cancella()
    }

    @AfterTest
    fun tearDown() {
        sessionStore.cancella()
        val store = IosSecretStore(serviceName = testService, sessionStore = sessionStore)
        store.cancella()
    }

    @Test
    fun testRefusesItemCreationWhenPasscodeNotSet() = runBlocking<Unit> {
        val store = IosSecretStore(
            serviceName = testService,
            sessionStore = sessionStore,
            passcodeSetChecker = { false },
            biometryEnrolledChecker = { false },
        )

        val outcome = store.salva(CredenzialiArgo("SG1", "studente", "password"))
        assertEquals(AuthOutcome.NotAvailable, outcome)
        assertFalse(sessionStore.leggiQuickUnlock().enrolledQuickUnlock)
    }

    @Test
    fun testDomainStateDriftReturnsKeyInvalidatedAndPurgesKeychainItem() = runBlocking<Unit> {
        sessionStore.salvaQuickUnlock(
            enrolledQuickUnlock = true,
            enrolledMode = IosKeyInvalidationPolicy.MODE_BIOMETRY,
            enrolledDomainState = "original_domain_state",
        )

        var currentDomain = "new_drifted_domain_state"
        val store = IosSecretStore(
            serviceName = testService,
            sessionStore = sessionStore,
            passcodeSetChecker = { true },
            biometryEnrolledChecker = { true },
            domainStateProvider = { currentDomain },
        )

        val outcome = store.leggi()
        assertEquals(AuthOutcome.KeyInvalidated, outcome)
        assertFalse(sessionStore.leggiQuickUnlock().enrolledQuickUnlock)
    }

    @Test
    fun testPasscodeRemovedAfterEnrollmentReturnsKeyInvalidated() = runBlocking<Unit> {
        sessionStore.salvaQuickUnlock(
            enrolledQuickUnlock = true,
            enrolledMode = IosKeyInvalidationPolicy.MODE_PASSCODE_ONLY,
            enrolledDomainState = null,
        )

        var isPasscodeSet = false
        val store = IosSecretStore(
            serviceName = testService,
            sessionStore = sessionStore,
            passcodeSetChecker = { isPasscodeSet },
            biometryEnrolledChecker = { false },
        )

        val outcome = store.leggi()
        assertEquals(AuthOutcome.KeyInvalidated, outcome)
        assertFalse(sessionStore.leggiQuickUnlock().enrolledQuickUnlock)
    }

    @Test
    fun testTransientAuthFailedPreservesKeychainItem() = runBlocking<Unit> {
        // Evaluate policy decision directly verifying transient failure preserves item
        val decision = IosKeyInvalidationPolicy.evaluatePostQuery(
            status = IosKeyInvalidationPolicy.ERR_SEC_AUTH_FAILED,
            enrolledQuickUnlock = true,
            isBiometryLockout = false,
        )

        assertEquals(InvalidationAction.KEEP_ITEM, decision.action)
        assertEquals(AuthOutcome.Cancelled, decision.outcome)
    }

    @Test
    fun testCancellaPurgesKeychainItemAndResetsEnrollment() = runBlocking<Unit> {
        sessionStore.salvaQuickUnlock(
            enrolledQuickUnlock = true,
            enrolledMode = IosKeyInvalidationPolicy.MODE_BIOMETRY,
            enrolledDomainState = "state123",
        )

        val store = IosSecretStore(
            serviceName = testService,
            sessionStore = sessionStore,
        )

        store.cancella()

        assertFalse(sessionStore.leggiQuickUnlock().enrolledQuickUnlock)
        assertFalse(store.haCredenziali())
    }
}
