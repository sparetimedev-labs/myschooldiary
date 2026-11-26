package it.sparetimedevlabs.myschooldiary.ui.temi

import it.sparetimedevlabs.myschooldiary.data.TemaRepository
import it.sparetimedevlabs.myschooldiary.design.CatalogoTemi
import it.sparetimedevlabs.myschooldiary.design.GestoreTema
import it.sparetimedevlabs.myschooldiary.design.TemaGrafico
import it.sparetimedevlabs.myschooldiary.ui.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class TemiViewModel(
    private val temaRepository: TemaRepository = TemaRepository(it.sparetimedevlabs.myschooldiary.data.InMemoryKeyValueStorage()),
    catalogoTemi: List<TemaGrafico> = CatalogoTemi.disponibili,
    temaDefault: TemaGrafico = CatalogoTemi.DEFAULT
) : ViewModel() {

    private val _temiDisponibili = MutableStateFlow(
        catalogoTemi.ifEmpty { listOf(temaDefault) }
    )
    val temiDisponibili: StateFlow<List<TemaGrafico>> = _temiDisponibili.asStateFlow()

    private val _temaSelezionato = MutableStateFlow(risolviTemaIniziale(temaDefault))
    val temaSelezionato: StateFlow<TemaGrafico> = _temaSelezionato.asStateFlow()

    init {
        GestoreTema.applica(_temaSelezionato.value)
    }

    private fun risolviTemaIniziale(temaDefault: TemaGrafico): TemaGrafico {
        val salvatoId = try {
            temaRepository.getTemaSelezionatoId(temaDefault.id)
        } catch (_: Exception) {
            null
        }
        return _temiDisponibili.value.firstOrNull { it.id == salvatoId }
            ?: _temiDisponibili.value.firstOrNull { it.id == temaDefault.id }
            ?: _temiDisponibili.value.first()
    }

    /**
     * Seleziona il tema con [idTema].
     * Il tema attivo non è deselezionabile perché almeno un tema deve sempre rimanere selezionato.
     */
    fun selezionaTema(idTema: String): Boolean {
        val nuovoTema = _temiDisponibili.value.firstOrNull { it.id == idTema } ?: return false
        if (_temaSelezionato.value.id == nuovoTema.id) {
            return false
        }
        _temaSelezionato.value = nuovoTema
        GestoreTema.applica(nuovoTema)
        try {
            temaRepository.setTemaSelezionatoId(nuovoTema.id)
        } catch (_: Exception) {
            Unit
        }
        return true
    }
}
