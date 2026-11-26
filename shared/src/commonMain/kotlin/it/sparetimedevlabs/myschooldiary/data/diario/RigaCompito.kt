package it.sparetimedevlabs.myschooldiary.data.diario

import androidx.room.Entity
import androidx.room.Index

@Entity(
    tableName = "compito",
    primaryKeys = ["alunnoId", "chiave"],
    indices = [Index(value = ["dataConsegna", "materia", "testo"])]
)
data class RigaCompito(
    val chiave: String,
    val dataConsegna: String,
    val dataAssegnazione: String,
    val pkMateria: String,
    val materia: String,
    val testo: String,
    val docente: String,
    val alunnoId: String = ALUNNO_PREDEFINITO,
    val custom: Boolean = false
)
