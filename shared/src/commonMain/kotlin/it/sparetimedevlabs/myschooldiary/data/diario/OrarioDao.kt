package it.sparetimedevlabs.myschooldiary.data.diario

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface OrarioDao {
    @Query("SELECT * FROM orario WHERE alunnoId = :alunnoId ORDER BY giorno ASC, slot ASC")
    fun orarioSettimana(alunnoId: String): Flow<List<RigaOrario>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMateria(riga: RigaOrario)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMaterie(righe: List<RigaOrario>)

    @Query("DELETE FROM orario WHERE alunnoId = :alunnoId AND giorno = :giorno AND slot = :slot")
    suspend fun eliminaMateria(alunnoId: String, giorno: Int, slot: Int)

    @Query("DELETE FROM orario WHERE alunnoId = :alunnoId")
    suspend fun svuotaOrario(alunnoId: String)
}
