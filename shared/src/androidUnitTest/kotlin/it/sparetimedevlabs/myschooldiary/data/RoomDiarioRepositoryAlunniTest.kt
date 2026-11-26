package it.sparetimedevlabs.myschooldiary.data

import android.content.Context
import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario
import it.sparetimedevlabs.myschooldiary.data.diario.SyncMeta
import it.sparetimedevlabs.myschooldiary.model.CompitoDiario
import it.sparetimedevlabs.myschooldiary.model.MateriaVista
import it.sparetimedevlabs.myschooldiary.model.SnapshotSincronizzazione
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class RoomDiarioRepositoryAlunniTest {

    private lateinit var tempDir: File
    private lateinit var context: Context
    private lateinit var db: DiarioDatabase
    private val attivo = MutableStateFlow("A")
    private lateinit var repository: RoomDiarioRepository

    @BeforeTest
    fun setUp() {
        tempDir = File(System.getProperty("java.io.tmpdir"), "repo_alunni_test_${System.nanoTime()}").apply { mkdirs() }
        context = TestDatabaseContext(tempDir)
        db = createAndroidDiarioDatabase(context)
        repository = RoomDiarioRepository(db, attivo)
    }

    @AfterTest
    fun tearDown() {
        db.close()
        tempDir.deleteRecursively()
    }

    private fun snapshot(chiave: String) = SnapshotSincronizzazione(
        compiti = listOf(
            CompitoDiario(chiave, "2026-11-01", "2026-10-31", "M1", "Matematica", "Esercizio $chiave", "Prof")
        ),
        materie = listOf(MateriaVista("M1", "Matematica")),
        scadenzeMancanti = emptySet()
    )

    @Test
    fun datiPartizionatiPerAlunno_esyncDiUnoNonToccaLAltro() = runBlocking {
        repository.applicaSnapshot(snapshot("a1"))
        repository.segnaFatto("a1", true)
        repository.salvaMateriaOrario(RigaOrario(1, 1, "Arte"))
        repository.aggiornaMeta(SyncMeta(ultimoTentativo = 1, ultimoSuccesso = 1, ultimoErrore = null, versioneClientArgo = "1"))

        attivo.value = "B"
        assertTrue(repository.compitiPerData("2026-11-01").first().isEmpty())
        assertTrue(repository.orarioSettimana().first().isEmpty())
        assertTrue(repository.profiliMateria().first().isEmpty())
        assertNull(repository.meta().first())
        assertTrue(repository.tuttiStatiFatto().isEmpty())

        repository.applicaSnapshot(snapshot("b1"))
        assertEquals(listOf("b1"), repository.compitiPerData("2026-11-01").first().map { it.chiave })

        attivo.value = "A"
        assertEquals(listOf("a1"), repository.compitiPerData("2026-11-01").first().map { it.chiave })
        assertEquals(mapOf("a1" to true), repository.statiFatto(setOf("a1")).first())
        assertEquals(1, repository.orarioSettimana().first().size)
    }

    @Test
    fun flussoSiAggiornaAlCambioDiAlunnoSenzaRiaprirlo() = runBlocking {
        repository.applicaSnapshot(snapshot("a1"))
        val flusso = repository.compitiPerData("2026-11-01")
        assertEquals(1, flusso.first().size)
        attivo.value = "B"
        assertEquals(0, flusso.first().size)
    }

    @Test
    fun sovrascriviOrario_svuotaSoloLAlunnoAttivo() = runBlocking {
        repository.salvaMateriaOrario(RigaOrario(1, 1, "Arte"))
        attivo.value = "B"
        repository.salvaMateriaOrario(RigaOrario(2, 1, "Storia"))
        repository.sovrascriviOrario(listOf(RigaOrario(3, 1, "Musica")))
        assertEquals(listOf("Musica"), repository.orarioSettimana().first().map { it.materia })
        attivo.value = "A"
        assertEquals(listOf("Arte"), repository.orarioSettimana().first().map { it.materia })
    }

    @Test
    fun profiliMateria_deduplicaPerNomeNormalizzatoEPropagaSoloSuAlunnoAttivo() = runBlocking {
        val snapA1 = SnapshotSincronizzazione(
            compiti = listOf(
                CompitoDiario("c1", "2026-11-01", "2026-10-31", "M1", "MATEMATICA", "Es 1", "Prof A"),
                CompitoDiario("c2", "2026-11-01", "2026-10-31", "M2", "Matematica ", "Es 2", "Prof B"),
                CompitoDiario("c3", "2026-11-01", "2026-10-31", "F1", "Fisica", "Es 3", "Prof C")
            ),
            materie = listOf(
                MateriaVista("M1", "MATEMATICA"),
                MateriaVista("M2", "Matematica "),
                MateriaVista("F1", "Fisica")
            ),
            scadenzeMancanti = emptySet()
        )
        repository.applicaSnapshot(snapA1)

        // Deve esporre una sola voce per materia normalizzata
        val profiliA1 = repository.profiliMateria().first()
        assertEquals(2, profiliA1.size)
        assertEquals(listOf("Fisica", "Matematica"), profiliA1.map { it.materia })

        // M2 deve aver riusato il colore di M1 senza consumare un nuovo colore della palette
        val righeDbA1 = db.profiloMateriaDao().tuttiProfili("A").associateBy { it.pkMateria }
        assertEquals(3, righeDbA1.size)
        assertEquals(righeDbA1["M1"]!!.colore, righeDbA1["M2"]!!.colore)
        assertEquals(righeDbA1["M1"]!!.icona, righeDbA1["M2"]!!.icona)
        assertTrue(righeDbA1["F1"]!!.colore != righeDbA1["M1"]!!.colore)

        // Nuovo snapshot con un terzo pkMateria per la stessa materia
        val snapA2 = SnapshotSincronizzazione(
            compiti = listOf(
                CompitoDiario("c4", "2026-11-02", "2026-11-01", "M3", "  matematica  ", "Es 4", "Prof D"),
                CompitoDiario("c3", "2026-11-01", "2026-10-31", "F1", "Fisica", "Es 3", "Prof C")
            ),
            materie = listOf(
                MateriaVista("M3", "  matematica  "),
                MateriaVista("F1", "Fisica")
            ),
            scadenzeMancanti = emptySet()
        )
        repository.applicaSnapshot(snapA2)

        assertEquals(2, repository.profiliMateria().first().size)
        val righeDbA2 = db.profiloMateriaDao().tuttiProfili("A").associateBy { it.pkMateria }
        assertEquals(righeDbA1["M1"]!!.colore, righeDbA2["M3"]!!.colore)

        // Alunno B ha la propria materia M1 ("Matematica")
        attivo.value = "B"
        repository.applicaSnapshot(snapshot("b1"))
        val coloreInizialeB = db.profiloMateriaDao().tuttiProfili("B").single().colore
        val iconaInizialeB = db.profiloMateriaDao().tuttiProfili("B").single().icona

        // Su alunno A, salvaProfilo propaga colore e icona a tutte le righe con lo stesso nome normalizzato
        attivo.value = "A"
        val profiloMateA = repository.profiliMateria().first().first { it.materia == "Matematica" }
        val nuovoColore = 0xFF112233.toInt()
        val nuovaIcona = "storia"
        repository.salvaProfilo(profiloMateA.copy(colore = nuovoColore, icona = nuovaIcona))

        val righeDopoSalvaA = db.profiloMateriaDao().tuttiProfili("A").associateBy { it.pkMateria }
        assertEquals(nuovoColore, righeDopoSalvaA["M1"]!!.colore)
        assertEquals(nuovaIcona, righeDopoSalvaA["M1"]!!.icona)
        assertEquals(nuovoColore, righeDopoSalvaA["M2"]!!.colore)
        assertEquals(nuovaIcona, righeDopoSalvaA["M2"]!!.icona)
        assertEquals(nuovoColore, righeDopoSalvaA["M3"]!!.colore)
        assertEquals(nuovaIcona, righeDopoSalvaA["M3"]!!.icona)
        assertTrue(righeDopoSalvaA["F1"]!!.colore != nuovoColore)

        // L'alunno B non deve essere stato toccato
        attivo.value = "B"
        val rigaB = db.profiloMateriaDao().tuttiProfili("B").single()
        assertEquals(coloreInizialeB, rigaB.colore)
        assertEquals(iconaInizialeB, rigaB.icona)
    }
}
