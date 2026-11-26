package it.sparetimedevlabs.myschooldiary.data.diario

import androidx.room.Entity

@Entity(tableName = "profilo_materia", primaryKeys = ["alunnoId", "pkMateria"])
data class RigaProfiloMateria(
    val pkMateria: String,
    val materia: String,
    val icona: String?,
    val colore: Int,
    val alunnoId: String = ALUNNO_PREDEFINITO
)
