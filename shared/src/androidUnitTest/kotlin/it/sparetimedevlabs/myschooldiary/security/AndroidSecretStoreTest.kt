package it.sparetimedevlabs.myschooldiary.security

import android.security.keystore.KeyPermanentlyInvalidatedException
import it.sparetimedevlabs.myschooldiary.didup.CredenzialiArgo
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class AndroidSecretStoreTest {

    private lateinit var keyStore: KeyStore
    private lateinit var secretPrefs: FakeSharedPreferences
    private lateinit var sessionPrefs: FakeSharedPreferences
    private lateinit var sessionStore: AndroidSessionStore
    private lateinit var promptCoordinator: FakePromptCoordinator
    private lateinit var secretKey: SecretKey

    @Before
    fun setUp() {
        keyStore = KeyStore.getInstance("JCEKS").apply { load(null, null) }
        secretPrefs = FakeSharedPreferences()
        sessionPrefs = FakeSharedPreferences()
        promptCoordinator = FakePromptCoordinator()

        val keyGen = KeyGenerator.getInstance("AES").apply { init(256) }
        secretKey = keyGen.generateKey()
        val prot = KeyStore.PasswordProtection(charArrayOf())
        keyStore.setEntry(AndroidSecretStore.ALIAS_BIOMETRIC_KEY, KeyStore.SecretKeyEntry(secretKey), prot)
        keyStore.setEntry(AndroidSecretStore.ALIAS_PIN_LEGACY_KEY, KeyStore.SecretKeyEntry(secretKey), prot)

        sessionStore = AndroidSessionStore(
            prefs = sessionPrefs,
            cipherProvider = JceCipherProvider(secretKey)
        )
    }

    private fun createStore(
        apiLevel: Int = 34,
        isDeviceSecure: Boolean = true,
        canBio: Boolean = true,
    ): AndroidSecretStore {
        return AndroidSecretStore(
            secretPrefs = secretPrefs,
            sessionPrefs = sessionPrefs,
            sessionStore = sessionStore,
            promptCoordinator = promptCoordinator,
            apiLevel = apiLevel,
            isDeviceSecureProvider = { isDeviceSecure },
            canAuthenticateBiometricsProvider = { canBio },
            keyStoreProvider = { keyStore }
        )
    }

    @Test
    fun decryptCipherIsInitializedWithGcmParameterSpecBeforePrompt() = runBlocking {
        val store = createStore(apiLevel = 34, isDeviceSecure = true)
        val credenziali = CredenzialiArgo("SG12345", "mario.rossi", "super-secret-password")

        // 1. Encrypt and save manually or via store
        promptCoordinator.resultToReturn = AndroidPromptResult.Success(null)
        val saveOutcome = store.salva(credenziali)
        assertTrue("Save outcome must be Success", saveOutcome is AuthOutcome.Success)
        assertTrue(store.haCredenziali())

        // 2. Read back credentials and verify Cipher was initialized before prompt
        val readOutcome = store.leggi()
        assertTrue("Read outcome must be Success", readOutcome is AuthOutcome.Success)
        val readValue = (readOutcome as AuthOutcome.Success).value
        assertEquals("SG12345", readValue.codiceScuola)
        assertEquals("mario.rossi", readValue.username)
        assertEquals("super-secret-password", readValue.password)

        assertNotNull("Cipher must be passed to prompt coordinator", promptCoordinator.lastReceivedCipher)
        val receivedCipher = promptCoordinator.lastReceivedCipher!!
        // IV should have been extracted and parameter spec initialized
        assertNotNull(receivedCipher.iv)
        assertEquals(12, receivedCipher.iv.size)
    }

    @Test
    fun promptCancellationReturnsCancelledWithoutDeletingCredentials() = runBlocking {
        val store = createStore(apiLevel = 34, isDeviceSecure = true)
        val credenziali = CredenzialiArgo("SG12345", "mario.rossi", "secret")

        // Save successfully first
        promptCoordinator.resultToReturn = AndroidPromptResult.Success(null)
        store.salva(credenziali)

        // Then simulate prompt cancellation during reading
        promptCoordinator.resultToReturn = AndroidPromptResult.Cancelled
        val outcome = store.leggi()

        assertEquals(AuthOutcome.Cancelled, outcome)
        assertTrue("Credentials must remain intact on user cancellation", store.haCredenziali())
    }

    @Test
    fun promptLockoutReturnsLockedOutWithoutDeletingCredentials() = runBlocking {
        val store = createStore(apiLevel = 34, isDeviceSecure = true)
        val credenziali = CredenzialiArgo("SG12345", "mario.rossi", "secret")

        promptCoordinator.resultToReturn = AndroidPromptResult.Success(null)
        store.salva(credenziali)

        promptCoordinator.resultToReturn = AndroidPromptResult.LockedOut
        val outcome = store.leggi()

        assertEquals(AuthOutcome.LockedOut, outcome)
        assertTrue("Credentials must remain intact on lockout", store.haCredenziali())
    }

    @Test
    fun permanentlyInvalidatedKeyPurgesCredentialsAndReturnsKeyInvalidated() = runBlocking {
        val store = createStore(apiLevel = 34, isDeviceSecure = true)
        val credenziali = CredenzialiArgo("SG12345", "mario.rossi", "secret")

        promptCoordinator.resultToReturn = AndroidPromptResult.Success(null)
        store.salva(credenziali)

        // Simulate key invalidated from prompt coordinator
        promptCoordinator.resultToReturn = AndroidPromptResult.KeyInvalidated
        val outcome = store.leggi()

        assertEquals(AuthOutcome.KeyInvalidated, outcome)
        assertFalse("Credentials must be purged when key is permanently invalidated", store.haCredenziali())
        assertFalse(sessionStore.leggiQuickUnlock().enrolledQuickUnlock)
    }

    @Test
    fun removingScreenLockReturnsKeyInvalidatedAndPurgesCredentials() = runBlocking {
        val secureStore = createStore(apiLevel = 34, isDeviceSecure = true)
        promptCoordinator.resultToReturn = AndroidPromptResult.Success(null)
        secureStore.salva(CredenzialiArgo("SG1", "user1", "pass"))
        assertTrue(secureStore.haCredenziali())

        // Now device screen lock is removed (isDeviceSecure = false)
        val insecureStore = createStore(apiLevel = 34, isDeviceSecure = false)
        val outcome = insecureStore.leggi()

        assertEquals(AuthOutcome.KeyInvalidated, outcome)
        assertFalse("Credentials must be purged when screen lock is removed", insecureStore.haCredenziali())
    }

    @Test
    fun legacyPinFlowOnApi28Roundtrip() = runBlocking {
        val store = AndroidSecretStore(
            secretPrefs = secretPrefs,
            sessionPrefs = sessionPrefs,
            sessionStore = sessionStore,
            promptCoordinator = promptCoordinator,
            apiLevel = 28,
            isDeviceSecureProvider = { true },
            canAuthenticateBiometricsProvider = { false }, // no biometrics, triggers legacy PIN
            keyStoreProvider = { keyStore }
        )

        val credenziali = CredenzialiArgo("SG888", "studente.pin", "pin-secret")
        promptCoordinator.resultToReturn = AndroidPromptResult.Success(null)

        val saveOutcome = store.salva(credenziali)
        assertTrue(saveOutcome is AuthOutcome.Success)

        val readOutcome = store.leggi()
        assertTrue(readOutcome is AuthOutcome.Success)
        val value = (readOutcome as AuthOutcome.Success).value
        assertEquals("SG888", value.codiceScuola)
        assertEquals("studente.pin", value.username)
        assertEquals("pin-secret", value.password)
    }
}

class FakePromptCoordinator : AndroidPromptCoordinator {
    var resultToReturn: AndroidPromptResult = AndroidPromptResult.Success(null)
    var lastReceivedCipher: Cipher? = null

    override suspend fun authenticateWithCrypto(cipher: Cipher): AndroidPromptResult {
        lastReceivedCipher = cipher
        return when (val res = resultToReturn) {
            is AndroidPromptResult.Success -> AndroidPromptResult.Success(res.cipher ?: cipher)
            else -> res
        }
    }

    override suspend fun authenticateWithLegacyPin(): AndroidPromptResult {
        return resultToReturn
    }
}
