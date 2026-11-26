package it.sparetimedevlabs.myschooldiary.data.diario

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import it.sparetimedevlabs.myschooldiary.model.Alert
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Dao
abstract class AlertDao {

    @Query("SELECT * FROM alert WHERE alunnoId = :alunnoId AND risoltoIl IS NULL ORDER BY sorteggiatoIl DESC")
    abstract fun righeAttive(alunnoId: String): Flow<List<RigaAlert>>

    @Query("SELECT * FROM alert WHERE alunnoId = :alunnoId AND risoltoIl IS NOT NULL ORDER BY sorteggiatoIl DESC")
    abstract fun righeRisolute(alunnoId: String): Flow<List<RigaAlert>>

    @Query("UPDATE alert SET letto = 1 WHERE alunnoId = :alunnoId AND chiave = :chiave")
    abstract suspend fun segnaLetto(alunnoId: String, chiave: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertAlert(riga: RigaAlert)

    fun attivi(alunnoId: String): Flow<List<Alert>> =
        righeAttive(alunnoId).map { righe -> righe.map { it.aModello() } }

    fun risolti(alunnoId: String): Flow<List<Alert>> =
        righeRisolute(alunnoId).map { righe -> righe.map { it.aModello() } }
}

private fun RigaAlert.aModello() = Alert(
    chiave = chiave,
    tipo = tipo,
    materia = materia,
    docente = docente,
    dataLezione = dataLezione,
    testo = testo,
    sorteggiatoIl = sorteggiatoIl,
    risoltoIl = risoltoIl,
    letto = letto != 0
)
