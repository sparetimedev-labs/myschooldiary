package it.sparetimedevlabs.myschooldiary.data

import it.sparetimedevlabs.myschooldiary.didup.ArgoConfig
import it.sparetimedevlabs.myschooldiary.didup.FornitoreVersioneArgo
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ConfigRemotaRepository(
    private val storage: KeyValueStorage,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : FornitoreVersioneArgo {

    override suspend fun versionePerHeader(): String = try {
        withContext(dispatcher) {
            val manuale = storage.getString(CHIAVE_VERSIONE_MANUALE, null)
            when {
                manuale != null && SEMVER.matches(manuale) -> manuale
                else -> ArgoConfig.DEFAULT.clientVersion
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        ArgoConfig.DEFAULT.clientVersion
    }

    fun impostaVersioneManuale(versione: String) {
        if (!SEMVER.matches(versione)) return
        storage.putString(CHIAVE_VERSIONE_MANUALE, versione)
    }

    fun cancellaVersioneManuale() {
        storage.remove(CHIAVE_VERSIONE_MANUALE)
    }

    companion object {
        private val SEMVER = Regex("\\d+\\.\\d+\\.\\d+")
        const val CHIAVE_VERSIONE_MANUALE = "manual_argo_client_version"
    }
}
