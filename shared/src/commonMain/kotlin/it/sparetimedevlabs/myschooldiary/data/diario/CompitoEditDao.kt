package it.sparetimedevlabs.myschooldiary.data.diario

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface CompitoEditDao {

    @Query("SELECT * FROM compito_edit WHERE alunnoId = :alunnoId AND chiave = :chiave LIMIT 1")
    suspend fun trovaPerChiave(alunnoId: String, chiave: String): RigaCompitoEdit?

    @Query("SELECT * FROM compito_edit WHERE alunnoId = :alunnoId")
    suspend fun tuttiEdit(alunnoId: String): List<RigaCompitoEdit>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEdit(edit: RigaCompitoEdit)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEdits(edits: List<RigaCompitoEdit>)

    @Query("DELETE FROM compito_edit WHERE alunnoId = :alunnoId AND chiave = :chiave")
    suspend fun eliminaEdit(alunnoId: String, chiave: String)

    @Query(
        "DELETE FROM compito_edit WHERE alunnoId = :alunnoId AND " +
            "chiave NOT IN (SELECT chiave FROM compito WHERE alunnoId = :alunnoId)"
    )
    suspend fun eliminaEditOrfani(alunnoId: String)
}
