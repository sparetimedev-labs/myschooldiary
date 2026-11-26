package it.sparetimedevlabs.myschooldiary.tutorial

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.sparetimedevlabs.myschooldiary.design.PixelButton
import it.sparetimedevlabs.myschooldiary.design.PixelFont
import it.sparetimedevlabs.myschooldiary.design.PixelPalette
import it.sparetimedevlabs.myschooldiary.design.TestoPixelColorato
import kotlinx.coroutines.delay

/**
 * Verifica se la piattaforma corrente supporta nativamente l'effetto RenderEffect/Modifier.blur
 * con prestazioni e fedeltà grafiche adeguate.
 * - Su Android: supportato a partire da Android 12 (API 31+).
 * - Su iOS: supportato nativamente tramite Skia.
 */
expect fun platformSupportsRenderBlur(): Boolean

/**
 * Calcola il testo dell'indicatore di avanzamento passi (es. "3/10").
 */
fun calcolaTestoContatore(indice: Int, totale: Int): String {
    return "${indice + 1}/$totale"
}

/**
 * Determina se applicare l'effetto di sfocatura [Modifier.blur].
 */
fun deveApplicareBlur(sfocato: Boolean, supportaBlur: Boolean = platformSupportsRenderBlur()): Boolean {
    return sfocato && supportaBlur
}

/**
 * Calcola in modo puro il colore dello scrim oscurante del tutorial:
 * - Se non sfocato: Color.Transparent
 * - Se sfocato con supporto blur (Android 31+, iOS Skia): Color(0x6605050C) (velo leggero semi-trasparente)
 * - Se sfocato senza supporto blur (Android API < 31): Color(0xCC05050C) (scrim scuro ad alta opacità)
 */
fun calcolaScrimTutorial(sfocato: Boolean, supportaBlur: Boolean): Color {
    if (!sfocato) return Color.Transparent
    return if (supportaBlur) {
        Color(0x6605050C)
    } else {
        Color(0xCC05050C)
    }
}

/**
 * Determina il colore dello scrim semi-opaco o velo scuro delegando alla logica pura [calcolaScrimTutorial].
 */
fun coloreScrim(sfocato: Boolean, supportaBlur: Boolean = platformSupportsRenderBlur()): Color {
    return calcolaScrimTutorial(sfocato, supportaBlur)
}

/**
 * Determina se posizionare [HaruDialog] nella parte superiore dello schermo
 * per non coprire il bersaglio quando questo si trova nella metà inferiore (> 45% dell'altezza).
 */
fun devePosizionareDialogInAlto(bersaglioLocale: Rect?, altezzaTotalePx: Float): Boolean {
    return bersaglioLocale != null && bersaglioLocale.center.y > (altezzaTotalePx * 0.45f)
}

/**
 * Overlay del tutorial guidato da Haru.
 */
@Composable
fun TutorialOverlay(
    stato: TutorialState,
    registro: RegistroBersagli,
    onSchermata: (String) -> Unit,
    onFine: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    LaunchedEffect(stato.indice) {
        onSchermata(stato.passo.schermata)
    }

    var cliccaManina by remember(stato.indice) { mutableStateOf(false) }
    LaunchedEffect(stato.indice) {
        cliccaManina = false
        if (stato.passo.azione == AzioneTutorial.TAP) {
            delay(900L)
            cliccaManina = true
        }
    }

    var overlayOffsetInRoot by remember { mutableStateOf(Offset.Zero) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                if (coords.isAttached) {
                    overlayOffsetInRoot = coords.boundsInRoot().topLeft
                }
            }
    ) {
        val larghezzaTotalePx = constraints.maxWidth.toFloat()
        val altezzaTotalePx = constraints.maxHeight.toFloat()
        val blurSupportato = platformSupportsRenderBlur()

        // Layer 0: Content con sfocatura condizionale
        val blurModifier = if (deveApplicareBlur(stato.passo.sfocato, blurSupportato)) {
            Modifier.blur(8.dp)
        } else {
            Modifier
        }

        CompositionLocalProvider(LocalRegistroBersagli provides registro) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(blurModifier)
            ) {
                content()
            }
        }

        // Layer 1: Intercettatore di tocchi e scrim/velo scuro
        val scrimColor = calcolaScrimTutorial(stato.passo.sfocato, blurSupportato)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrimColor)
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            event.changes.forEach { it.consume() }
                        }
                    }
                }
        )

        // Layer 2: Manina puntatore sul bersaglio del passo
        val bersaglioRoot = registro.rect(stato.passo.bersaglio)
        val bersaglioLocale = bersaglioRoot?.translate(-overlayOffsetInRoot.x, -overlayOffsetInRoot.y)
        ManinaPuntatore(
            bersaglio = bersaglioLocale,
            clicca = cliccaManina,
            screenWidthPx = larghezzaTotalePx
        )

        // Layer 3: Barra superiore controlli (INDIETRO, contatore, SALTA)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(Color(PixelPalette.FONDO))
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                    )
                )
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PixelButton(
                testo = "INDIETRO",
                onClick = { stato.indietro() },
                enabled = !stato.primo,
                primario = false,
                modifier = Modifier.testTag("tutorial_indietro")
            )

            val testoContatore = remember(stato.indice, stato.passi.size) {
                calcolaTestoContatore(stato.indice, stato.passi.size)
            }
            TestoPixelColorato(
                text = testoContatore,
                colore = Color(PixelPalette.ACCENTO),
                style = TextStyle(
                    fontFamily = PixelFont.famiglia,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                ),
                coloreOmbra = Color.Transparent,
                offsetOmbra = 0.dp,
                modifier = Modifier.testTag("tutorial_contatore")
            )

            PixelButton(
                testo = "SALTA",
                onClick = onFine,
                enabled = true,
                primario = false,
                modifier = Modifier.testTag("tutorial_salta")
            )
        }

        // Layer 4: HaruDialog ancorato in alto se il bersaglio è in basso, altrimenti in basso
        val posizionaInAlto = devePosizionareDialogInAlto(bersaglioLocale, altezzaTotalePx)
        val dialogAlignment = if (posizionaInAlto) Alignment.TopCenter else Alignment.BottomCenter
        val dialogModifier = if (posizionaInAlto) {
            Modifier
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                    )
                )
                .padding(top = 56.dp, start = 16.dp, end = 16.dp)
        } else {
            Modifier
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
                    )
                )
                .padding(16.dp)
        }

        HaruDialog(
            testo = stato.passo.testo,
            chiaveAnimazione = stato.indice,
            onTocco = {
                val finito = stato.avanti()
                if (finito) {
                    onFine()
                }
            },
            modifier = Modifier
                .align(dialogAlignment)
                .fillMaxWidth()
                .then(dialogModifier)
        )
    }
}
