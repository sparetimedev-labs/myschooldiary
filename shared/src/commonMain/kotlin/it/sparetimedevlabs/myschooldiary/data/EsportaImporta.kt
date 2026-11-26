package it.sparetimedevlabs.myschooldiary.data

import it.sparetimedevlabs.myschooldiary.data.diario.RigaCompito
import it.sparetimedevlabs.myschooldiary.data.diario.RigaCompitoEdit
import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario
import it.sparetimedevlabs.myschooldiary.data.diario.RigaStatoFatto
import it.sparetimedevlabs.myschooldiary.model.ProfiloMateria
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive

@Serializable
data class PayloadExport(
    val version: Int,
    val exportedAt: String,
    val statoFatto: List<StatoFattoExport>,
    val profiloMateria: List<ProfiloMateriaExport>,
    val orario: List<OrarioExport> = emptyList(),
    val compitoEdit: List<CompitoEditExport> = emptyList(),
    val compitoCustom: List<CompitoCustomExport> = emptyList(),
    val alunnoId: String? = null,
    val nominativo: String? = null
)

@Serializable
data class StatoFattoExport(
    val chiave: String,
    val fatto: Boolean,
    val marcatoIl: Long
)

@Serializable
data class ProfiloMateriaExport(
    val pkMateria: String,
    val materia: String,
    val icona: String?,
    val colore: Int
)

@Serializable
data class OrarioExport(
    val giorno: Int,
    val slot: Int,
    val materia: String
)

@Serializable
data class CompitoEditExport(
    val chiave: String,
    val dataConsegna: String? = null,
    val testo: String? = null,
    val modificatoIl: Long = 0L
)

@Serializable
data class CompitoCustomExport(
    val chiave: String,
    val dataConsegna: String,
    val dataAssegnazione: String,
    val pkMateria: String = "__custom__",
    val materia: String = "COMPITO PERSONALE",
    val testo: String,
    val docente: String = ""
)

data class DatiImportati(
    val statiFatto: List<RigaStatoFatto>,
    val profiliMateria: List<ProfiloMateria>,
    val orario: List<RigaOrario> = emptyList(),
    val compitiEdit: List<RigaCompitoEdit> = emptyList(),
    val compitiCustom: List<RigaCompito> = emptyList()
)

object EsportaImporta {
    const val VERSIONE_SCHEMA = 5

    private val jsonConfig = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    fun esporta(
        stati: List<RigaStatoFatto>,
        profili: List<ProfiloMateria>,
        orario: List<RigaOrario> = emptyList(),
        compitiEdit: List<RigaCompitoEdit> = emptyList(),
        compitiCustom: List<RigaCompito> = emptyList(),
        oraIso: String,
        alunnoId: String? = null,
        nominativo: String? = null
    ): String {
        val payload = PayloadExport(
            version = VERSIONE_SCHEMA,
            exportedAt = oraIso,
            statoFatto = stati.map { StatoFattoExport(it.chiave, it.fatto, it.marcatoIl) },
            profiloMateria = profili.map { ProfiloMateriaExport(it.pkMateria, it.materia, it.icona, it.colore) },
            orario = orario.map { OrarioExport(it.giorno, it.slot, it.materia) },
            compitoEdit = compitiEdit.map {
                CompitoEditExport(
                    chiave = it.chiave,
                    dataConsegna = it.dataConsegna,
                    testo = it.testo,
                    modificatoIl = it.modificatoIl
                )
            },
            compitoCustom = compitiCustom.map {
                CompitoCustomExport(
                    chiave = it.chiave,
                    dataConsegna = it.dataConsegna,
                    dataAssegnazione = it.dataAssegnazione,
                    pkMateria = it.pkMateria,
                    materia = it.materia,
                    testo = it.testo,
                    docente = it.docente
                )
            },
            alunnoId = alunnoId,
            nominativo = nominativo
        )
        return jsonConfig.encodeToString(payload)
    }

    fun esporta(
        stati: List<RigaStatoFatto>,
        profili: List<ProfiloMateria>,
        orario: List<RigaOrario>,
        compitiEdit: List<RigaCompitoEdit>,
        oraIso: String,
        alunnoId: String? = null,
        nominativo: String? = null
    ): String = esporta(stati, profili, orario, compitiEdit, emptyList(), oraIso, alunnoId, nominativo)

    fun esporta(
        stati: List<RigaStatoFatto>,
        profili: List<ProfiloMateria>,
        orario: List<RigaOrario>,
        oraIso: String,
        alunnoId: String? = null,
        nominativo: String? = null
    ): String = esporta(stati, profili, orario, emptyList(), emptyList(), oraIso, alunnoId, nominativo)

