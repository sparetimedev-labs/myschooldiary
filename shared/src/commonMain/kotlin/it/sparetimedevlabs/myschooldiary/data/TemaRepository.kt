package it.sparetimedevlabs.myschooldiary.data

class TemaRepository(
    private val storage: KeyValueStorage
) {
    fun getTemaSelezionatoId(defaultId: String): String {
        return storage.getString(CHIAVE_TEMA_SELEZIONATO, defaultId) ?: defaultId
    }

    fun setTemaSelezionatoId(id: String) {
        storage.putString(CHIAVE_TEMA_SELEZIONATO, id)
    }

    companion object {
        const val CHIAVE_TEMA_SELEZIONATO = "tema_selezionato"
    }
}
