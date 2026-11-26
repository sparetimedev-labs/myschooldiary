package it.sparetimedevlabs.myschooldiary.data.diario

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Dao
abstract class StatoFattoDao {

    @Query("SELECT * FROM stato_fatto WHERE alunnoId = :alunnoId AND chiave IN (:chiavi)")
    abstract fun righeStati(alunnoId: String, chiavi: Set<String>): Flow<List<RigaStatoFatto>>

    @Query("SELECT * FROM stato_fatto WHERE alunnoId = :alunnoId")
    abstract suspend fun tuttiStati(alunnoId: String): List<RigaStatoFatto>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertStati(stati: List<RigaStatoFatto>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertStato(stato: RigaStatoFatto)

    @Query("DELETE FROM stato_fatto WHERE alunnoId = :alunnoId AND chiave = :chiave")
    abstract suspend fun eliminaStato(alunnoId: String, chiave: String)

    @Query("DELETE FROM stato_fatto WHERE alunnoId = :alunnoId AND " +
            "chiave NOT IN (SELECT chiave FROM compito WHERE alunnoId = :alunnoId)"
    )
    abstract suspend fun eliminaStatiOrfani(alunnoId: String)

    fun statiFatto(alunnoId: String, chiavi: Set<String>): Flow<Map<String, Boolean>> =
        righeStati(alunnoId, chiavi).map { righe -> righe.associate { it.chiave to it.fatto } }
}
