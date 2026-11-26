package it.sparetimedevlabs.myschooldiary.ui.alunno

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.sparetimedevlabs.myschooldiary.design.PixelButton
import it.sparetimedevlabs.myschooldiary.design.PixelFont
import it.sparetimedevlabs.myschooldiary.design.PixelPalette
import it.sparetimedevlabs.myschooldiary.design.PixelPanel
import it.sparetimedevlabs.myschooldiary.design.UiFontSizes
import it.sparetimedevlabs.myschooldiary.didup.ProfiloAlunno
import it.sparetimedevlabs.myschooldiary.tutorial.calcolaScrimTutorial
import it.sparetimedevlabs.myschooldiary.tutorial.deveApplicareBlur
import it.sparetimedevlabs.myschooldiary.tutorial.platformSupportsRenderBlur
import it.sparetimedevlabs.myschooldiary.ui.navigazione.PlatformBackHandler

/**
 * Mostra [content] e, quando [mostra] è `true`, lo sfoca (stesso pattern di `TutorialOverlay`)
 * sovrapponendo il dialog [SelezioneAlunnoDialog].
 */
@Composable
fun ConSelezioneAlunno(
    mostra: Boolean,
    profili: List<ProfiloAlunno>,
    alunnoAttivoId: String?,
    onSeleziona: (String) -> Unit,
    onAnnulla: (() -> Unit)?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier.fillMaxSize()) {
        val blurSupportato = platformSupportsRenderBlur()
        val blurModifier = if (mostra && deveApplicareBlur(sfocato = true, supportaBlur = blurSupportato)) {
            Modifier.blur(8.dp)
        } else {
            Modifier
        }
        Box(modifier = Modifier.fillMaxSize().then(blurModifier)) {
            content()
        }
        if (mostra) {
            SelezioneAlunnoDialog(
                profili = profili,
                alunnoAttivoId = alunnoAttivoId,
                onSeleziona = onSeleziona,
                onAnnulla = onAnnulla,
                blurSupportato = blurSupportato
            )
        }
    }
}

@Composable
fun SelezioneAlunnoDialog(
    profili: List<ProfiloAlunno>,
    alunnoAttivoId: String?,
    onSeleziona: (String) -> Unit,
    onAnnulla: (() -> Unit)?,
    modifier: Modifier = Modifier,
    blurSupportato: Boolean = platformSupportsRenderBlur()
) {
    PlatformBackHandler(enabled = onAnnulla != null) { onAnnulla?.invoke() }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(calcolaScrimTutorial(sfocato = true, supportaBlur = blurSupportato))
            .pointerInput(Unit) { detectTapGestures { } }
            .safeDrawingPadding()
            .padding(24.dp)
            .testTag("dialog_selezione_alunno"),
        contentAlignment = Alignment.Center
    ) {
        PixelPanel(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "SCEGLI ALUNNO",
                    fontFamily = PixelFont.famiglia,
                    fontWeight = FontWeight.Bold,
                    fontSize = UiFontSizes.materiaRiga.sp,
                    color = Color(PixelPalette.TESTO)
                )
                Spacer(modifier = Modifier.height(4.dp))
                profili.forEach { profilo ->
                    val etichetta = if (profilo.descrizioneScuola.isBlank()) {
                        profilo.nominativo
                    } else {
                        "${profilo.nominativo} - ${profilo.descrizioneScuola}"
                    }
                    PixelButton(
                        testo = etichetta,
                        onClick = { onSeleziona(profilo.alunnoId) },
                        attivo = profilo.alunnoId == alunnoAttivoId,
                        primario = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("alunno_${profilo.alunnoId}")
                    )
                }
                if (onAnnulla != null) {
                    PixelButton(
                        testo = "ANNULLA",
                        primario = false,
                        onClick = onAnnulla,
                        modifier = Modifier.fillMaxWidth().testTag("alunno_annulla")
                    )
                }
            }
        }
    }
}
