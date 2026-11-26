package it.sparetimedevlabs.myschooldiary.data.diario

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import it.sparetimedevlabs.myschooldiary.model.CompitoDiario
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Dao
abstract class CompitoDao {

    @Query(
        "SELECT * FROM compito WHERE alunnoId = :alunnoId AND dataConsegna = :data " +
            "ORDER BY materia COLLATE NOCASE, testo COLLATE NOCASE"
    )
    abstract fun righePerData(alunnoId: String, data: String): Flow<List<RigaCompito>>

    @Query(
        "SELECT * FROM compito WHERE alunnoId = :alunnoId AND dataConsegna BETWEEN :da AND :a " +
            "ORDER BY materia COLLATE NOCASE, testo COLLATE NOCASE"
    )
    abstract fun righeIntervallo(alunnoId: String, da: String, a: String): Flow<List<RigaCompito>>

    @Query(
        """
        SELECT 
            c.chiave AS chiave,
            COALESCE(e.dataConsegna, c.dataConsegna) AS dataConsegna,
            c.dataAssegnazione AS dataAssegnazione,
            c.pkMateria AS pkMateria,
            c.materia AS materia,
            COALESCE(e.testo, c.testo) AS testo,
            c.docente AS docente,
            (e.chiave IS NOT NULL) AS modificato,
            CASE WHEN e.dataConsegna IS NOT NULL AND e.dataConsegna != c.dataConsegna THEN c.dataConsegna ELSE NULL END AS dataConsegnaOriginale,
            c.custom AS custom
        FROM compito c
        LEFT JOIN compito_edit e ON c.alunnoId = e.alunnoId AND c.chiave = e.chiave
        WHERE c.alunnoId = :alunnoId AND COALESCE(e.dataConsegna, c.dataConsegna) = :data
        ORDER BY c.materia COLLATE NOCASE, COALESCE(e.testo, c.testo) COLLATE NOCASE
        """
    )
    abstract fun compitiRisoltiPerData(alunnoId: String, data: String): Flow<List<RigaCompitoRisolto>>

    @Query(
        """
        SELECT 
            c.chiave AS chiave,
            COALESCE(e.dataConsegna, c.dataConsegna) AS dataConsegna,
            c.dataAssegnazione AS dataAssegnazione,
            c.pkMateria AS pkMateria,
            c.materia AS materia,
            COALESCE(e.testo, c.testo) AS testo,
            c.docente AS docente,
            (e.chiave IS NOT NULL) AS modificato,
            CASE WHEN e.dataConsegna IS NOT NULL AND e.dataConsegna != c.dataConsegna THEN c.dataConsegna ELSE NULL END AS dataConsegnaOriginale,
            c.custom AS custom
        FROM compito c
        LEFT JOIN compito_edit e ON c.alunnoId = e.alunnoId AND c.chiave = e.chiave
        WHERE c.alunnoId = :alunnoId AND COALESCE(e.dataConsegna, c.dataConsegna) BETWEEN :da AND :a
        ORDER BY c.materia COLLATE NOCASE, COALESCE(e.testo, c.testo) COLLATE NOCASE
        """
    )
    abstract fun compitiRisoltiIntervallo(alunnoId: String, da: String, a: String): Flow<List<RigaCompitoRisolto>>

    @Query("SELECT * FROM compito WHERE alunnoId = :alunnoId AND chiave = :chiave LIMIT 1")
    abstract suspend fun trovaPerChiave(alunnoId: String, chiave: String): RigaCompito?

    @Query("SELECT * FROM compito WHERE alunnoId = :alunnoId AND custom = 1 ORDER BY dataConsegna, chiave")
    abstract suspend fun tuttiCompitiCustom(alunnoId: String): List<RigaCompito>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertCompiti(compiti: List<RigaCompito>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertCompito(compito: RigaCompito)

    @Query("UPDATE compito SET dataConsegna = :nuovaData WHERE alunnoId = :alunnoId AND chiave = :chiave AND custom = 1")
    abstract suspend fun aggiornaDataConsegnaCustom(alunnoId: String, chiave: String, nuovaData: String)

    @Query("DELETE FROM compito WHERE alunnoId = :alunnoId AND chiave = :chiave AND custom = 1")
    abstract suspend fun eliminaCompitoCustom(alunnoId: String, chiave: String)

    @Query("DELETE FROM compito WHERE alunnoId = :alunnoId AND custom = 0 AND chiave NOT IN (:chiavi)")
    abstract suspend fun eliminaCompitiAssenti(alunnoId: String, chiavi: List<String>)

    @Query("SELECT COUNT(*) FROM compito WHERE alunnoId = :alunnoId")
    abstract suspend fun contaCompiti(alunnoId: String): Int

    @Query("SELECT COUNT(*) FROM compito WHERE alunnoId = :alunnoId AND custom = 0")
    abstract suspend fun contaCompitiSincronizzati(alunnoId: String): Int

    open fun compitiPerData(alunnoId: String, data: String): Flow<List<CompitoDiario>> =
        compitiRisoltiPerData(alunnoId, data).map { righe -> righe.map { it.aModello() } }

    open fun compitiIntervallo(alunnoId: String, da: String, a: String): Flow<List<CompitoDiario>> =
        compitiRisoltiIntervallo(alunnoId, da, a).map { righe -> righe.map { it.aModello() } }
}
