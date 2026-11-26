package it.sparetimedevlabs.myschooldiary.data

import it.sparetimedevlabs.myschooldiary.didup.ProfiloAlunno
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Stato persistente dell'alunno attivo e dell'elenco alunni dell'account.
 *
 * Su storage locale vengono salvate solo le informazioni anagrafiche (mai token o opzioni Argo);
 * i profili completi di token restano in memoria finché non vengono riletti da `/login`.
 */
class GestoreAlunni(private val storage: KeyValueStorage) {

    private val json = Json { ignoreUnknownKeys = true }

    private val _alunnoAttivoId = MutableStateFlow(storage.getString(KEY_ATTIVO).orEmpty())

    /** Alunno attivo; stringa vuota se nessun alunno è stato ancora selezionato. */
    val alunnoAttivoId: StateFlow<String> = _alunnoAttivoId.asStateFlow()

    private val _alunniDisponibili = MutableStateFlow(carica())
    val alunniDisponibili: StateFlow<List<ProfiloAlunno>> = _alunniDisponibili.asStateFlow()

    val alunnoAttivo: ProfiloAlunno?
        get() = _alunniDisponibili.value.firstOrNull { it.alunnoId == _alunnoAttivoId.value }

    fun aggiornaDisponibili(profili: List<ProfiloAlunno>) {
        _alunniDisponibili.value = profili
        storage.putString(KEY_LISTA, json.encodeToString(profili.map { it.senzaSegreti() }))
    }

    fun seleziona(alunnoId: String) {
        storage.putString(KEY_ATTIVO, alunnoId)
        _alunnoAttivoId.value = alunnoId
    }

    /** Dimentica alunno attivo ed elenco (i dati Room partizionati restano intatti). */
    fun pulisci() {
        storage.remove(KEY_ATTIVO)
        storage.remove(KEY_LISTA)
        _alunnoAttivoId.value = ""
        _alunniDisponibili.value = emptyList()
    }

    private fun carica(): List<ProfiloAlunno> {
        val raw = storage.getString(KEY_LISTA) ?: return emptyList()
        return try {
            json.decodeFromString<List<ProfiloAlunno>>(raw)
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        const val KEY_ATTIVO = "alunno_attivo_id"
        const val KEY_LISTA = "alunni_disponibili"
    }
}
