package it.sparetimedevlabs.myschooldiary.data.diario

import androidx.room.Entity

@Entity(tableName = "stato_fatto", primaryKeys = ["alunnoId", "chiave"])
data class RigaStatoFatto(
    val chiave: String,
    val fatto: Boolean,
    val marcatoIl: Long,
    val alunnoId: String = ALUNNO_PREDEFINITO
)
