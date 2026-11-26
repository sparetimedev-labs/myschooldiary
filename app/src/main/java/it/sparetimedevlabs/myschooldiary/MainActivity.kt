package it.sparetimedevlabs.myschooldiary

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import it.sparetimedevlabs.myschooldiary.data.AndroidKeyValueStorage
import it.sparetimedevlabs.myschooldiary.data.AndroidPlatformFileGateway
import it.sparetimedevlabs.myschooldiary.data.createAndroidDiarioDatabase
import it.sparetimedevlabs.myschooldiary.di.AppContainer
import it.sparetimedevlabs.myschooldiary.di.DefaultPlatformDependencies
import it.sparetimedevlabs.myschooldiary.didup.PayloadGrezzoStore
import it.sparetimedevlabs.myschooldiary.security.AndroidPromptCoordinator
import it.sparetimedevlabs.myschooldiary.security.AndroidPromptResult
import it.sparetimedevlabs.myschooldiary.security.AndroidSecretStore
import it.sparetimedevlabs.myschooldiary.security.AndroidSessionStore
import it.sparetimedevlabs.myschooldiary.ui.AppRoot
import java.io.File
import javax.crypto.Cipher
import kotlin.coroutines.resume
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine

class MainActivity : FragmentActivity() {

    private lateinit var container: AppContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val database = createAndroidDiarioDatabase(applicationContext)
        val storagePrefs = getSharedPreferences("myschooldiary_prefs", MODE_PRIVATE)
        val keyValueStorage = AndroidKeyValueStorage(storagePrefs)

        val sessionPrefs = getSharedPreferences(AndroidSecretStore.FILE_SESSION_PREFS, MODE_PRIVATE)
        val sessionStore = AndroidSessionStore(sessionPrefs)

        val secretPrefs = getSharedPreferences(AndroidSecretStore.FILE_SECRET_PREFS, MODE_PRIVATE)
        val secretStore = AndroidSecretStore(
            context = applicationContext,
            secretPrefs = secretPrefs,
            sessionPrefs = sessionPrefs,
            sessionStore = sessionStore,
            promptCoordinator = ActivityPromptCoordinator(this)
        )

        val fileGateway = AndroidPlatformFileGateway(this)
        val rawPayloadFile = File(cacheDir, "ultimo_payload_grezzo.json")
        val payloadStore = PayloadGrezzoStore(
            debug = BuildConfig.DEBUG,
            saver = { body -> rawPayloadFile.writeText(body) },
            reader = { if (rawPayloadFile.exists()) rawPayloadFile.readText() else null }
        )

        val platformDependencies = DefaultPlatformDependencies(
            database = database,
            storage = keyValueStorage,
            sessionStore = sessionStore,
            secretStore = secretStore,
            fileGateway = fileGateway,
            payloadGrezzoStore = payloadStore,
            isDebug = BuildConfig.DEBUG
        )

        container = AppContainer(platformDependencies)

        if (savedInstanceState == null) {
            gestisciIntentOrario(intent)
        }

        val schermataIniziale = if (intent.getStringExtra("schermata") == "tutorial") {
            it.sparetimedevlabs.myschooldiary.ui.navigazione.Schermata.Tutorial
        } else null

        setContent {
            AppRoot(
                container = container,
                durataSplashMs = if (savedInstanceState != null) 0L else 1500L,
                schermataIniziale = schermataIniziale
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        gestisciIntentOrario(intent)
    }

    private fun gestisciIntentOrario(intent: Intent?) {
        val uri = estraiUriFileOrario(intent) ?: return
        intent?.action = null
        intent?.data = null
        intent?.removeExtra(Intent.EXTRA_STREAM)
        lifecycleScope.launch {
            try {
                val json = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                container.incomingOrarioFlow.emit(json.orEmpty())
            } catch (_: Exception) {
                container.incomingOrarioFlow.emit("")
            }
        }
    }

    private fun estraiUriFileOrario(intent: Intent?): Uri? {
        if (intent == null) return null
        val action = intent.action
        if (action != Intent.ACTION_VIEW && action != Intent.ACTION_SEND) {
            return null
        }
        val streamUri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
        val clipUri = intent.clipData?.let { if (it.itemCount > 0) it.getItemAt(0)?.uri else null }
        return if (action == Intent.ACTION_SEND) {
            streamUri ?: intent.data ?: clipUri
        } else {
            intent.data ?: streamUri ?: clipUri
        }
    }
}

private class ActivityPromptCoordinator(
    private val activity: FragmentActivity
) : AndroidPromptCoordinator {

    override suspend fun authenticateWithCrypto(cipher: Cipher): AndroidPromptResult =
        suspendCancellableCoroutine { continuation ->
            val executor = ContextCompat.getMainExecutor(activity)
            val promptInfo = BiometricPrompt.PromptInfo.Builder()
                .setTitle("SBLOCCA DIARIO")
                .setSubtitle("Usa impronta o PIN per rientrare su Argo")
                .apply {
                    if (Build.VERSION.SDK_INT >= 30) {
                        setAllowedAuthenticators(
                            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                                BiometricManager.Authenticators.DEVICE_CREDENTIAL
                        )
                    } else {
                        setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                        setNegativeButtonText("Annulla")
                    }
                }
                .build()

            val prompt = BiometricPrompt(
                activity,
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        if (continuation.isActive) {
                            continuation.resume(AndroidPromptResult.Success(result.cryptoObject?.cipher))
                        }
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        if (continuation.isActive) {
                            val outcome = when (errorCode) {
                                BiometricPrompt.ERROR_USER_CANCELED,
                                BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                                BiometricPrompt.ERROR_CANCELED -> AndroidPromptResult.Cancelled

                                BiometricPrompt.ERROR_LOCKOUT,
                                BiometricPrompt.ERROR_LOCKOUT_PERMANENT -> AndroidPromptResult.LockedOut

                                BiometricPrompt.ERROR_NO_BIOMETRICS,
                                BiometricPrompt.ERROR_HW_NOT_PRESENT,
                                BiometricPrompt.ERROR_HW_UNAVAILABLE -> AndroidPromptResult.NotAvailable

                                else -> AndroidPromptResult.Failure(errorCode, errString.toString())
                            }
                            continuation.resume(outcome)
                        }
                    }
                }
            )

            prompt.authenticate(promptInfo, BiometricPrompt.CryptoObject(cipher))
        }

    override suspend fun authenticateWithLegacyPin(): AndroidPromptResult =
        suspendCancellableCoroutine { continuation ->
            continuation.resume(AndroidPromptResult.NotAvailable)
        }
}