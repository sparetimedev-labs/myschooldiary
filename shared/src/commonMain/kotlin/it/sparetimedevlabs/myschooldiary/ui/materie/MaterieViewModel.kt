package it.sparetimedevlabs.myschooldiary.ui.materie

import it.sparetimedevlabs.myschooldiary.data.DiarioRepository
import it.sparetimedevlabs.myschooldiary.model.ProfiloMateria
import it.sparetimedevlabs.myschooldiary.model.deduplicaProfiliMateria
import it.sparetimedevlabs.myschooldiary.ui.ViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MaterieViewModel(
    private val repository: DiarioRepository,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel(dispatcher) {

    val stato: StateFlow<List<ProfiloMateria>> = repository.profiliMateria().map { lista ->
        deduplicaProfiliMateria(lista)
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.materia })
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun cambiaIcona(pkMateria: String, icona: String?) {
        viewModelScope.launch(dispatcher) {
            val profili = repository.profiliMateria().first()
            val esistente = profili.firstOrNull { it.pkMateria == pkMateria } ?: return@launch
            repository.salvaProfilo(esistente.copy(icona = icona))
        }
    }

    fun cambiaColore(pkMateria: String, colore: Int) {
        viewModelScope.launch(dispatcher) {
            val profili = repository.profiliMateria().first()
            val esistente = profili.firstOrNull { it.pkMateria == pkMateria } ?: return@launch
            repository.salvaProfilo(esistente.copy(colore = colore))
        }
    }
}
