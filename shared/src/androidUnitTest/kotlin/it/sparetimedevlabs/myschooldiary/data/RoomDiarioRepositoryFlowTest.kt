package it.sparetimedevlabs.myschooldiary.data

import android.content.Context
import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario
import it.sparetimedevlabs.myschooldiary.data.diario.SyncMeta
import it.sparetimedevlabs.myschooldiary.model.Alert
import it.sparetimedevlabs.myschooldiary.model.CompitoDiario
import it.sparetimedevlabs.myschooldiary.model.MateriaVista
import it.sparetimedevlabs.myschooldiary.model.ProfiloMateria
import it.sparetimedevlabs.myschooldiary.model.SnapshotSincronizzazione
import it.sparetimedevlabs.myschooldiary.model.TipoAlert
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RoomDiarioRepositoryFlowTest {

    private lateinit var tempDir: File
    private lateinit var context: Context
    private lateinit var db: DiarioDatabase
    private lateinit var repository: RoomDiarioRepository

    @BeforeTest
    fun setUp() {
        tempDir = File(System.getProperty("java.io.tmpdir"), "repo_flow_test_${System.nanoTime()}").apply { mkdirs() }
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
    fun testCompitiFlows() = runBlocking {
        // Initially empty
        val emptyPerData = repository.compitiPerData("2026-11-01").first()
        assertTrue(emptyPerData.isEmpty())
        val emptyIntervallo = repository.compitiIntervallo("2026-11-01", "2026-11-05").first()
        assertTrue(emptyIntervallo.isEmpty())

        // Insert via applicaSnapshot
        val c1 = CompitoDiario(
            chiave = "c1",
            dataConsegna = "2026-11-01",
            dataAssegnazione = "2026-10-31",
            pkMateria = "M1",
            materia = "Matematica",
            testo = "Esercizio 1",
            docente = "Prof A"
        )
        val c2 = CompitoDiario(
            chiave = "c2",
            dataConsegna = "2026-11-03",
            dataAssegnazione = "2026-10-31",
            pkMateria = "M2",
            materia = "Fisica",
            testo = "Problema 2",
            docente = "Prof B"
        )
        repository.applicaSnapshot(
            SnapshotSincronizzazione(
                compiti = listOf(c1, c2),
                materie = listOf(MateriaVista("M1", "Matematica"), MateriaVista("M2", "Fisica")),
                scadenzeMancanti = emptySet()
            )
        )

        // Reactive query per data
        val compitiData1 = repository.compitiPerData("2026-11-01").first()
        assertEquals(1, compitiData1.size)
        assertEquals("c1", compitiData1[0].chiave)

        // Reactive query per intervallo
        val compitiRange = repository.compitiIntervallo("2026-11-01", "2026-11-04").first()
        assertEquals(2, compitiRange.size)
        assertEquals(listOf("c2", "c1"), compitiRange.map { it.chiave }) // alphabetical by materia: Fisica, Matematica
    }

    @Test
    fun testStatiFattoFlow() = runBlocking {
        val initialMap = repository.statiFatto(setOf("c1", "c2")).first()
        assertTrue(initialMap.isEmpty())

        repository.segnaFatto("c1", true)
        val afterMark = repository.statiFatto(setOf("c1", "c2")).first()
        assertEquals(true, afterMark["c1"])
        assertNull(afterMark["c2"])

        repository.segnaFatto("c1", false)
        val afterUnmark = repository.statiFatto(setOf("c1")).first()
        assertEquals(false, afterUnmark["c1"])

        val tuttiStati = repository.tuttiStatiFatto()
        assertEquals(1, tuttiStati.size)
        assertEquals("c1", tuttiStati[0].chiave)
        assertEquals(false, tuttiStati[0].fatto)
    }

    @Test
    fun testProfiliMateriaFlow() = runBlocking {
        val profiliVuoti = repository.profiliMateria().first()
        assertTrue(profiliVuoti.isEmpty())

        val profilo = ProfiloMateria(
            pkMateria = "M1",
            materia = "Scienze",
            icona = "scienze",
            colore = 0xFF4D7C32.toInt()
        )
        repository.salvaProfilo(profilo)

        val profili = repository.profiliMateria().first()
        assertEquals(1, profili.size)
        assertEquals("Scienze", profili[0].materia)
        assertEquals("scienze", profili[0].icona)
        assertEquals(0xFF4D7C32.toInt(), profili[0].colore)
    }

    @Test
    fun testAlertFlows() = runBlocking {
        val attiviVuoti = repository.alertAttivi().first()
        val risoltiVuoti = repository.alertRisolti().first()
        assertTrue(attiviVuoti.isEmpty())
        assertTrue(risoltiVuoti.isEmpty())

        val alert1 = Alert(
            chiave = "a1",
            tipo = TipoAlert.COMPITO_SENZA_SCADENZA,
            materia = "Chimica",
            docente = "Prof Rossi",
            dataLezione = "2026-11-02",
            testo = "Verifica",
            sorteggiatoIl = 1000L,
            risoltoIl = null,
            letto = false
        )
        val alert2 = Alert(
            chiave = "a2",
            tipo = TipoAlert.ERRORE_SINCRO,
            materia = "",
            docente = "",
            dataLezione = "",
            testo = "Errore di rete",
            sorteggiatoIl = 2000L,
            risoltoIl = 3000L,
            letto = true
        )
        repository.salvaAlerts(listOf(alert1, alert2))

        val attivi = repository.alertAttivi().first()
        assertEquals(1, attivi.size)
        assertEquals("a1", attivi[0].chiave)
        assertEquals(false, attivi[0].letto)

        val risolti = repository.alertRisolti().first()
        assertEquals(1, risolti.size)
        assertEquals("a2", risolti[0].chiave)
        assertEquals(true, risolti[0].letto)

        // Mark active alert as read
        repository.segnaAlertLetto("a1")
        val attiviDopoLettura = repository.alertAttivi().first()
        assertEquals(1, attiviDopoLettura.size)
        assertEquals(true, attiviDopoLettura[0].letto)
    }

    @Test
    fun testMetaFlow() = runBlocking {
        assertNull(repository.meta().first())

        val meta = SyncMeta(
            ultimoTentativo = 5000L,
            ultimoSuccesso = 5000L,
            ultimoErrore = null,
            versioneClientArgo = "3.2.0"
        )
        repository.aggiornaMeta(meta)

        val metaEmessa = repository.meta().first()
        assertNotNull(metaEmessa)
        assertEquals(5000L, metaEmessa.ultimoSuccesso)
        assertEquals("3.2.0", metaEmessa.versioneClientArgo)
    }

    @Test
    fun testOrarioSettimanaFlow() = runBlocking {
        val orarioVuoto = repository.orarioSettimana().first()
        assertTrue(orarioVuoto.isEmpty())

        val slot = RigaOrario(giorno = 1, slot = 1, materia = "Inglese")
        repository.salvaMateriaOrario(slot)

        val orarioAggiornato = repository.orarioSettimana().first()
        assertEquals(1, orarioAggiornato.size)
        assertEquals("Inglese", orarioAggiornato[0].materia)

        repository.eliminaMateriaOrario(1, 1)
        val orarioDopoEliminazione = repository.orarioSettimana().first()
        assertTrue(orarioDopoEliminazione.isEmpty())
    }
}
