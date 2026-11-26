package it.sparetimedevlabs.myschooldiary.data

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import it.sparetimedevlabs.myschooldiary.data.diario.RigaAlert
import it.sparetimedevlabs.myschooldiary.data.diario.RigaCompito
import it.sparetimedevlabs.myschooldiary.data.diario.RigaCompitoEdit
import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario
import it.sparetimedevlabs.myschooldiary.data.diario.RigaProfiloMateria
import it.sparetimedevlabs.myschooldiary.data.diario.RigaStatoFatto
import it.sparetimedevlabs.myschooldiary.data.diario.SyncMeta
import it.sparetimedevlabs.myschooldiary.data.diario.aModello
import it.sparetimedevlabs.myschooldiary.design.CatalogoSprite
import it.sparetimedevlabs.myschooldiary.model.Alert
import it.sparetimedevlabs.myschooldiary.model.CompitoDiario
import it.sparetimedevlabs.myschooldiary.model.NormalizzaTesto
import it.sparetimedevlabs.myschooldiary.model.ProfiloMateria
import it.sparetimedevlabs.myschooldiary.model.SnapshotSincronizzazione
import it.sparetimedevlabs.myschooldiary.model.deduplicaProfiliMateria
import it.sparetimedevlabs.myschooldiary.data.diario.ALUNNO_PREDEFINITO
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.Clock

interface DiarioRepository {
    fun compitiPerData(data: String): Flow<List<CompitoDiario>>
    fun compitiIntervallo(da: String, a: String): Flow<List<CompitoDiario>>
    fun statiFatto(chiavi: Set<String>): Flow<Map<String, Boolean>>
    fun profiliMateria(): Flow<List<ProfiloMateria>>
    fun alertAttivi(): Flow<List<Alert>>
    fun alertRisolti(): Flow<List<Alert>>
    fun meta(): Flow<SyncMeta?>
    fun orarioSettimana(): Flow<List<RigaOrario>> = kotlinx.coroutines.flow.flowOf(emptyList())
    suspend fun applicaSnapshot(snap: SnapshotSincronizzazione): EsitoApplicazione
    suspend fun segnaFatto(chiave: String, fatto: Boolean)
    suspend fun segnaAlertLetto(chiave: String)
    suspend fun salvaProfilo(profilo: ProfiloMateria)
    suspend fun aggiornaMeta(meta: SyncMeta)
    suspend fun salvaAlerts(alerts: List<Alert>)
    suspend fun tuttiStatiFatto(): List<RigaStatoFatto>
    suspend fun salvaStatiFatto(stati: List<RigaStatoFatto>)
    suspend fun salvaMateriaOrario(riga: RigaOrario) {}
    suspend fun eliminaMateriaOrario(giorno: Int, slot: Int) {}
    suspend fun sovrascriviOrario(righe: List<RigaOrario>) {}
    suspend fun spostaCompito(chiave: String, nuovaData: String) {}
    suspend fun ripristinaCompito(chiave: String) {}
    suspend fun inserisciCompitoCustom(dataConsegna: String, testo: String): String = ""
    suspend fun eliminaCompitoCustom(chiave: String) {}
    suspend fun tuttiCompitiEdit(): List<RigaCompitoEdit> = emptyList()
    suspend fun salvaCompitiEdit(edits: List<RigaCompitoEdit>) {}
    suspend fun tuttiCompitiCustom(): List<RigaCompito> = emptyList()
    suspend fun salvaCompitiCustom(compiti: List<RigaCompito>) {}
}

sealed interface EsitoApplicazione {
    data object Applicato : EsitoApplicazione
    data object Rifiutato : EsitoApplicazione
}

