package it.sparetimedevlabs.myschooldiary.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.security.KeyStore
import javax.crypto.KeyGenerator

class LogoutPurgeTest {

    private lateinit var keyStore: KeyStore
    private lateinit var secretPrefs: FakeSharedPreferences
    private lateinit var sessionPrefs: FakeSharedPreferences
    private lateinit var secretStore: AndroidSecretStore

    @Before
    fun setUp() {
        keyStore = KeyStore.getInstance("JCEKS").apply { load(null, null) }
        secretPrefs = FakeSharedPreferences()
        sessionPrefs = FakeSharedPreferences()

        // Populate both preference files
        secretPrefs.edit()
            .putString("codice_scuola", "SG12345")
            .putString("username", "mario.rossi")
            .putString("password_encrypted_blob", "ZW5jcnlwdGVk")
            .commit()

        sessionPrefs.edit()
            .putString("session_token_encrypted", "dG9rZW4=")
            .putString("account_metadata_encrypted", "YWNjb3VudA==")
            .commit()

        // Populate KeyStore with all three aliases
        val keyGen = KeyGenerator.getInstance("AES").apply { init(256) }
        val secretKey = keyGen.generateKey()
        val prot = KeyStore.PasswordProtection(charArrayOf())

        keyStore.setEntry(AndroidSecretStore.ALIAS_SESSION_KEY, KeyStore.SecretKeyEntry(secretKey), prot)
        keyStore.setEntry(AndroidSecretStore.ALIAS_BIOMETRIC_KEY, KeyStore.SecretKeyEntry(secretKey), prot)
        keyStore.setEntry(AndroidSecretStore.ALIAS_PIN_LEGACY_KEY, KeyStore.SecretKeyEntry(secretKey), prot)

        assertTrue(keyStore.containsAlias(AndroidSecretStore.ALIAS_SESSION_KEY))
        assertTrue(keyStore.containsAlias(AndroidSecretStore.ALIAS_BIOMETRIC_KEY))
        assertTrue(keyStore.containsAlias(AndroidSecretStore.ALIAS_PIN_LEGACY_KEY))

        secretStore = AndroidSecretStore(
            secretPrefs = secretPrefs,
            sessionPrefs = sessionPrefs,
            keyStoreProvider = { keyStore }
        )
    }

    @Test
    fun logoutPurgeDeletesAllThreeKeystoreAliasesAndClearsBothPrivatePreferenceFiles() {
        secretStore.logoutPurge()

        // 1. Verify all three Keystore aliases are deleted
        assertFalse(
            "Session AES key must be deleted on logout",
            keyStore.containsAlias(AndroidSecretStore.ALIAS_SESSION_KEY)
        )
        assertFalse(
            "Biometric AES key must be deleted on logout",
            keyStore.containsAlias(AndroidSecretStore.ALIAS_BIOMETRIC_KEY)
        )
        assertFalse(
            "Legacy PIN AES key must be deleted on logout",
            keyStore.containsAlias(AndroidSecretStore.ALIAS_PIN_LEGACY_KEY)
        )

        // 2. Verify both private SharedPreferences are wiped clean
        assertTrue("Secret preferences must be cleared", secretPrefs.getAll().isEmpty())
        assertTrue("Session preferences must be cleared", sessionPrefs.getAll().isEmpty())
        assertFalse("Store must not have credentials after purge", secretStore.haCredenziali())
    }
}
