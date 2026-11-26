package it.sparetimedevlabs.myschooldiary.ui.impostazioni

import it.sparetimedevlabs.myschooldiary.data.ConfigRemotaRepository
import it.sparetimedevlabs.myschooldiary.data.DiarioRepository
import it.sparetimedevlabs.myschooldiary.data.EsportaImporta
import it.sparetimedevlabs.myschooldiary.data.GestoreAlunni
import it.sparetimedevlabs.myschooldiary.data.PlatformFileGateway
import it.sparetimedevlabs.myschooldiary.data.Sincronizzatore
import it.sparetimedevlabs.myschooldiary.data.diario.SyncMeta
import it.sparetimedevlabs.myschooldiary.didup.PayloadGrezzoStore
import it.sparetimedevlabs.myschooldiary.didup.ProfiloAlunno
import it.sparetimedevlabs.myschooldiary.security.SecretStore
import it.sparetimedevlabs.myschooldiary.security.SessionStore
import it.sparetimedevlabs.myschooldiary.ui.ViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock

sealed interface ResultatoImport {
    data class Ok(val sovrascritti: Int) : ResultatoImport
    data class Rifiutato(val motivi: List<String>) : ResultatoImport
}

class ImpostazioniViewModel(
    private val repository: DiarioRepository,
    private val secretStore: SecretStore,
    private val sessionStore: SessionStore,
    private val configRemota: ConfigRemotaRepository,
    private val syncManager: Sincronizzatore? = null,
    private val payloadGrezzoStore: PayloadGrezzoStore? = null,
    val isDebug: Boolean = false,
    private val fileGateway: PlatformFileGateway? = null,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val clock: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    private val alunni: GestoreAlunni? = null
) : ViewModel(dispatcher) {

    val meta: StateFlow<SyncMeta?> = repository.meta()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Alunni dell'account (vuoto finché non noti); il cambio alunno è offerto solo se sono più di uno. */
    val alunniDisponibili: StateFlow<List<ProfiloAlunno>> =
        alunni?.alunniDisponibili ?: MutableStateFlow(emptyList())

    val alunnoAttivoId: StateFlow<String> = alunni?.alunnoAttivoId ?: MutableStateFlow("")

    private val _versioneCorrente = MutableStateFlow("")
    val versioneCorrente: StateFlow<String> = _versioneCorrente.asStateFlow()

    private val _erroreVersione = MutableStateFlow<String?>(null)
    val erroreVersione: StateFlow<String?> = _erroreVersione.asStateFlow()

    init {
        viewModelScope.launch(dispatcher) {
            _versioneCorrente.value = configRemota.versionePerHeader()
        }
    }

    suspend fun esporta(): String = withContext(dispatcher) {
        val stati = repository.tuttiStatiFatto()
        val profili = repository.profiliMateria().first()
        val orario = repository.orarioSettimana().first()
        val compitiEdit = repository.tuttiCompitiEdit()
        val compitiCustom = repository.tuttiCompitiCustom()
        val nowIso = Clock.System.now().toString()
        val attivo = alunni?.alunnoAttivo
        EsportaImporta.esporta(stati, profili, orario, compitiEdit, compitiCustom, nowIso, attivo?.alunnoId, attivo?.nominativo)
    }

    suspend fun esportaConGateway(): Boolean = withContext(dispatcher) {
        val gateway = fileGateway ?: return@withContext false
        val json = esporta()
        gateway.esportaBackup(json)
    }

    suspend fun importa(json: String): ResultatoImport = withContext(dispatcher) {
        val errori = if (alunni != null) {
            EsportaImporta.valida(json, alunni.alunnoAttivoId.value)
        } else {
            EsportaImporta.valida(json)
        }
        if (errori.isNotEmpty()) {
            return@withContext ResultatoImport.Rifiutato(errori)
        }
        val statiEsistenti = repository.tuttiStatiFatto()
        val profiliEsistenti = repository.profiliMateria().first()
        val orarioEsistente = repository.orarioSettimana().first()
        val compitiEditEsistenti = repository.tuttiCompitiEdit()
        val compitiCustomEsistenti = repository.tuttiCompitiCustom()
        val importati = EsportaImporta.importa(
            json,
            statiEsistenti,
            profiliEsistenti,
            orarioEsistente,
            compitiEditEsistenti,
            compitiCustomEsistenti
        )

        repository.salvaStatiFatto(importati.statiFatto)
        for (p in importati.profiliMateria) {
            repository.salvaProfilo(p)
        }
        for (o in importati.orario) {
            repository.salvaMateriaOrario(o)
        }
        if (importati.compitiEdit.isNotEmpty()) {
            repository.salvaCompitiEdit(importati.compitiEdit)
        }
        if (importati.compitiCustom.isNotEmpty()) {
            repository.salvaCompitiCustom(importati.compitiCustom)
        }
        ResultatoImport.Ok(
            importati.statiFatto.size +
                importati.profiliMateria.size +
                importati.orario.size +
                importati.compitiEdit.size +
                importati.compitiCustom.size
        )
    }

    suspend fun importaConGateway(): ResultatoImport? = withContext(dispatcher) {
        val gateway = fileGateway ?: return@withContext null
        val json = gateway.importaBackup() ?: return@withContext null
        importa(json)
    }

    fun leggiPayloadGrezzo(): String? = payloadGrezzoStore?.leggi()

    suspend fun salvaPayloadGrezzoConGateway(): Boolean = withContext(dispatcher) {
        val gateway = fileGateway ?: return@withContext false
        val raw = leggiPayloadGrezzo() ?: "{}"
        gateway.esportaBackup(raw, "argo_payload_grezzo.json")
    }

    fun impostaVersioneManuale(v: String): Boolean {
        val semverRegex = Regex("^\\d+\\.\\d+\\.\\d+$")
        if (!semverRegex.matches(v.trim())) {
            _erroreVersione.value = "La versione deve essere in formato semver (es. 2.1.0)"
            return false
        }
        _erroreVersione.value = null
        viewModelScope.launch(dispatcher) {
            configRemota.impostaVersioneManuale(v.trim())
            _versioneCorrente.value = configRemota.versionePerHeader()
        }
        return true
    }

    fun aggiornaVersione(nuova: String): Boolean = impostaVersioneManuale(nuova)

    fun resetVersionePredefinita() {
        viewModelScope.launch(dispatcher) {
            configRemota.cancellaVersioneManuale()
            _versioneCorrente.value = configRemota.versionePerHeader()
            _erroreVersione.value = null
        }
    }

    fun esci() = logout()

    fun logout(onCompletato: () -> Unit = {}) {
        viewModelScope.launch(dispatcher) {
            secretStore.cancella()
            sessionStore.cancella()
            alunni?.pulisci()
            configRemota.cancellaVersioneManuale()
            onCompletato()
        }
    }

    /** Cambia l'alunno attivo (i dati si aggiornano via `flatMapLatest`) e sincronizza in background. */
    fun cambiaAlunno(alunnoId: String) {
        val gestore = alunni ?: return
        if (alunnoId == gestore.alunnoAttivoId.value) return
        gestore.seleziona(alunnoId)
        sincronizzaOra()
    }

    fun sincronizzaOra() {
        if (syncManager == null) return
        viewModelScope.launch(dispatcher) {
            syncManager.sincronizza()
        }
    }
}
