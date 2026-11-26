package it.sparetimedevlabs.myschooldiary.data.diario

import androidx.room.Entity

@Entity(tableName = "orario", primaryKeys = ["alunnoId", "giorno", "slot"])
data class RigaOrario(
    val giorno: Int,
    val slot: Int,
    val materia: String,
    val alunnoId: String = ALUNNO_PREDEFINITO
)
