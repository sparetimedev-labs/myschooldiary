package it.sparetimedevlabs.myschooldiary.ui

import it.sparetimedevlabs.myschooldiary.data.KeyValueStorage
import it.sparetimedevlabs.myschooldiary.data.TemaRepository
import it.sparetimedevlabs.myschooldiary.design.CatalogoTemi
import it.sparetimedevlabs.myschooldiary.design.GestoreTema
import it.sparetimedevlabs.myschooldiary.design.TemaRetroPixelArt
import it.sparetimedevlabs.myschooldiary.design.TemaShibaInu
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TemiViewModelTest {

    private class InMemoryStorage : KeyValueStorage {
        val map = mutableMapOf<String, Any?>()

        override fun getString(key: String, default: String?): String? =
            map[key] as? String ?: default

        override fun putString(key: String, value: String?) {
            if (value == null) {
                map.remove(key)
            } else {
                map[key] = value
            }
        }

        override fun getBoolean(key: String, default: Boolean): Boolean =
            map[key] as? Boolean ?: default

        override fun putBoolean(key: String, value: Boolean) {
            map[key] = value
        }

        override fun getInt(key: String, default: Int): Int =
            map[key] as? Int ?: default

        override fun putInt(key: String, value: Int) {
            map[key] = value
        }

        override fun getLong(key: String, default: Long): Long =
            map[key] as? Long ?: default

        override fun putLong(key: String, value: Long) {
            map[key] = value
        }

        override fun remove(key: String) {
            map.remove(key)
        }

        override fun clear() {
            map.clear()
        }
    }

    @Test
    fun inizializzazione_leggeTemaDaRepository() {
        val storage = InMemoryStorage()
        val repo = TemaRepository(storage)
        repo.setTemaSelezionatoId(TemaRetroPixelArt.id)

        val vm = TemiViewModel(temaRepository = repo)

        assertEquals(TemaRetroPixelArt.id, vm.temaSelezionato.value.id)
        assertEquals(TemaRetroPixelArt.id, GestoreTema.temaCorrente.value.id)
    }

    @Test
    fun inizializzazione_senzaSalvataggio_usaDefault() {
        val storage = InMemoryStorage()
        val repo = TemaRepository(storage)

        val vm = TemiViewModel(temaRepository = repo)

        assertEquals(CatalogoTemi.DEFAULT.id, vm.temaSelezionato.value.id)
        assertEquals(CatalogoTemi.DEFAULT.id, GestoreTema.temaCorrente.value.id)
    }

    @Test
    fun selezionaTema_aggiornaStatoEPersiste() {
        val storage = InMemoryStorage()
        val repo = TemaRepository(storage)
        val vm = TemiViewModel(temaRepository = repo)

        // DEFAULT è TemaShibaInu, quindi selezioniamo TemaRetroPixelArt
        val altroTema = if (CatalogoTemi.DEFAULT.id == TemaShibaInu.id) TemaRetroPixelArt else TemaShibaInu
        val esito = vm.selezionaTema(altroTema.id)

        assertTrue(esito)
        assertEquals(altroTema.id, vm.temaSelezionato.value.id)
        assertEquals(altroTema.id, repo.getTemaSelezionatoId(""))
        assertEquals(altroTema.id, GestoreTema.temaCorrente.value.id)
    }

    @Test
    fun selezionaTema_stessoTema_restituisceFalse() {
        val storage = InMemoryStorage()
        val repo = TemaRepository(storage)
        val vm = TemiViewModel(temaRepository = repo)

        val esito = vm.selezionaTema(CatalogoTemi.DEFAULT.id)

        assertFalse(esito)
    }

    @Test
    fun selezionaTema_temaInesistente_restituisceFalse() {
        val storage = InMemoryStorage()
        val repo = TemaRepository(storage)
        val vm = TemiViewModel(temaRepository = repo)

        val esito = vm.selezionaTema("tema_inesistente_xyz")

        assertFalse(esito)
    }
}
