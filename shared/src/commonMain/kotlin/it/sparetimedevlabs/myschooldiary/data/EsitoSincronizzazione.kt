package it.sparetimedevlabs.myschooldiary.data

import it.sparetimedevlabs.myschooldiary.didup.DidupError
import it.sparetimedevlabs.myschooldiary.model.SnapshotSincronizzazione

sealed interface EsitoSincronizzazione {
    data class Ok(val snap: SnapshotSincronizzazione, val versioneUsata: String) : EsitoSincronizzazione
    data class Fallito(val errore: DidupError) : EsitoSincronizzazione
}
