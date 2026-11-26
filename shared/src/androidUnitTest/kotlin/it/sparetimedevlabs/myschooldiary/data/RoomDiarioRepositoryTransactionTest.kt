package it.sparetimedevlabs.myschooldiary.data

import android.content.Context
import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import it.sparetimedevlabs.myschooldiary.data.diario.ALUNNO_PREDEFINITO
import it.sparetimedevlabs.myschooldiary.data.diario.RigaCompito
import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario
import it.sparetimedevlabs.myschooldiary.data.diario.RigaProfiloMateria
import it.sparetimedevlabs.myschooldiary.model.CompitoDiario
import it.sparetimedevlabs.myschooldiary.model.MateriaVista
import it.sparetimedevlabs.myschooldiary.model.SnapshotSincronizzazione
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class RoomDiarioRepositoryTransactionTest {

    private lateinit var tempDir: File
    private lateinit var context: Context
    private lateinit var db: DiarioDatabase
    private lateinit var repository: RoomDiarioRepository

    @BeforeTest
    fun setUp() {
        tempDir = File(System.getProperty("java.io.tmpdir"), "repo_tx_test_${System.nanoTime()}").apply { mkdirs() }
        context = TestDatabaseContext(tempDir)
        db = createAndroidDiarioDatabase(context)
        repository = RoomDiarioRepository(db)
    }

    @AfterTest
    fun tearDown() {
        db.close()
        tempDir.deleteRecursively()
    }

    @Test
    fun testImmediateTransactionRollsBackOnFailure() = runBlocking {
        // Direct test of db.useWriterConnection { it.immediateTransaction { ... } }
        val compito = RigaCompito(
            chiave = "c_init",
            dataConsegna = "2026-11-01",
            dataAssegnazione = "2026-10-31",
            pkMateria = "M1",
            materia = "Matematica",
            testo = "Iniziale",
            docente = "Prof"
        )
        db.compitoDao().upsertCompiti(listOf(compito))
        assertEquals(1, db.compitoDao().contaCompiti(ALUNNO_PREDEFINITO))

        // Force an exception inside immediateTransaction
        assertFailsWith<Throwable> {
            db.useWriterConnection { transactor ->
                transactor.immediateTransaction {
                    db.compitoDao().upsertCompiti(
                        listOf(
                            RigaCompito(
                                chiave = "c_fail",
                                dataConsegna = "2026-11-01",
                                dataAssegnazione = "2026-10-31",
                                pkMateria = "M1",
                                materia = "Matematica",
                                testo = "Da annullare",
                                docente = "Prof"
                            )
                        )
                    )
                    error("Simulated transaction failure")
                }
            }
        }

        // Verify that the failed insert was rolled back and initial row remains intact
        assertEquals(1, db.compitoDao().contaCompiti(ALUNNO_PREDEFINITO))
        val compiti = repository.compitiPerData("2026-11-01").first()
        assertEquals(1, compiti.size)
        assertEquals("c_init", compiti[0].chiave)
    }

    @Test
    fun testSovrascriviOrarioRollsBackOnFailure() = runBlocking {
        // Pre-populate timetable with 2 slots
        val initialRows = listOf(
            RigaOrario(giorno = 1, slot = 1, materia = "Matematica"),
            RigaOrario(giorno = 1, slot = 2, materia = "Fisica")
        )
        repository.sovrascriviOrario(initialRows)
        val primaDellaTransazione = repository.orarioSettimana().first()
        assertEquals(2, primaDellaTransazione.size)

        // Simulate a failing multi-step operation that mimics sovrascriviOrario failure
        assertFailsWith<RuntimeException> {
            db.useWriterConnection { transactor ->
                transactor.immediateTransaction {
                    db.orarioDao().svuotaOrario(ALUNNO_PREDEFINITO)
                    // Insert one item then crash
                    db.orarioDao().upsertMateria(RigaOrario(giorno = 2, slot = 1, materia = "Storia"))
                    throw RuntimeException("Crash mid-write!")
                }
            }
        }

        // Verify that the table was NOT emptied and the partial insert was NOT committed
        val dopoFallimento = repository.orarioSettimana().first()
        assertEquals(2, dopoFallimento.size)
        val materie = dopoFallimento.map { it.materia }.toSet()
        assertEquals(setOf("Matematica", "Fisica"), materie)
    }

    @Test
    fun testApplicaSnapshotAtomicityAndRollback() = runBlocking {
        val compito1 = CompitoDiario(
            chiave = "c1",
            dataConsegna = "2026-11-02",
            dataAssegnazione = "2026-10-31",
            pkMateria = "M1",
            materia = "Italiano",
            testo = "Tema",
            docente = "Prof Bianchi"
        )
        val snap1 = SnapshotSincronizzazione(
            compiti = listOf(compito1),
            materie = listOf(MateriaVista("M1", "Italiano")),
            scadenzeMancanti = emptySet()
        )
        val esito1 = repository.applicaSnapshot(snap1)
        assertEquals(EsitoApplicazione.Applicato, esito1)
        assertEquals(1, repository.compitiPerData("2026-11-02").first().size)
        assertEquals(1, repository.profiliMateria().first().size)

        // Applying an empty snapshot on populated store must be rejected without altering records
        val snapVuoto = SnapshotSincronizzazione(
            compiti = emptyList(),
            materie = emptyList(),
            scadenzeMancanti = emptySet()
        )
        val esitoVuoto = repository.applicaSnapshot(snapVuoto)
        assertEquals(EsitoApplicazione.Rifiutato, esitoVuoto)
        assertEquals(1, repository.compitiPerData("2026-11-02").first().size)

        // Mid-transaction failure in applicaSnapshot-style operation
        assertFailsWith<Throwable> {
            db.useWriterConnection { transactor ->
                transactor.immediateTransaction {
                    db.compitoDao().eliminaCompitiAssenti(ALUNNO_PREDEFINITO, emptyList()) // would wipe compiti
                    db.profiloMateriaDao().upsertProfilo(
                        RigaProfiloMateria(pkMateria = "M99", materia = "Invalida", icona = null, colore = 0)
                    )
                    error("Abort!")
                }
            }
        }

        // All prior records remain completely intact
        val compitiRimanenti = repository.compitiPerData("2026-11-02").first()
        assertEquals(1, compitiRimanenti.size)
        assertEquals("c1", compitiRimanenti[0].chiave)
        val profili = repository.profiliMateria().first()
        assertEquals(1, profili.size)
        assertEquals("M1", profili[0].pkMateria)
    }

    @Test
    fun testEmptySnapshotOnEmptyStoreSucceeds() = runBlocking {
        val snap = SnapshotSincronizzazione(
            compiti = emptyList(),
            materie = emptyList(),
            scadenzeMancanti = emptySet()
        )
        val esito = repository.applicaSnapshot(snap)
        assertEquals(EsitoApplicazione.Applicato, esito)
        assertTrue(repository.compitiPerData("2026-11-01").first().isEmpty())
    }
}
