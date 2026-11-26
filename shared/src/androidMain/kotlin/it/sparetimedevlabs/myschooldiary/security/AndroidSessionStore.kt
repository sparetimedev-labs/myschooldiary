package it.sparetimedevlabs.myschooldiary.security

import android.content.SharedPreferences
import it.sparetimedevlabs.myschooldiary.didup.SessioneToken
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Base64

class AndroidSessionStore(
    private val prefs: SharedPreferences,
    private val cipherProvider: CipherProvider = AndroidKeyStoreCipherProvider(),
    private val json: Json = Json { ignoreUnknownKeys = true },
) : SessionStore {

    companion object {
        const val PREFS_NAME = "didup_session_prefs"
        private const val KEY_SESSION_DATA = "session_token_encrypted"
        private const val KEY_ACCOUNT_DATA = "account_metadata_encrypted"
        private const val KEY_QUICK_UNLOCK_ENROLLED = "quick_unlock_enrolled"
        private const val KEY_QUICK_UNLOCK_MODE = "quick_unlock_mode"
        private const val KEY_QUICK_UNLOCK_DOMAIN = "quick_unlock_domain_state"
    }

    override fun salvaSessione(sessione: SessioneToken) {
        val jsonString = json.encodeToString(sessione)
        val plaintextBytes = jsonString.toByteArray(Charsets.UTF_8)
        val encryptedPayload = cipherProvider.encrypt(plaintextBytes)
        val base64Encoded = Base64.getEncoder().encodeToString(encryptedPayload)
        prefs.edit().putString(KEY_SESSION_DATA, base64Encoded).commit()
    }

    override fun leggiSessione(): SessioneToken? {
        val base64Encoded = prefs.getString(KEY_SESSION_DATA, null) ?: return null
        return try {
            val encryptedPayload = Base64.getDecoder().decode(base64Encoded)
            val decryptedBytes = cipherProvider.decrypt(encryptedPayload)
            val jsonString = String(decryptedBytes, Charsets.UTF_8)
            json.decodeFromString<SessioneToken>(jsonString)
        } catch (_: Exception) {
            null
        }
    }

    override fun cancellaSessione() {
        prefs.edit().remove(KEY_SESSION_DATA).commit()
    }

    override fun salvaAccount(codiceScuola: String, username: String) {
        val account = SessionAccount(codiceScuola = codiceScuola, username = username)
        val jsonString = json.encodeToString(account)
        val plaintextBytes = jsonString.toByteArray(Charsets.UTF_8)
        val encryptedPayload = cipherProvider.encrypt(plaintextBytes)
        val base64Encoded = Base64.getEncoder().encodeToString(encryptedPayload)
        prefs.edit().putString(KEY_ACCOUNT_DATA, base64Encoded).commit()
    }

    override fun leggiAccount(): SessionAccount? {
        val base64Encoded = prefs.getString(KEY_ACCOUNT_DATA, null) ?: return null
        return try {
            val encryptedPayload = Base64.getDecoder().decode(base64Encoded)
            val decryptedBytes = cipherProvider.decrypt(encryptedPayload)
            val jsonString = String(decryptedBytes, Charsets.UTF_8)
            json.decodeFromString<SessionAccount>(jsonString)
        } catch (_: Exception) {
            null
        }
    }

    override fun cancellaAccount() {
        prefs.edit().remove(KEY_ACCOUNT_DATA).commit()
    }

    override fun salvaQuickUnlock(
        enrolledQuickUnlock: Boolean,
        enrolledMode: String?,
        enrolledDomainState: String?,
    ) {
        prefs.edit()
            .putBoolean(KEY_QUICK_UNLOCK_ENROLLED, enrolledQuickUnlock)
            .putString(KEY_QUICK_UNLOCK_MODE, enrolledMode)
            .putString(KEY_QUICK_UNLOCK_DOMAIN, enrolledDomainState)
            .commit()
    }

    override fun leggiQuickUnlock(): QuickUnlockEnrollment {
        val enrolled = prefs.getBoolean(KEY_QUICK_UNLOCK_ENROLLED, false)
        val mode = prefs.getString(KEY_QUICK_UNLOCK_MODE, null)
        val domain = prefs.getString(KEY_QUICK_UNLOCK_DOMAIN, null)
        return QuickUnlockEnrollment(
            enrolledQuickUnlock = enrolled,
            enrolledMode = mode,
            enrolledDomainState = domain,
        )
    }

    override fun cancella() {
        prefs.edit().clear().commit()
        if (cipherProvider is AndroidKeyStoreCipherProvider) {
            cipherProvider.deleteKey()
        }
    }
}
