package it.sparetimedevlabs.myschooldiary.tutorial

import it.sparetimedevlabs.myschooldiary.data.KeyValueStorage

class TutorialPrefs(
    private val storage: KeyValueStorage
) {
    var visto: Boolean
        get() = storage.getBoolean(CHIAVE_TUTORIAL_VISTO, false)
        set(value) {
            storage.putBoolean(CHIAVE_TUTORIAL_VISTO, value)
        }

    fun cancella() {
        storage.remove(CHIAVE_TUTORIAL_VISTO)
    }

    companion object {
        const val CHIAVE_TUTORIAL_VISTO = "tutorial_visto"
        const val NOME_PREFS = "didup_tutorial"
    }
}
