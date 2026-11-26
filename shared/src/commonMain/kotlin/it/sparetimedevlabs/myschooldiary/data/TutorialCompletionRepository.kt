package it.sparetimedevlabs.myschooldiary.data

class TutorialCompletionRepository(
    private val storage: KeyValueStorage
) {
    var completato: Boolean
        get() = storage.getBoolean(CHIAVE_TUTORIAL_VISTO, false)
        set(value) {
            storage.putBoolean(CHIAVE_TUTORIAL_VISTO, value)
        }

    fun reset() {
        storage.remove(CHIAVE_TUTORIAL_VISTO)
    }

    companion object {
        const val CHIAVE_TUTORIAL_VISTO = "tutorial_visto"
    }
}
