package it.sparetimedevlabs.myschooldiary.tutorial

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue

@Stable
class TutorialState(
    val passi: List<PassoTutorial>,
    indiceIniziale: Int = 0,
) {
    init {
        require(passi.isNotEmpty()) { "I passi del tutorial non possono essere vuoti" }
    }

    var indice: Int by mutableIntStateOf(indiceIniziale.coerceIn(0, passi.lastIndex))
        private set

    val passo: PassoTutorial
        get() = passi[indice]

    val primo: Boolean
        get() = indice == 0

    fun avanti(): Boolean {
        if (indice >= passi.lastIndex) {
            return true
        }
        indice++
        return false
    }

    fun indietro() {
        if (indice > 0) {
            indice--
        }
    }

    companion object {
        fun Saver(passi: List<PassoTutorial>): Saver<TutorialState, Int> = Saver(
            save = { it.indice },
            restore = { indiceSalvato ->
                TutorialState(passi = passi, indiceIniziale = indiceSalvato)
            }
        )
    }
}
