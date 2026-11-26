package it.sparetimedevlabs.myschooldiary.data

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

class AndroidPlatformFileGateway(
    private val context: Context
) : PlatformFileGateway {

    private val nextRequestKey = AtomicInteger(0)

    override suspend fun esportaBackup(json: String, nomeFilePredefinito: String): Boolean {
        val activity = context as? ComponentActivity
        if (activity != null) {
            try {
                val uri = scegliUriCreazioneDocumento(activity, nomeFilePredefinito)
                if (uri == null) return false
                return withContext(Dispatchers.IO) {
                    try {
                        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                            it.write(json)
                        } != null
                    } catch (_: Exception) {
                        false
                    }
                }
            } catch (_: ActivityNotFoundException) {
                return condividiFileJson(json, nomeFilePredefinito)
            } catch (_: Exception) {
                return false
            }
        }
        return condividiFileJson(json, nomeFilePredefinito)
    }

    private fun condividiFileJson(json: String, nomeFilePredefinito: String): Boolean {
        return try {
            val file = File(context.cacheDir, nomeFilePredefinito)
            file.writeText(json)
            val authority = "${context.packageName}.fileprovider"
            val uri = FileProvider.getUriForFile(context, authority, file)
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = ClipData.newRawUri(nomeFilePredefinito, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, "Esporta backup")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }

    override suspend fun importaBackup(): String? {
        val activity = context as? ComponentActivity ?: return null
        return try {
            val uri = scegliUriAperturaDocumento(activity) ?: return null
            withContext(Dispatchers.IO) {
                leggiTestoDaUri(uri.toString())
            }
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun scegliUriCreazioneDocumento(
        activity: ComponentActivity,
        nomeFilePredefinito: String
    ): Uri? = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { continuation ->
            val key = "myschooldiary_export_${nextRequestKey.incrementAndGet()}"
            var launcher: ActivityResultLauncher<String>? = null
            launcher = activity.activityResultRegistry.register(
                key,
                ActivityResultContracts.CreateDocument("application/json")
            ) { uri: Uri? ->
                launcher?.unregister()
                if (continuation.isActive) {
                    continuation.resume(uri)
                }
            }
            continuation.invokeOnCancellation {
                launcher.unregister()
            }
            try {
                launcher.launch(nomeFilePredefinito)
            } catch (e: Exception) {
                launcher.unregister()
                if (continuation.isActive) {
                    throw e
                }
            }
        }
    }

    private suspend fun scegliUriAperturaDocumento(
        activity: ComponentActivity
    ): Uri? = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { continuation ->
            val key = "myschooldiary_import_${nextRequestKey.incrementAndGet()}"
            var launcher: ActivityResultLauncher<Array<String>>? = null
            launcher = activity.activityResultRegistry.register(
                key,
                ActivityResultContracts.OpenDocument()
            ) { uri: Uri? ->
                launcher?.unregister()
                if (continuation.isActive) {
                    continuation.resume(uri)
                }
            }
            continuation.invokeOnCancellation {
                launcher.unregister()
            }
            try {
                launcher.launch(arrayOf("application/json", "text/plain", "application/octet-stream", "*/*"))
            } catch (e: Exception) {
                launcher.unregister()
                if (continuation.isActive) {
                    throw e
                }
            }
        }
    }

    override suspend fun condividiOrario(orario: List<RigaOrario>, nomeFile: String): Boolean {
        return try {
            val json = CondivisioneOrario.serializza(orario)
            val file = File(context.cacheDir, nomeFile)
            file.writeText(json)
            val authority = "${context.packageName}.fileprovider"
            val contentUri = FileProvider.getUriForFile(context, authority, file)

            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/octet-stream"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                clipData = ClipData.newRawUri(nomeFile, contentUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(sendIntent, "Invia orario")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }

    override suspend fun leggiTestoDaUri(uriString: String): String? {
        return try {
            val uri = Uri.parse(uriString)
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        } catch (_: Exception) {
            null
        }
    }
}