/**
 * Repository Room partizionato per alunno: tutte le letture osservano [alunnoAttivoId] tramite
 * `flatMapLatest` e tutte le scritture sono marcate con l'alunno attivo al momento della chiamata.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RoomDiarioRepository(
    private val db: DiarioDatabase,
    private val alunnoAttivoId: StateFlow<String> = MutableStateFlow(ALUNNO_PREDEFINITO),
) : DiarioRepository {

    private val compitoDao = db.compitoDao()
    private val profiloDao = db.profiloMateriaDao()
    private val statoFattoDao = db.statoFattoDao()
    private val alertDao = db.alertDao()
    private val syncMetaDao = db.syncMetaDao()
    private val orarioDao = db.orarioDao()
    private val compitoEditDao = db.compitoEditDao()
    private val customKeyMutex = Mutex()
    private var customKeyCounter = 0L

    private val alunno: String get() = alunnoAttivoId.value

    private fun <T> perAlunno(block: (String) -> Flow<T>): Flow<T> = alunnoAttivoId.flatMapLatest(block)

    override fun compitiPerData(data: String): Flow<List<CompitoDiario>> =
        perAlunno { compitoDao.compitiPerData(it, data) }

    override fun compitiIntervallo(da: String, a: String): Flow<List<CompitoDiario>> =
        perAlunno { compitoDao.compitiIntervallo(it, da, a) }

    override fun statiFatto(chiavi: Set<String>): Flow<Map<String, Boolean>> =
        perAlunno { statoFattoDao.statiFatto(it, chiavi) }

    override fun profiliMateria(): Flow<List<ProfiloMateria>> =
        perAlunno { profiloDao.profili(it) }.map { deduplicaProfiliMateria(it) }

    override fun alertAttivi(): Flow<List<Alert>> = perAlunno { alertDao.attivi(it) }

    override fun orarioSettimana(): Flow<List<RigaOrario>> = perAlunno { orarioDao.orarioSettimana(it) }

    override suspend fun salvaMateriaOrario(riga: RigaOrario) =
        orarioDao.upsertMateria(riga.copy(alunnoId = alunno))

    override suspend fun eliminaMateriaOrario(giorno: Int, slot: Int) =
        orarioDao.eliminaMateria(alunno, giorno, slot)

    override suspend fun sovrascriviOrario(righe: List<RigaOrario>) {
        val id = alunno
        db.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                orarioDao.svuotaOrario(id)
                if (righe.isNotEmpty()) {
                    orarioDao.upsertMaterie(righe.map { it.copy(alunnoId = id) })
                }
            }
        }
    }

    override fun alertRisolti(): Flow<List<Alert>> = perAlunno { alertDao.risolti(it) }

    override fun meta(): Flow<SyncMeta?> = perAlunno { syncMetaDao.osservaMeta(it) }

    override suspend fun applicaSnapshot(snap: SnapshotSincronizzazione): EsitoApplicazione {
        val id = alunno
        return db.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                if (snap.compiti.isEmpty() && compitoDao.contaCompitiSincronizzati(id) > 0) {
                    EsitoApplicazione.Rifiutato
                } else {
                    val chiaviSnapshot = snap.compiti.map { it.chiave }
                    compitoDao.upsertCompiti(snap.compiti.map { it.aRiga(id) })
                    compitoDao.eliminaCompitiAssenti(id, chiaviSnapshot)
                    statoFattoDao.eliminaStatiOrfani(id)
                    compitoEditDao.eliminaEditOrfani(id)
                    val pksSnapshot = snap.materie.map { it.pkMateria }.toSet()
                    val nomiNormSnapshot = snap.materie
                        .map { NormalizzaTesto.normalizza(it.materia) }
                        .toSet()
                    val esistenti = profiloDao.tuttiProfili(id)
                    val esistentiMap = esistenti.associateBy { it.pkMateria }
                    val giaNote = esistentiMap.keys
                    val profiliPerNome = deduplicaProfiliMateria(esistenti.map { it.aModello() })
                        .associateBy { NormalizzaTesto.normalizza(it.materia) }
                        .toMutableMap()
                    var usati = esistenti
                        .filter {
                            it.pkMateria in pksSnapshot ||
                                NormalizzaTesto.normalizza(it.materia) in nomiNormSnapshot
                        }
                        .map { it.colore }
                        .toSet()
                    snap.materie
                        .filter { it.pkMateria !in giaNote }
                        .forEach { materia ->
                            val nomeNorm = NormalizzaTesto.normalizza(materia.materia)
                            val esistentePerNome = profiliPerNome[nomeNorm]
                            val iconaAutomatica = CatalogoSprite.trovaIconaPerMateria(materia.materia)?.nome
                            val colore = esistentePerNome?.colore ?: AssegnazionePalette.prossimoColore(usati)
                            val icona = esistentePerNome?.icona ?: iconaAutomatica
                            val nuovaRiga = RigaProfiloMateria(
                                pkMateria = materia.pkMateria,
                                materia = materia.materia,
                                icona = icona,
                                colore = colore,
                                alunnoId = id
                            )
                            profiloDao.upsertProfilo(nuovaRiga)
                            usati = usati + colore
                            if (esistentePerNome == null || (esistentePerNome.icona == null && icona != null)) {
                                profiliPerNome[nomeNorm] = nuovaRiga.aModello()
                            }
                        }
                    snap.materie
                        .filter { it.pkMateria in giaNote }
                        .forEach { materia ->
                            val esistente = esistentiMap[materia.pkMateria]
                            if (esistente != null && esistente.icona == null) {
                                val nomeNorm = NormalizzaTesto.normalizza(materia.materia)
                                val iconaDaRiusare = profiliPerNome[nomeNorm]?.icona
                                    ?: CatalogoSprite.trovaIconaPerMateria(materia.materia)?.nome
                                if (iconaDaRiusare != null) {
                                    val aggiornata = esistente.copy(icona = iconaDaRiusare)
                                    profiloDao.upsertProfilo(aggiornata)
                                    if (profiliPerNome[nomeNorm]?.icona == null) {
                                        profiliPerNome[nomeNorm] = aggiornata.aModello()
                                    }
                                }
                            }
                        }
                    EsitoApplicazione.Applicato
                }
            }
        }
    }

    override suspend fun segnaFatto(chiave: String, fatto: Boolean) {
        statoFattoDao.upsertStato(
            RigaStatoFatto(
                chiave = chiave,
                fatto = fatto,
                marcatoIl = Clock.System.now().toEpochMilliseconds(),
                alunnoId = alunno
            )
        )
    }

    override suspend fun segnaAlertLetto(chiave: String) {
        alertDao.segnaLetto(alunno, chiave)
    }

    override suspend fun salvaProfilo(profilo: ProfiloMateria) {
        val id = alunno
        val nomeNormalizzato = NormalizzaTesto.normalizza(profilo.materia)
        db.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                profiloDao.upsertProfilo(profilo.aRiga(id))
                profiloDao.tuttiProfili(id)
                    .filter {
                        it.pkMateria != profilo.pkMateria &&
                            NormalizzaTesto.normalizza(it.materia) == nomeNormalizzato &&
                            (it.icona != profilo.icona || it.colore != profilo.colore)
                    }
                    .forEach { altra ->
                        profiloDao.upsertProfilo(
                            altra.copy(icona = profilo.icona, colore = profilo.colore)
                        )
                    }
            }
        }
    }

    override suspend fun aggiornaMeta(meta: SyncMeta) {
        syncMetaDao.upsertMeta(meta.copy(alunnoId = alunno))
    }

    override suspend fun salvaAlerts(alerts: List<Alert>) {
        val id = alunno
        for (alert in alerts) {
            alertDao.upsertAlert(alert.aRiga(id))
        }
    }

    override suspend fun tuttiStatiFatto(): List<RigaStatoFatto> =
        statoFattoDao.tuttiStati(alunno)

    override suspend fun salvaStatiFatto(stati: List<RigaStatoFatto>) {
        val id = alunno
        statoFattoDao.upsertStati(stati.map { it.copy(alunnoId = id) })
    }

    override suspend fun spostaCompito(chiave: String, nuovaData: String) {
        val id = alunno
        val orig = compitoDao.trovaPerChiave(id, chiave) ?: return
        if (orig.custom) {
            if (orig.dataConsegna != nuovaData) {
                compitoDao.aggiornaDataConsegnaCustom(id, chiave, nuovaData)
            }
            return
        }
        val editEsistente = compitoEditDao.trovaPerChiave(id, chiave)
        val dataConsegnaEffettiva = if (nuovaData == orig.dataConsegna) null else nuovaData
        val testoEffettivo = editEsistente?.testo

        if (dataConsegnaEffettiva == null && testoEffettivo == null) {
            compitoEditDao.eliminaEdit(id, chiave)
        } else {
            compitoEditDao.upsertEdit(
                RigaCompitoEdit(
                    chiave = chiave,
                    alunnoId = id,
                    dataConsegna = dataConsegnaEffettiva,
                    testo = testoEffettivo,
                    modificatoIl = Clock.System.now().toEpochMilliseconds()
                )
            )
        }
    }

    override suspend fun ripristinaCompito(chiave: String) {
        compitoEditDao.eliminaEdit(alunno, chiave)
    }

    override suspend fun inserisciCompitoCustom(dataConsegna: String, testo: String): String {
        val testoPulito = testo.trim()
        if (testoPulito.isEmpty()) return ""
        val id = alunno
        val seq = customKeyMutex.withLock { ++customKeyCounter }
        val chiave = "custom_${Clock.System.now().toEpochMilliseconds()}_$seq"
        compitoDao.upsertCompito(
            RigaCompito(
                chiave = chiave,
                dataConsegna = dataConsegna,
                dataAssegnazione = dataConsegna,
                pkMateria = "__custom__",
                materia = "COMPITO PERSONALE",
                testo = testoPulito,
                docente = "",
                alunnoId = id,
                custom = true
            )
        )
        return chiave
    }

    override suspend fun eliminaCompitoCustom(chiave: String) {
        val id = alunno
        db.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                compitoDao.eliminaCompitoCustom(id, chiave)
                compitoEditDao.eliminaEdit(id, chiave)
                statoFattoDao.eliminaStato(id, chiave)
            }
        }
    }

    override suspend fun tuttiCompitiEdit(): List<RigaCompitoEdit> =
        compitoEditDao.tuttiEdit(alunno)

    override suspend fun salvaCompitiEdit(edits: List<RigaCompitoEdit>) {
        val id = alunno
        compitoEditDao.upsertEdits(edits.map { it.copy(alunnoId = id) })
    }

    override suspend fun tuttiCompitiCustom(): List<RigaCompito> =
        compitoDao.tuttiCompitiCustom(alunno)

    override suspend fun salvaCompitiCustom(compiti: List<RigaCompito>) {
        if (compiti.isEmpty()) return
        val id = alunno
        compitoDao.upsertCompiti(compiti.map { it.copy(alunnoId = id, custom = true) })
    }
}

private fun Alert.aRiga(alunnoId: String) = RigaAlert(
    chiave = chiave,
    tipo = tipo,
    materia = materia,
    docente = docente,
    dataLezione = dataLezione,
    testo = testo,
    sorteggiatoIl = sorteggiatoIl,
    risoltoIl = risoltoIl,
    letto = if (letto) 1 else 0,
    alunnoId = alunnoId
)

private fun CompitoDiario.aRiga(alunnoId: String) = RigaCompito(
    chiave = chiave,
    dataConsegna = dataConsegna,
    dataAssegnazione = dataAssegnazione,
    pkMateria = pkMateria,
    materia = materia,
    testo = testo,
    docente = docente,
    alunnoId = alunnoId,
    custom = custom
)

private fun ProfiloMateria.aRiga(alunnoId: String) = RigaProfiloMateria(
    pkMateria = pkMateria,
    materia = materia,
    icona = icona,
    colore = colore,
    alunnoId = alunnoId
)
