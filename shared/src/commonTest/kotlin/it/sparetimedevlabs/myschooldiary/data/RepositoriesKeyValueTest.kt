package it.sparetimedevlabs.myschooldiary.data

import it.sparetimedevlabs.myschooldiary.tutorial.TutorialPrefs
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RepositoriesKeyValueTest {
    private lateinit var storage: InMemoryKeyValueStorage

    @BeforeTest
    fun setUp() {
        storage = InMemoryKeyValueStorage()
    }

    @Test
    fun tema_repository_salva_e_recupera() {
        val repo = TemaRepository(storage)
        assertEquals("default_theme", repo.getTemaSelezionatoId("default_theme"))

        repo.setTemaSelezionatoId("retro_dark")
        assertEquals("retro_dark", repo.getTemaSelezionatoId("default_theme"))
    }

    @Test
    fun tutorial_completion_repository_roundtrip() {
        val repo = TutorialCompletionRepository(storage)
        assertFalse(repo.completato)

        repo.completato = true
        assertTrue(repo.completato)

        repo.reset()
        assertFalse(repo.completato)
    }

    @Test
    fun tutorial_prefs_roundtrip() {
        val prefs = TutorialPrefs(storage)
        assertFalse(prefs.visto)

        prefs.visto = true
        assertTrue(prefs.visto)

        prefs.cancella()
        assertFalse(prefs.visto)
    }
}
