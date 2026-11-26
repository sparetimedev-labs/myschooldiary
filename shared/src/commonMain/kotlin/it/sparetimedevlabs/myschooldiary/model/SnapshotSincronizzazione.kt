package it.sparetimedevlabs.myschooldiary.model

data class SnapshotSincronizzazione(
    val compiti: List<CompitoDiario>,
    val materie: List<MateriaVista>,
    val scadenzeMancanti: Set<String>
)
