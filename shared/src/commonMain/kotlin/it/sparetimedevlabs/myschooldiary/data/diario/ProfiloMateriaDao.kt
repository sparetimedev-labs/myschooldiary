package it.sparetimedevlabs.myschooldiary.data.diario

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import it.sparetimedevlabs.myschooldiary.model.ProfiloMateria
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Dao
abstract class ProfiloMateriaDao {

    @Query("SELECT * FROM profilo_materia WHERE alunnoId = :alunnoId ORDER BY materia COLLATE NOCASE")
    abstract fun righeProfili(alunnoId: String): Flow<List<RigaProfiloMateria>>

    @Query("SELECT * FROM profilo_materia WHERE alunnoId = :alunnoId")
    abstract suspend fun tuttiProfili(alunnoId: String): List<RigaProfiloMateria>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertProfilo(profilo: RigaProfiloMateria)

    fun profili(alunnoId: String): Flow<List<ProfiloMateria>> =
        righeProfili(alunnoId).map { righe -> righe.map { it.aModello() } }
}

internal fun RigaProfiloMateria.aModello() = ProfiloMateria(
    pkMateria = pkMateria,
    materia = materia,
    icona = icona,
    colore = colore
)
