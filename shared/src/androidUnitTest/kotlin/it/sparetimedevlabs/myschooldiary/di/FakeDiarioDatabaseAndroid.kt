package it.sparetimedevlabs.myschooldiary.di

import it.sparetimedevlabs.myschooldiary.data.DiarioDatabase
import it.sparetimedevlabs.myschooldiary.data.diario.AlertDao
import it.sparetimedevlabs.myschooldiary.data.diario.CompitoDao
import it.sparetimedevlabs.myschooldiary.data.diario.CompitoEditDao
import it.sparetimedevlabs.myschooldiary.data.diario.OrarioDao
import it.sparetimedevlabs.myschooldiary.data.diario.ProfiloMateriaDao
import it.sparetimedevlabs.myschooldiary.data.diario.StatoFattoDao
import it.sparetimedevlabs.myschooldiary.data.diario.SyncMetaDao

actual fun createFakeDiarioDatabase(): DiarioDatabase = FakeDiarioDatabase()

private class FakeDiarioDatabase : DiarioDatabase() {
    override fun compitoDao(): CompitoDao = FakeCompitoDao()
    override fun profiloMateriaDao(): ProfiloMateriaDao = FakeProfiloMateriaDao()
    override fun statoFattoDao(): StatoFattoDao = FakeStatoFattoDao()
    override fun alertDao(): AlertDao = FakeAlertDao()
    override fun syncMetaDao(): SyncMetaDao = FakeSyncMetaDao()
    override fun orarioDao(): OrarioDao = FakeOrarioDao()
    override fun compitoEditDao(): CompitoEditDao = FakeCompitoEditDao()
    override fun clearAllTables() {}
    override fun createInvalidationTracker(): androidx.room.InvalidationTracker {
        return androidx.room.InvalidationTracker(this, emptyMap(), emptyMap(), "riga_compito")
    }
}
