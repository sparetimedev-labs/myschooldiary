package it.sparetimedevlabs.myschooldiary.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class StatoCompitiGiorno {
    NESSUN_COMPITO,
    TUTTI_FATTI,
    INCOMPLETI
}

@Composable
fun IndicatoreCompiti(
    stato: StatoCompitiGiorno,
    modifier: Modifier = Modifier,
    dimensione: Dp = 6.dp,
    coloreTuttiFatti: Color = Color(PixelPalette.SUCCESSO),
    coloreIncompleti: Color = Color(PixelPalette.ERRORE)
) {
    if (stato == StatoCompitiGiorno.NESSUN_COMPITO) {
        Spacer(modifier = modifier.size(dimensione))
        return
    }

    val colore = when (stato) {
        StatoCompitiGiorno.TUTTI_FATTI -> coloreTuttiFatti
        StatoCompitiGiorno.INCOMPLETI -> coloreIncompleti
        StatoCompitiGiorno.NESSUN_COMPITO -> Color.Transparent
    }

    val tag = when (stato) {
        StatoCompitiGiorno.TUTTI_FATTI -> "indicatore_compiti_fatti"
        StatoCompitiGiorno.INCOMPLETI -> "indicatore_compiti_incompleti"
        StatoCompitiGiorno.NESSUN_COMPITO -> ""
    }

    Canvas(
        modifier = modifier
            .size(dimensione)
            .testTag(tag)
    ) {
        drawCircle(color = colore)
    }
}
