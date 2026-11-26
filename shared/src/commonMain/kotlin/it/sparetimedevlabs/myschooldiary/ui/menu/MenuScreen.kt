package it.sparetimedevlabs.myschooldiary.ui.menu

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.sparetimedevlabs.myschooldiary.design.DataHeaderFormatter
import it.sparetimedevlabs.myschooldiary.design.PixelFont
import it.sparetimedevlabs.myschooldiary.design.PixelPalette
import it.sparetimedevlabs.myschooldiary.design.PixelRetroButton
import it.sparetimedevlabs.myschooldiary.design.RetroGameScaffold
import it.sparetimedevlabs.myschooldiary.design.StileDiarioCorrente
import it.sparetimedevlabs.myschooldiary.design.TestoPixelNitido
import it.sparetimedevlabs.myschooldiary.design.UiFontSizes
import it.sparetimedevlabs.myschooldiary.model.oggi
import it.sparetimedevlabs.myschooldiary.tutorial.tutorialTarget
import it.sparetimedevlabs.myschooldiary.ui.navigazione.Destinazione
import kotlinx.datetime.LocalDate

val VOCI_MENU_DEFAULT = listOf(
    Destinazione.DIARIO,
    Destinazione.ORARIO,
    Destinazione.MATERIE,
    Destinazione.IMPOSTAZIONI,
    Destinazione.ALERT,
    Destinazione.TUTORIAL
)

@Composable
fun MenuScreen(
    badgeAlert: Int,
    onSelezionaDestinazione: (Destinazione) -> Unit,
    onChiudiMenu: () -> Unit,
    modifier: Modifier = Modifier,
    dataOggi: LocalDate = oggi()
) {
    val vociMenu = VOCI_MENU_DEFAULT

    RetroGameScaffold(
        titolo = "MENU",
        dataTesto = DataHeaderFormatter.formatta(dataOggi),
        modifier = modifier,
        onApriMenu = onChiudiMenu,
        menuAttivo = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            vociMenu.forEach { dest ->
                val tutorialTargetId = when (dest) {
                    Destinazione.ALERT -> "voce_alert"
                    Destinazione.IMPOSTAZIONI -> "btn_impostazioni"
                    Destinazione.ORARIO -> "btn_orario"
                    else -> null
                }
                MenuVoceCard(
                    destinazione = dest,
                    badge = if (dest == Destinazione.ALERT) badgeAlert else 0,
                    onClick = { onSelezionaDestinazione(dest) },
                    modifier = if (tutorialTargetId != null) {
                        Modifier.tutorialTarget(tutorialTargetId)
                    } else {
                        Modifier
                    }
                )
            }
        }
    }
}

@Composable
private fun MenuVoceCard(
    destinazione: Destinazione,
    badge: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val usaStileShiba = StileDiarioCorrente.stile.mostraScrollbarFolder

    PixelRetroButton(
        attivo = false,
        onClick = onClick,
        modifier = modifier
            .testTag("menu_voce_${destinazione.id}")
            .fillMaxWidth()
            .height(56.dp),
        colore = PixelPalette.PULSANTE_PANNELLO_CHIARO
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (usaStileShiba) {
                TestoPixelNitido(
                    text = destinazione.etichetta,
                    color = Color(PixelPalette.TESTO),
                    targetFontSizeSp = UiFontSizes.testoPulsante,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Text(
                    text = destinazione.etichetta,
                    fontFamily = PixelFont.famiglia,
                    fontWeight = FontWeight.Bold,
                    fontSize = UiFontSizes.testoPulsante.sp,
                    color = Color(PixelPalette.CONTORNO)
                )
            }

            if (badge > 0) {
                if (usaStileShiba) {
                    TestoPixelNitido(
                        text = badge.toString(),
                        color = Color(PixelPalette.TESTO),
                        targetFontSizeSp = UiFontSizes.testoPulsante,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Text(
                        text = badge.toString(),
                        fontFamily = PixelFont.famiglia,
                        fontWeight = FontWeight.Bold,
                        fontSize = UiFontSizes.testoPulsante.sp,
                        color = Color(PixelPalette.CONTORNO)
                    )
                }
            }
        }
    }
}
