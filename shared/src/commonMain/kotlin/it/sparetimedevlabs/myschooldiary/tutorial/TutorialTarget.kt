package it.sparetimedevlabs.myschooldiary.tutorial

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned

/**
 * Registro reattivo per memorizzare i rettangoli di delimitazione (bounding box)
 * dei bersagli del tutorial identificati da una chiave univoca [id].
 *
 * Utilizza [mutableStateMapOf] in modo che la UI Compose (es. l'overlay o la manina puntatore)
 * possa osservare le variazioni di posizione dei componenti bersaglio e ricomporsi reattivamente.
 */
class RegistroBersagli {
    private val bersagli = mutableStateMapOf<String, Rect>()

    fun registra(id: String, rect: Rect) {
        bersagli[id] = rect
    }

    fun rect(id: String?): Rect? = if (id != null) bersagli[id] else null
}

/**
 * CompositionLocal per fornire il [RegistroBersagli] attivo nella gerarchia Compose.
 * Se nullo, il tutorial non è attivo e i modifier [tutorialTarget] risulteranno no-op.
 */
val LocalRegistroBersagli = compositionLocalOf<RegistroBersagli?> { null }

/**
 * Registra la posizione del componente nel [registro] bersagli specificato.
 *
 * Le coordinate registrate sono calcolate tramite [boundsInRoot], coerentemente
 * con il sistema di coordinate radice utilizzato dall'overlay del tutorial (`TutorialOverlay`).
 */
fun Modifier.tutorialTarget(id: String, registro: RegistroBersagli): Modifier =
    this.onGloballyPositioned { coordinates ->
        if (coordinates.isAttached) {
            registro.registra(id, coordinates.boundsInRoot())
        }
    }

/**
 * Registra la posizione del componente leggendo il [LocalRegistroBersagli] corrente.
 * Se [LocalRegistroBersagli] è nullo (es. normale esecuzione dell'app senza tutorial),
 * questo modifier non compie alcuna operazione.
 *
 * Le coordinate sono espresse nello spazio radice della finestra ([boundsInRoot]),
 * perfettamente allineate con l'overlay del tutorial.
 */
fun Modifier.tutorialTarget(id: String): Modifier = this.composed {
    val registro = LocalRegistroBersagli.current ?: return@composed Modifier
    tutorialTarget(id, registro)
}
