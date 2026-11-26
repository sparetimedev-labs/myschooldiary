package it.sparetimedevlabs.myschooldiary.ui

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

open class ViewModel(
    dispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    val viewModelScope: CoroutineScope = CoroutineScope(SupervisorJob() + dispatcher)

    open fun onCleared() {
        viewModelScope.cancel()
    }
}
