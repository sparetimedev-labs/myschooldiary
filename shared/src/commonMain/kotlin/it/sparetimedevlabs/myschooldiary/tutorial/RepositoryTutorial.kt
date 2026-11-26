package it.sparetimedevlabs.myschooldiary.tutorial

import it.sparetimedevlabs.myschooldiary.data.DiarioRepository
import it.sparetimedevlabs.myschooldiary.data.EsitoApplicazione
import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario
import it.sparetimedevlabs.myschooldiary.data.diario.RigaStatoFatto
import it.sparetimedevlabs.myschooldiary.data.diario.SyncMeta
import it.sparetimedevlabs.myschooldiary.model.Alert
import it.sparetimedevlabs.myschooldiary.model.ChiaveCompito
import it.sparetimedevlabs.myschooldiary.model.CompitoDiario
import it.sparetimedevlabs.myschooldiary.model.ProfiloMateria
import it.sparetimedevlabs.myschooldiary.model.SnapshotSincronizzazione
import it.sparetimedevlabs.myschooldiary.model.TipoAlert
import it.sparetimedevlabs.myschooldiary.model.domaniScolastico
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class MateriaTutorial(
    val pk: String,
    val nome: String,
    val colore: String,
    val icona: String? = null
)

@Serializable
data class CompitoTutorial(
    val pkMateria: String,
    val testo: String,
    val docente: String,
    val giornoRelativo: Int,
    val fatto: Boolean = false
)

@Serializable
data class RigaOrarioTutorial(
    val giorno: Int,
    val slot: Int,
    val materia: String
)

@Serializable
data class AlertTutorial(
    val tipo: String,
    val materia: String = "",
    val docente: String = "",
    val dataLezione: String = "",
    val testo: String,
    val letto: Boolean = false
)

@Serializable
data class DatiTutorial(
    val materie: List<MateriaTutorial> = emptyList(),
    val compiti: List<CompitoTutorial> = emptyList(),
    val orario: List<RigaOrarioTutorial> = emptyList(),
    val alert: List<AlertTutorial> = emptyList()
) {
    companion object {
        val VUOTO = DatiTutorial()
        private val jsonParser = Json { ignoreUnknownKeys = true }

        fun parse(json: String): DatiTutorial {
            val trimmed = json.trim()
            require(trimmed.isNotEmpty()) { "Il JSON dei dati tutorial non può essere vuoto" }

            return try {
                if (!trimmed.startsWith("{")) {
                    throw IllegalArgumentException("Formato JSON dei dati tutorial non valido: atteso un oggetto JSON '{'")
                }
                val dati = jsonParser.decodeFromString<DatiTutorial>(trimmed)
                validaDati(dati)
                dati
            } catch (e: Exception) {
                if (e is IllegalArgumentException) throw e
                throw IllegalArgumentException("Errore durante il parsing dei dati tutorial: ${e.message}", e)
            }
        }

        private fun validaDati(dati: DatiTutorial) {
            for (materia in dati.materie) {
                require(materia.pk.isNotBlank()) { "Materia con campo 'pk' vuoto o mancante" }
                require(materia.nome.isNotBlank()) { "Materia '${materia.pk}' con campo 'nome' vuoto o mancante" }
                require(materia.colore.isNotBlank()) { "Materia '${materia.pk}' con campo 'colore' vuoto o mancante" }
                parseColoreHex(materia.colore)
            }
            for (compito in dati.compiti) {
                require(compito.pkMateria.isNotBlank()) { "Compito con campo 'pkMateria' vuoto o mancante" }
                require(compito.testo.isNotBlank()) { "Compito di '${compito.pkMateria}' con campo 'testo' vuoto o mancante" }
                require(compito.docente.isNotBlank()) { "Compito di '${compito.pkMateria}' con campo 'docente' vuoto o mancante" }
            }
            for (riga in dati.orario) {
                require(riga.giorno in 1..7) { "Giorno orario non valido: ${riga.giorno}" }
                require(riga.slot >= 1) { "Slot orario non valido: ${riga.slot}" }
                require(riga.materia.isNotBlank()) { "Riga orario con 'materia' vuota" }
            }
            for (alert in dati.alert) {
                require(alert.tipo.isNotBlank()) { "Alert con 'tipo' vuoto o mancante" }
                require(alert.testo.isNotBlank()) { "Alert con 'testo' vuoto o mancante" }
            }
        }

        @OptIn(org.jetbrains.compose.resources.ExperimentalResourceApi::class)
        suspend fun carica(): DatiTutorial {
            val bytes = myschooldiary.shared.generated.resources.Res.readBytes("files/tutorial_dati.json")
            return parse(bytes.decodeToString())
        }
    }
}

