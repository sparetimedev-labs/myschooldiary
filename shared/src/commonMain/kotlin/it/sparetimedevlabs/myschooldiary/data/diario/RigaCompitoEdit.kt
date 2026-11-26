package it.sparetimedevlabs.myschooldiary.data.diario

import androidx.room.Entity
import androidx.room.Index

@Entity(
    tableName = "compito_edit",
    primaryKeys = ["alunnoId", "chiave"],
    indices = [Index(value = ["alunnoId", "dataConsegna"])]
)
data class RigaCompitoEdit(
    val chiave: String,
    val alunnoId: String = ALUNNO_PREDEFINITO,
    val dataConsegna: String? = null,
    val testo: String? = null,
    val modificatoIl: Long = 0L
)