    fun valida(json: String): List<String> {
        val errori = mutableListOf<String>()
        val parsed = try {
            jsonConfig.parseToJsonElement(json)
        } catch (e: Exception) {
            return listOf("JSON non valido: ${e.message}")
        }

        if (parsed !is JsonObject) {
            return listOf("Il file deve contenere un oggetto JSON")
        }

        val versionElement = parsed["version"]?.jsonPrimitive?.intOrNull
        if (versionElement == null) {
            errori.add("Campo 'version' mancante o non valido")
        } else if (versionElement > VERSIONE_SCHEMA) {
            errori.add(
                "Versione dello schema $versionElement non supportata (versione massima: $VERSIONE_SCHEMA): " +
                    "il backup è stato creato da una versione più recente dell'app, aggiorna l'app"
            )
        } else if (versionElement < 1) {
            errori.add("Versione dello schema $versionElement non valida")
        }

        if (!parsed.containsKey("exportedAt")) {
            errori.add("Campo 'exportedAt' mancante")
        }

        if (!parsed.containsKey("statoFatto")) {
            errori.add("Array 'statoFatto' mancante")
        } else {
            val arr = try { parsed["statoFatto"]?.jsonArray } catch (_: Exception) { null }
            if (arr == null) errori.add("'statoFatto' deve essere un array")
        }

        if (!parsed.containsKey("profiloMateria")) {
            errori.add("Array 'profiloMateria' mancante")
        } else {
            val arr = try { parsed["profiloMateria"]?.jsonArray } catch (_: Exception) { null }
            if (arr == null) errori.add("'profiloMateria' deve essere un array")
        }

        if (parsed.containsKey("orario")) {
            val arr = try { parsed["orario"]?.jsonArray } catch (_: Exception) { null }
            if (arr == null) errori.add("'orario' deve essere un array")
        }

        if (parsed.containsKey("compitoEdit")) {
            val arr = try { parsed["compitoEdit"]?.jsonArray } catch (_: Exception) { null }
            if (arr == null) errori.add("'compitoEdit' deve essere un array")
        }

        if (parsed.containsKey("compitoCustom")) {
            val arr = try { parsed["compitoCustom"]?.jsonArray } catch (_: Exception) { null }
            if (arr == null) errori.add("'compitoCustom' deve essere un array")
        }

        if (errori.isEmpty()) {
            try {
                jsonConfig.decodeFromString<PayloadExport>(json)
            } catch (e: Exception) {
                errori.add("Formato del payload non valido: ${e.message}")
            }
        }

        return errori
    }

    /**
     * Valida il file e, se contiene un `alunnoId`, verifica che coincida con [alunnoAttivoId].
     * Se non esiste alcun alunno attivo l'import è rifiutato. Nessuna scrittura avviene qui.
     */
    fun valida(json: String, alunnoAttivoId: String?): List<String> {
        val errori = valida(json)
        if (errori.isNotEmpty()) return errori
        if (alunnoAttivoId.isNullOrBlank()) {
            return listOf("Nessun alunno attivo: accedi e seleziona un alunno prima di importare il backup")
        }
        val payload = jsonConfig.decodeFromString<PayloadExport>(json)
        val idFile = payload.alunnoId
        if (!idFile.isNullOrBlank() && idFile != alunnoAttivoId) {
            val chi = payload.nominativo?.takeIf { it.isNotBlank() }?.let { "all'alunno $it" } ?: "a un altro alunno"
            return listOf(
                "Il backup appartiene $chi: seleziona prima l'alunno corretto " +
                    "(Impostazioni > Cambia alunno) e riprova"
            )
        }
        return emptyList()
    }

    fun importa(
        json: String,
        stati: List<RigaStatoFatto>,
        profili: List<ProfiloMateria>,
        orario: List<RigaOrario> = emptyList(),
        compitiEdit: List<RigaCompitoEdit> = emptyList(),
        compitiCustom: List<RigaCompito> = emptyList()
    ): DatiImportati {
        val payload = jsonConfig.decodeFromString<PayloadExport>(json)

        val statiMap = stati.associateBy { it.chiave }.toMutableMap()
        for (item in payload.statoFatto) {
            statiMap[item.chiave] = RigaStatoFatto(
                chiave = item.chiave,
                fatto = item.fatto,
                marcatoIl = item.marcatoIl
            )
        }

        val profiliMap = profili.associateBy { it.pkMateria }.toMutableMap()
        for (item in payload.profiloMateria) {
            profiliMap[item.pkMateria] = ProfiloMateria(
                pkMateria = item.pkMateria,
                materia = item.materia,
                icona = item.icona,
                colore = item.colore
            )
        }

        val orarioMap = orario.associateBy { it.giorno to it.slot }.toMutableMap()
        for (item in payload.orario) {
            orarioMap[item.giorno to item.slot] = RigaOrario(
                giorno = item.giorno,
                slot = item.slot,
                materia = item.materia
            )
        }

        val compitiEditMap = compitiEdit.associateBy { it.chiave }.toMutableMap()
        for (item in payload.compitoEdit) {
            compitiEditMap[item.chiave] = RigaCompitoEdit(
                chiave = item.chiave,
                dataConsegna = item.dataConsegna,
                testo = item.testo,
                modificatoIl = item.modificatoIl
            )
        }

        val compitiCustomMap = compitiCustom.associateBy { it.chiave }.toMutableMap()
        for (item in payload.compitoCustom) {
            compitiCustomMap[item.chiave] = RigaCompito(
                chiave = item.chiave,
                dataConsegna = item.dataConsegna,
                dataAssegnazione = item.dataAssegnazione,
                pkMateria = item.pkMateria,
                materia = item.materia,
                testo = item.testo,
                docente = item.docente,
                custom = true
            )
        }

        return DatiImportati(
            statiFatto = statiMap.values.toList(),
            profiliMateria = profiliMap.values.toList(),
            orario = orarioMap.values.toList(),
            compitiEdit = compitiEditMap.values.toList(),
            compitiCustom = compitiCustomMap.values.toList()
        )
    }
}
