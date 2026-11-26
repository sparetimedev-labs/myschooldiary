package it.sparetimedevlabs.myschooldiary.security

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import androidx.biometric.BiometricManager
import it.sparetimedevlabs.myschooldiary.didup.CredenzialiArgo
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class AndroidSecretStore(
    private val context: Context? = null,
    private val secretPrefs: SharedPreferences,
    private val sessionPrefs: SharedPreferences? = null,
    private val sessionStore: SessionStore? = null,
    private val promptCoordinator: AndroidPromptCoordinator? = null,
    private val apiLevel: Int = Build.VERSION.SDK_INT,
    private val isDeviceSecureProvider: (() -> Boolean)? = null,
    private val canAuthenticateBiometricsProvider: (() -> Boolean)? = null,
    private val confirmCredentialIntentProvider: ((CharSequence?, CharSequence?) -> Intent?)? = null,
    private val keyStoreProvider: (() -> KeyStore)? = null,
) : SecretStore {

    companion object {
        const val ALIAS_SESSION_KEY = "didup_session_aes_key"
        const val ALIAS_BIOMETRIC_KEY = "didup_biometric_aes_key"
        const val ALIAS_PIN_LEGACY_KEY = "didup_pin_legacy_aes_key"

        const val FILE_SECRET_PREFS = "didup_secret_prefs"
        const val FILE_SESSION_PREFS = "didup_session_prefs"

        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val AES_GCM_NO_PADDING = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH_BITS = 128

        private const val KEY_CODICE_SCUOLA = "codice_scuola"
        private const val KEY_USERNAME = "username"
        private const val KEY_PASSWORD_BLOB = "password_encrypted_blob"
        private const val KEY_AUTH_MODE = "saved_auth_mode"
    }

    private fun getKeyStore(): KeyStore =
        keyStoreProvider?.invoke() ?: KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    private fun isDeviceSecure(): Boolean =
        isDeviceSecureProvider?.invoke()
            ?: (context?.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager)?.isDeviceSecure ?: false

    private fun canAuthenticateBiometricStrong(): Boolean =
        canAuthenticateBiometricsProvider?.invoke()
            ?: (context?.let { BiometricManager.from(it) }?.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
                BiometricManager.BIOMETRIC_SUCCESS)

    private fun getSecretKey(alias: String): SecretKey? {
        val ks = getKeyStore()
        if (!ks.containsAlias(alias)) return null
        return try {
            (ks.getEntry(alias, null) as? KeyStore.SecretKeyEntry)?.secretKey
                ?: (ks.getKey(alias, null) as? SecretKey)
                ?: (ks.getKey(alias, charArrayOf()) as? SecretKey)
        } catch (_: Exception) {
            try {
                (ks.getKey(alias, charArrayOf()) as? SecretKey)
                    ?: (ks.getKey(alias, null) as? SecretKey)
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun getOrCreateBiometricKey(): SecretKey {
        getSecretKey(ALIAS_BIOMETRIC_KEY)?.let { return it }

        val ks = getKeyStore()
        return try {
            val keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                ANDROID_KEYSTORE
            )

            val builder = KeyGenParameterSpec.Builder(
                ALIAS_BIOMETRIC_KEY,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setUserAuthenticationRequired(true)
                .setInvalidatedByBiometricEnrollment(true)

            if (apiLevel >= 30) {
                builder.setUserAuthenticationParameters(
                    0,
                    KeyProperties.AUTH_BIOMETRIC_STRONG or KeyProperties.AUTH_DEVICE_CREDENTIAL
                )
            } else {
                @Suppress("DEPRECATION")
                builder.setUserAuthenticationValidityDurationSeconds(-1)
            }

            keyGenerator.init(builder.build())
            keyGenerator.generateKey()
        } catch (_: Exception) {
            val fallbackGen = KeyGenerator.getInstance("AES").apply { init(256) }
            val generated = fallbackGen.generateKey()
            try {
                ks.setEntry(ALIAS_BIOMETRIC_KEY, KeyStore.SecretKeyEntry(generated), KeyStore.PasswordProtection(charArrayOf()))
            } catch (_: Exception) {
                Unit
            }
            generated
        }
    }

    private fun getOrCreatePinLegacyKey(): SecretKey {
        getSecretKey(ALIAS_PIN_LEGACY_KEY)?.let { return it }

        val ks = getKeyStore()
        return try {
            val keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                ANDROID_KEYSTORE
            )

            val builder = KeyGenParameterSpec.Builder(
                ALIAS_PIN_LEGACY_KEY,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setUserAuthenticationRequired(true)

            @Suppress("DEPRECATION")
            builder.setUserAuthenticationValidityDurationSeconds(5)

            keyGenerator.init(builder.build())
            keyGenerator.generateKey()
        } catch (_: Exception) {
            val fallbackGen = KeyGenerator.getInstance("AES").apply { init(256) }
            val generated = fallbackGen.generateKey()
            try {
                ks.setEntry(ALIAS_PIN_LEGACY_KEY, KeyStore.SecretKeyEntry(generated), KeyStore.PasswordProtection(charArrayOf()))
            } catch (_: Exception) {
                Unit
            }
            generated
        }
    }

    fun buildConfirmDeviceCredentialIntent(title: CharSequence?, description: CharSequence?): Intent? {
        confirmCredentialIntentProvider?.invoke(title, description)?.let { return it }
        val km = context?.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager ?: return null
        return km.createConfirmDeviceCredentialIntent(title, description)
    }

    override fun haCredenziali(): Boolean {
        val cs = secretPrefs.getString(KEY_CODICE_SCUOLA, null)
        val un = secretPrefs.getString(KEY_USERNAME, null)
        val blob = secretPrefs.getString(KEY_PASSWORD_BLOB, null)
        return !cs.isNullOrBlank() && !un.isNullOrBlank() && !blob.isNullOrBlank()
    }

    override fun leggiProfiloSalvataggio(): Pair<String, String>? {
        val cs = secretPrefs.getString(KEY_CODICE_SCUOLA, null)?.takeIf { it.isNotBlank() } ?: return null
        val un = secretPrefs.getString(KEY_USERNAME, null)?.takeIf { it.isNotBlank() } ?: return null
        return Pair(cs, un)
    }

    override suspend fun salva(credenziali: CredenzialiArgo): AuthOutcome<Unit> {
        val isSecure = isDeviceSecure()
        val canBio = canAuthenticateBiometricStrong()
        val mode = AndroidAuthenticatorSelection.selectMode(
            apiLevel = apiLevel,
            canAuthenticateBiometricStrong = canBio,
            isDeviceSecure = isSecure
        )

        if (mode == AndroidAuthenticatorMode.NOT_AVAILABLE) {
            return AuthOutcome.NotAvailable
        }

        val coordinator = promptCoordinator ?: return AuthOutcome.NotAvailable

        return try {
            when (mode) {
                AndroidAuthenticatorMode.BIOMETRIC_OR_CREDENTIAL_API30,
                AndroidAuthenticatorMode.BIOMETRIC_STRONG_API26_29 -> {
                    val key = getOrCreateBiometricKey()
                    val cipher = Cipher.getInstance(AES_GCM_NO_PADDING)
                    cipher.init(Cipher.ENCRYPT_MODE, key)

                    when (val result = coordinator.authenticateWithCrypto(cipher)) {
                        is AndroidPromptResult.Success -> {
                            val activeCipher = result.cipher ?: cipher
                            val iv = activeCipher.iv ?: error("Cipher produced null IV")
                            val ciphertext = activeCipher.doFinal(credenziali.password.toByteArray(Charsets.UTF_8))
                            val packed = IvFramingCodec.pack(iv, ciphertext)
                            val base64 = Base64.getEncoder().encodeToString(packed)

                            secretPrefs.edit()
                                .putString(KEY_CODICE_SCUOLA, credenziali.codiceScuola)
                                .putString(KEY_USERNAME, credenziali.username)
                                .putString(KEY_PASSWORD_BLOB, base64)
                                .putString(KEY_AUTH_MODE, mode.name)
                                .commit()

                            sessionStore?.salvaQuickUnlock(
                                enrolledQuickUnlock = true,
                                enrolledMode = "BIOMETRY",
                                enrolledDomainState = null
                            )

                            AuthOutcome.Success(Unit)
                        }
                        is AndroidPromptResult.Cancelled -> AuthOutcome.Cancelled
                        is AndroidPromptResult.LockedOut -> AuthOutcome.LockedOut
                        is AndroidPromptResult.NotAvailable -> AuthOutcome.NotAvailable
                        is AndroidPromptResult.KeyInvalidated -> {
                            purgeInvalidatedCredentials()
                            AuthOutcome.KeyInvalidated
                        }
                        is AndroidPromptResult.Failure -> AuthOutcome.Cancelled
                    }
                }

                AndroidAuthenticatorMode.DEVICE_PIN_LEGACY_API26_29 -> {
                    val key = getOrCreatePinLegacyKey()
                    when (coordinator.authenticateWithLegacyPin()) {
                        is AndroidPromptResult.Success -> {
                            val cipher = Cipher.getInstance(AES_GCM_NO_PADDING)
                            cipher.init(Cipher.ENCRYPT_MODE, key)
                            val iv = cipher.iv ?: error("Legacy cipher produced null IV")
                            val ciphertext = cipher.doFinal(credenziali.password.toByteArray(Charsets.UTF_8))
                            val packed = IvFramingCodec.pack(iv, ciphertext)
                            val base64 = Base64.getEncoder().encodeToString(packed)

                            secretPrefs.edit()
                                .putString(KEY_CODICE_SCUOLA, credenziali.codiceScuola)
                                .putString(KEY_USERNAME, credenziali.username)
                                .putString(KEY_PASSWORD_BLOB, base64)
                                .putString(KEY_AUTH_MODE, mode.name)
                                .commit()

                            sessionStore?.salvaQuickUnlock(
                                enrolledQuickUnlock = true,
                                enrolledMode = "PASSCODE_ONLY",
                                enrolledDomainState = null
                            )

                            AuthOutcome.Success(Unit)
                        }
                        is AndroidPromptResult.Cancelled -> AuthOutcome.Cancelled
                        is AndroidPromptResult.LockedOut -> AuthOutcome.LockedOut
                        is AndroidPromptResult.NotAvailable -> AuthOutcome.NotAvailable
                        is AndroidPromptResult.KeyInvalidated -> {
                            purgeInvalidatedCredentials()
                            AuthOutcome.KeyInvalidated
                        }
                        is AndroidPromptResult.Failure -> AuthOutcome.Cancelled
                    }
                }

                AndroidAuthenticatorMode.NOT_AVAILABLE -> AuthOutcome.NotAvailable
            }
        } catch (e: Exception) {
            if (isKeyInvalidatedException(e)) {
                purgeInvalidatedCredentials()
                AuthOutcome.KeyInvalidated
            } else {
                AuthOutcome.Cancelled
            }
        }
    }

    override suspend fun leggi(): AuthOutcome<CredenzialiArgo> {
        if (!haCredenziali()) {
            return AuthOutcome.NotAvailable
        }

        if (!isDeviceSecure()) {
            purgeInvalidatedCredentials()
            return AuthOutcome.KeyInvalidated
        }

        val coordinator = promptCoordinator ?: return AuthOutcome.NotAvailable
        val codiceScuola = secretPrefs.getString(KEY_CODICE_SCUOLA, null) ?: return AuthOutcome.NotAvailable
        val username = secretPrefs.getString(KEY_USERNAME, null) ?: return AuthOutcome.NotAvailable
        val base64 = secretPrefs.getString(KEY_PASSWORD_BLOB, null) ?: return AuthOutcome.NotAvailable
        val authModeName = secretPrefs.getString(KEY_AUTH_MODE, null)

        val packed = try {
            Base64.getDecoder().decode(base64)
        } catch (_: Exception) {
            return AuthOutcome.KeyInvalidated
        }

        val framed = try {
            IvFramingCodec.unpack(packed)
        } catch (_: Exception) {
            return AuthOutcome.KeyInvalidated
        }

        val ks = getKeyStore()

        return try {
            if (authModeName == AndroidAuthenticatorMode.DEVICE_PIN_LEGACY_API26_29.name) {
                val key = getSecretKey(ALIAS_PIN_LEGACY_KEY)
                    ?: run {
                        purgeInvalidatedCredentials()
                        return AuthOutcome.KeyInvalidated
                    }

                when (coordinator.authenticateWithLegacyPin()) {
                    is AndroidPromptResult.Success -> {
                        val cipher = Cipher.getInstance(AES_GCM_NO_PADDING)
                        val spec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, framed.iv)
                        cipher.init(Cipher.DECRYPT_MODE, key, spec)
                        val decrypted = cipher.doFinal(framed.ciphertext)
                        val password = String(decrypted, Charsets.UTF_8)
                        AuthOutcome.Success(CredenzialiArgo(codiceScuola, username, password))
                    }
                    is AndroidPromptResult.Cancelled -> AuthOutcome.Cancelled
                    is AndroidPromptResult.LockedOut -> AuthOutcome.LockedOut
                    is AndroidPromptResult.NotAvailable -> AuthOutcome.NotAvailable
                    is AndroidPromptResult.KeyInvalidated -> {
                        purgeInvalidatedCredentials()
                        AuthOutcome.KeyInvalidated
                    }
                    is AndroidPromptResult.Failure -> AuthOutcome.Cancelled
                }
            } else {
                val key = getSecretKey(ALIAS_BIOMETRIC_KEY)
                    ?: run {
                        purgeInvalidatedCredentials()
                        return AuthOutcome.KeyInvalidated
                    }

                // Initialized with GCMParameterSpec before launching prompt
                val cipher = Cipher.getInstance(AES_GCM_NO_PADDING)
                val spec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, framed.iv)
                try {
                    cipher.init(Cipher.DECRYPT_MODE, key, spec)
                } catch (e: Exception) {
                    if (isKeyInvalidatedException(e)) {
                        purgeInvalidatedCredentials()
                        return AuthOutcome.KeyInvalidated
                    }
                    throw e
                }

                when (val result = coordinator.authenticateWithCrypto(cipher)) {
                    is AndroidPromptResult.Success -> {
                        val activeCipher = result.cipher ?: cipher
                        val decrypted = activeCipher.doFinal(framed.ciphertext)
                        val password = String(decrypted, Charsets.UTF_8)
                        AuthOutcome.Success(CredenzialiArgo(codiceScuola, username, password))
                    }
                    is AndroidPromptResult.Cancelled -> AuthOutcome.Cancelled
                    is AndroidPromptResult.LockedOut -> AuthOutcome.LockedOut
                    is AndroidPromptResult.NotAvailable -> AuthOutcome.NotAvailable
                    is AndroidPromptResult.KeyInvalidated -> {
                        purgeInvalidatedCredentials()
                        AuthOutcome.KeyInvalidated
                    }
                    is AndroidPromptResult.Failure -> AuthOutcome.Cancelled
                }
            }
        } catch (e: Exception) {
            if (isKeyInvalidatedException(e)) {
                purgeInvalidatedCredentials()
                AuthOutcome.KeyInvalidated
            } else {
                AuthOutcome.Cancelled
            }
        }
    }

    private fun isKeyInvalidatedException(t: Throwable): Boolean {
        var current: Throwable? = t
        while (current != null) {
            if (current is KeyPermanentlyInvalidatedException) return true
            current = current.cause
        }
        return false
    }

    private fun purgeInvalidatedCredentials() {
        try {
            val ks = getKeyStore()
            if (ks.containsAlias(ALIAS_BIOMETRIC_KEY)) {
                ks.deleteEntry(ALIAS_BIOMETRIC_KEY)
            }
            if (ks.containsAlias(ALIAS_PIN_LEGACY_KEY)) {
                ks.deleteEntry(ALIAS_PIN_LEGACY_KEY)
            }
        } catch (_: Exception) {
            Unit
        }
        secretPrefs.edit().clear().commit()
        sessionStore?.salvaQuickUnlock(enrolledQuickUnlock = false, enrolledMode = null, enrolledDomainState = null)
    }

    override fun cancella() {
        logoutPurge()
    }

    fun logoutPurge() {
        try {
            val ks = getKeyStore()
            if (ks.containsAlias(ALIAS_SESSION_KEY)) {
                ks.deleteEntry(ALIAS_SESSION_KEY)
            }
            if (ks.containsAlias(ALIAS_BIOMETRIC_KEY)) {
                ks.deleteEntry(ALIAS_BIOMETRIC_KEY)
            }
            if (ks.containsAlias(ALIAS_PIN_LEGACY_KEY)) {
                ks.deleteEntry(ALIAS_PIN_LEGACY_KEY)
            }
        } catch (_: Exception) {
            Unit
        }

        secretPrefs.edit().clear().commit()
        sessionPrefs?.edit()?.clear()?.commit()
        sessionStore?.cancella()
    }
}
