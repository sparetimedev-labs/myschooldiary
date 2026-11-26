package it.sparetimedevlabs.myschooldiary.data

interface Sincronizzatore {
    suspend fun sincronizza(): EsitoSincronizzazione
}
