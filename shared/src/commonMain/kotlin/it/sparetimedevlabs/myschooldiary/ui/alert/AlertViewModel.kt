package it.sparetimedevlabs.myschooldiary.ui.alert

import it.sparetimedevlabs.myschooldiary.data.DiarioRepository
import it.sparetimedevlabs.myschooldiary.didup.DidupError
import it.sparetimedevlabs.myschooldiary.model.Alert
import it.sparetimedevlabs.myschooldiary.model.TipoAlert
import it.sparetimedevlabs.myschooldiary.ui.ViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AlertViewModel(
    private val repository: DiarioRepository,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel(dispatcher) {

    val attivi: StateFlow<List<Alert>> = repository.alertAttivi()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val risolti: StateFlow<List<Alert>> = repository.alertRisolti()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val badgeNonLetti: StateFlow<Int> = repository.alertAttivi().map { lista ->
        lista.count { !it.letto }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val sessioneScaduta: StateFlow<Boolean> = combine(
        repository.alertAttivi(),
        repository.meta()
    ) { alerts, meta ->
        alerts.any { it.tipo == TipoAlert.SESSIONE_SCADUTA } ||
            meta?.ultimoErrore == DidupError.SessioneScaduta.message
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun segnaLetto(chiave: String) {
        viewModelScope.launch(dispatcher) {
            repository.segnaAlertLetto(chiave)
        }
    }
}
