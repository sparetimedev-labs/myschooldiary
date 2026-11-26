package it.sparetimedevlabs.myschooldiary.data.diario

import androidx.room.Entity
import it.sparetimedevlabs.myschooldiary.model.TipoAlert

@Entity(tableName = "alert", primaryKeys = ["alunnoId", "chiave"])
data class RigaAlert(
    val chiave: String,
    val tipo: TipoAlert,
    val materia: String,
    val docente: String,
    val dataLezione: String,
    val testo: String,
    val sorteggiatoIl: Long,
    val risoltoIl: Long?,
    val letto: Int,
    val alunnoId: String = ALUNNO_PREDEFINITO
)
