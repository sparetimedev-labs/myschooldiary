package it.sparetimedevlabs.myschooldiary.data.diario

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
abstract class SyncMetaDao {

    @Query("SELECT * FROM sync_meta WHERE alunnoId = :alunnoId")
    abstract fun osservaMeta(alunnoId: String): Flow<SyncMeta?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertMeta(meta: SyncMeta)
}
