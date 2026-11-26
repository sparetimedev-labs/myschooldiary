package it.sparetimedevlabs.myschooldiary.security

import it.sparetimedevlabs.myschooldiary.didup.SessioneToken
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class IosSessionStoreKeychainTest {

    private val testService = "it.sparetimedevlabs.myschooldiary.test.session"
    private lateinit var sessionStore: IosSessionStore

    @BeforeTest
    fun setUp() {
        sessionStore = IosSessionStore(serviceName = testService)
        sessionStore.cancella()
    }

    @AfterTest
    fun tearDown() {
        sessionStore.cancella()
    }

    @Test
    fun testSessionTokenStorageAndRetrieval() {
        val session = SessioneToken(
            accessToken = "ios-test-access-token",
            refreshToken = "ios-test-refresh-token",
            scadeIl = 1735689600L,
            scope = "openid profile",
        )

        sessionStore.salvaSessione(session)

        val retrieved = sessionStore.leggiSessione()
        assertNotNull(retrieved)
        assertEquals("ios-test-access-token", retrieved?.accessToken)
        assertEquals("ios-test-refresh-token", retrieved?.refreshToken)
        assertEquals(1735689600L, retrieved?.scadeIl)
        assertEquals("openid profile", retrieved?.scope)
    }

    @Test
    fun testAccountMetadataStorageAndRetrieval() {
        sessionStore.salvaAccount("SG54321", "studente.ios")

        val retrieved = sessionStore.leggiAccount()
        assertNotNull(retrieved)
        assertEquals("SG54321", retrieved?.codiceScuola)
        assertEquals("studente.ios", retrieved?.username)
    }

    @Test
    fun testQuickUnlockEnrollmentTracking() {
        sessionStore.salvaQuickUnlock(
            enrolledQuickUnlock = true,
            enrolledMode = "BIOMETRY",
            enrolledDomainState = "ZG9tYWluLXN0YXRl",
        )

        val retrieved = sessionStore.leggiQuickUnlock()
        assertTrue(retrieved.enrolledQuickUnlock)
        assertEquals("BIOMETRY", retrieved.enrolledMode)
        assertEquals("ZG9tYWluLXN0YXRl", retrieved.enrolledDomainState)
    }

    @Test
    fun testCancellaPurgesAllSessionItems() {
        sessionStore.salvaSessione(SessioneToken("tok", null, 1000L, "s"))
        sessionStore.salvaAccount("SG1", "user1")
        sessionStore.salvaQuickUnlock(true, "PASSCODE_ONLY", null)

        sessionStore.cancella()

        assertNull(sessionStore.leggiSessione())
        assertNull(sessionStore.leggiAccount())
        assertFalse(sessionStore.leggiQuickUnlock().enrolledQuickUnlock)
    }
}
