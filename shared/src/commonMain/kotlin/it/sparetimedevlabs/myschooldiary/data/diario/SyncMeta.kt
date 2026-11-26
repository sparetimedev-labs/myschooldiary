package it.sparetimedevlabs.myschooldiary.data.diario

import androidx.room.Entity
import androidx.room.PrimaryKey
import it.sparetimedevlabs.myschooldiary.model.FaseSincronizzazione

@Entity(tableName = "sync_meta")
data class SyncMeta(
    @PrimaryKey val alunnoId: String = ALUNNO_PREDEFINITO,
    val ultimoTentativo: Long?,
    val ultimoSuccesso: Long?,
    val ultimoErrore: String?,
    val versioneClientArgo: String
)

fun SyncMeta.fase(): FaseSincronizzazione =
    if (ultimoTentativo != null && ultimoSuccesso != null) {
        FaseSincronizzazione.SINCRONIZZATO
    } else {
        FaseSincronizzazione.MAI_SINCRONIZZATO
    }
