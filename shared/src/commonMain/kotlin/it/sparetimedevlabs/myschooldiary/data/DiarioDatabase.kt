package it.sparetimedevlabs.myschooldiary.data

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import it.sparetimedevlabs.myschooldiary.data.diario.AlertDao
import it.sparetimedevlabs.myschooldiary.data.diario.CompitoDao
import it.sparetimedevlabs.myschooldiary.data.diario.CompitoEditDao
import it.sparetimedevlabs.myschooldiary.data.diario.OrarioDao
import it.sparetimedevlabs.myschooldiary.data.diario.ProfiloMateriaDao
import it.sparetimedevlabs.myschooldiary.data.diario.RigaAlert
import it.sparetimedevlabs.myschooldiary.data.diario.RigaCompito
import it.sparetimedevlabs.myschooldiary.data.diario.RigaCompitoEdit
import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario
import it.sparetimedevlabs.myschooldiary.data.diario.RigaProfiloMateria
import it.sparetimedevlabs.myschooldiary.data.diario.RigaStatoFatto
import it.sparetimedevlabs.myschooldiary.data.diario.StatoFattoDao
import it.sparetimedevlabs.myschooldiary.data.diario.SyncMeta
import it.sparetimedevlabs.myschooldiary.data.diario.SyncMetaDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `compito_edit` (" +
                "`chiave` TEXT NOT NULL, " +
                "`alunnoId` TEXT NOT NULL, " +
                "`dataConsegna` TEXT, " +
                "`testo` TEXT, " +
                "`modificatoIl` INTEGER NOT NULL, " +
                "PRIMARY KEY(`alunnoId`, `chiave`)" +
            ")"
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_compito_edit_alunnoId_dataConsegna` " +
                "ON `compito_edit` (`alunnoId`, `dataConsegna`)"
        )
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "ALTER TABLE `compito` ADD COLUMN `custom` INTEGER NOT NULL DEFAULT 0"
        )
    }
}

@Database(
    entities = [
        RigaCompito::class,
        RigaStatoFatto::class,
        RigaProfiloMateria::class,
        RigaAlert::class,
        SyncMeta::class,
        RigaOrario::class,
        RigaCompitoEdit::class
    ],
    version = 4
)
@ConstructedBy(DiarioDatabaseConstructor::class)
abstract class DiarioDatabase : RoomDatabase() {
    abstract fun compitoDao(): CompitoDao
    abstract fun profiloMateriaDao(): ProfiloMateriaDao
    abstract fun statoFattoDao(): StatoFattoDao
    abstract fun alertDao(): AlertDao
    abstract fun syncMetaDao(): SyncMetaDao
    abstract fun orarioDao(): OrarioDao
    abstract fun compitoEditDao(): CompitoEditDao
}

@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object DiarioDatabaseConstructor : RoomDatabaseConstructor<DiarioDatabase>

fun getRoomDatabase(builder: RoomDatabase.Builder<DiarioDatabase>): DiarioDatabase {
    return builder
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
        .fallbackToDestructiveMigration(dropAllTables = true)
        .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
        .build()
}