internal fun parseColoreHex(hex: String): Int {
    val pulito = hex.trim().removePrefix("#").removePrefix("0x").removePrefix("0X")
    return when (pulito.length) {
        6 -> (0xFF000000.toLong() or pulito.toLong(16)).toInt()
        8 -> pulito.toLong(16).toInt()
        else -> throw IllegalArgumentException("Colore hex non valido: '$hex'. Atteso formato #RRGGBB o #AARRGGBB.")
    }
}

/**
 * Repository finto in memoria per la modalità tutorial.
 * Implementa [DiarioRepository] con StateFlow in memoria e non tocca mai Room o SQLite.
 */
class RepositoryTutorial(
    val dati: DatiTutorial,
    val oggi: LocalDate = domaniScolastico()
) : DiarioRepository {

    private val materieMap = dati.materie.associateBy { it.pk }

    private val profiliIniziali = dati.materie.map { m ->
        ProfiloMateria(
            pkMateria = m.pk,
            materia = m.nome,
            icona = m.icona,
            colore = parseColoreHex(m.colore)
        )
    }

    private val compitiIniziali = dati.compiti.map { c ->
        val dataConsegna = oggi.plus(c.giornoRelativo, DateTimeUnit.DAY).toString()
        val dataAssegnazione = oggi.minus(1, DateTimeUnit.DAY).toString()
        val materiaNome = materieMap[c.pkMateria]?.nome ?: c.pkMateria
        val chiave = ChiaveCompito.calcola(dataAssegnazione, c.pkMateria, c.testo)
        CompitoDiario(
            chiave = chiave,
            dataConsegna = dataConsegna,
            dataAssegnazione = dataAssegnazione,
            pkMateria = c.pkMateria,
            materia = materiaNome,
            testo = c.testo,
            docente = c.docente
        )
    }

    private val statiIniziali = buildMap {
        for (c in dati.compiti) {
            val dataAssegnazione = oggi.minus(1, DateTimeUnit.DAY).toString()
            val chiave = ChiaveCompito.calcola(dataAssegnazione, c.pkMateria, c.testo)
            put(chiave, c.fatto)
        }
    }

    private val orarioIniziale = dati.orario.map { o ->
        RigaOrario(giorno = o.giorno, slot = o.slot, materia = o.materia)
    }

    private val nowEpoch = Clock.System.now().toEpochMilliseconds()

    private val alertsIniziali = dati.alert.mapIndexed { index, a ->
        val tipoAlert = when (a.tipo.trim().uppercase()) {
            "COMPITO_SENZA_SCADENZA" -> TipoAlert.COMPITO_SENZA_SCADENZA
            "SESSIONE_SCADUTA" -> TipoAlert.SESSIONE_SCADUTA
            "ERRORE_SINCRO" -> TipoAlert.ERRORE_SINCRO
            else -> TipoAlert.COMPITO_SENZA_SCADENZA
        }
        val chiave = "alert_tutorial_${index + 1}_${tipoAlert.name.lowercase()}"
        Alert(
            chiave = chiave,
            tipo = tipoAlert,
            materia = a.materia,
            docente = a.docente,
            dataLezione = a.dataLezione,
            testo = a.testo,
            sorteggiatoIl = nowEpoch,
            risoltoIl = null,
            letto = a.letto
        )
    }

    private val _compiti = MutableStateFlow(compitiIniziali)
    private val _statiFatto = MutableStateFlow(statiIniziali)
    private val _profili = MutableStateFlow(profiliIniziali)
    private val _orario = MutableStateFlow(orarioIniziale)
    private val _alerts = MutableStateFlow(alertsIniziali)
    private val _meta = MutableStateFlow<SyncMeta?>(
        SyncMeta(
            ultimoTentativo = nowEpoch,
            ultimoSuccesso = nowEpoch,
            ultimoErrore = null,
            versioneClientArgo = "tutorial"
        )
    )

    override fun compitiPerData(data: String): Flow<List<CompitoDiario>> =
        _compiti.map { list -> list.filter { it.dataConsegna == data } }

    override fun compitiIntervallo(da: String, a: String): Flow<List<CompitoDiario>> =
        _compiti.map { list -> list.filter { it.dataConsegna in da..a } }

    override fun statiFatto(chiavi: Set<String>): Flow<Map<String, Boolean>> =
        _statiFatto.map { map -> map.filterKeys { it in chiavi } }

    override fun profiliMateria(): Flow<List<ProfiloMateria>> = _profili.asStateFlow()

    override fun alertAttivi(): Flow<List<Alert>> =
        _alerts.map { list -> list.filter { it.risoltoIl == null } }

    override fun alertRisolti(): Flow<List<Alert>> =
        _alerts.map { list -> list.filter { it.risoltoIl != null } }

    override fun meta(): Flow<SyncMeta?> = _meta.asStateFlow()

    override fun orarioSettimana(): Flow<List<RigaOrario>> =
        _orario.map { list -> list.sortedWith(compareBy({ it.giorno }, { it.slot })) }

    override suspend fun applicaSnapshot(snap: SnapshotSincronizzazione): EsitoApplicazione =
        EsitoApplicazione.Applicato

    override suspend fun segnaFatto(chiave: String, fatto: Boolean) {
        _statiFatto.update { it + (chiave to fatto) }
    }

    override suspend fun segnaAlertLetto(chiave: String) {
        _alerts.update { list ->
            list.map { if (it.chiave == chiave) it.copy(letto = true) else it }
        }
    }

    override suspend fun salvaProfilo(profilo: ProfiloMateria) {
        _profili.update { list ->
            val idx = list.indexOfFirst { it.pkMateria == profilo.pkMateria }
            if (idx >= 0) list.toMutableList().apply { set(idx, profilo) } else list + profilo
        }
    }

    override suspend fun aggiornaMeta(meta: SyncMeta) {
        _meta.value = meta
    }

    override suspend fun salvaAlerts(alerts: List<Alert>) {
        _alerts.value = alerts
    }

    override suspend fun tuttiStatiFatto(): List<RigaStatoFatto> {
        val now = Clock.System.now().toEpochMilliseconds()
        return _statiFatto.value.map { (chiave, fatto) ->
            RigaStatoFatto(chiave = chiave, fatto = fatto, marcatoIl = now)
        }
    }

    override suspend fun salvaStatiFatto(stati: List<RigaStatoFatto>) {
        _statiFatto.update { current ->
            current + stati.associate { it.chiave to it.fatto }
        }
    }
}

class SyncManagerTutorial : it.sparetimedevlabs.myschooldiary.data.Sincronizzatore {
    override suspend fun sincronizza(): it.sparetimedevlabs.myschooldiary.data.EsitoSincronizzazione {
        return it.sparetimedevlabs.myschooldiary.data.EsitoSincronizzazione.Ok(
            snap = SnapshotSincronizzazione(emptyList(), emptyList(), emptySet()),
            versioneUsata = "tutorial"
        )
    }
}
