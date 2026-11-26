package it.sparetimedevlabs.myschooldiary.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val LocalFooterCompact = compositionLocalOf { false }

@Composable
fun RetroGameScaffold(
    titolo: String,
    dataTesto: String,
    modifier: Modifier = Modifier,
    coloreHeader: Color = Color(PixelPalette.INTESTAZIONE_RETRO),
    coloreFooter: Color = Color(PixelPalette.FOOTER_RETRO),
    footerAzioniSinistra: @Composable RowScope.() -> Unit = {},
    onApriMenu: () -> Unit,
    menuAttivo: Boolean = false,
    usaFramePredefinito: Boolean = true,
    body: @Composable () -> Unit
) {
    val stile = StileDiarioCorrente.stile
    val mostraPatternShiba = stile.mostraPatternSfondoShiba
    val usaFooterIncorniciato = stile.usaFooterIncorniciato

    val sfondoModifier = when {
        mostraPatternShiba -> Modifier.sfondoTema(
            coloreFondo = Color(PixelPalette.FONDO),
            mostraPatternShiba = true
        )
        coloreHeader != coloreFooter -> Modifier.background(
            Brush.verticalGradient(listOf(coloreHeader, coloreFooter))
        )
        else -> Modifier.background(coloreHeader)
    }

    val shadowOffset = with(LocalDensity.current) { 2.dp.toPx() }
    var footerHeightPx by remember { mutableIntStateOf(0) }
    val imeInsets = WindowInsets.ime
    val footerBottomInsets = WindowInsets.systemBars
        .union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)

    Column(
        modifier = modifier
            .fillMaxSize()
            .then(sfondoModifier)
    ) {
        // Header
        if (usaFooterIncorniciato) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .drawBehind {
                        disegnaPixelBox(
                            coloreSuperficie = coloreFooter,
                            coloreBevel = Color(TemaShibaInu.COLORE_BARRA_INCORNICIATA_BEVEL),
                            coloreContorno = Color(PixelPalette.CONTORNO),
                            coloreOmbra = Color(PixelPalette.OMBRA_GRIGIA),
                            coloreChiaro = Color(TemaShibaInu.COLORE_BARRA_INCORNICIATA_LUCE),
                            spessoreBordo = 2.dp.toPx(),
                            notch = 2.dp.toPx(),
                            altezzaBevel = 4.dp.toPx(),
                            altezzaOmbra = 3.dp.toPx(),
                            larghezzaOmbra = 3.dp.toPx()
                        )
                    }
                    .padding(start = 14.dp, end = 17.dp, top = 8.dp, bottom = 11.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TestoPixelNitido(
                        text = titolo.uppercase(),
                        color = Color(PixelPalette.CONTORNO),
                        targetFontSizeSp = UiFontSizes.titoloHeader,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(end = 8.dp)
                    )
                    TestoPixelNitido(
                        text = dataTesto.uppercase(),
                        color = Color(PixelPalette.CONTORNO),
                        targetFontSizeSp = UiFontSizes.dataHeader,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            val ombraHeader = Shadow(
                color = Color(PixelPalette.CONTORNO),
                offset = Offset(shadowOffset, shadowOffset),
                blurRadius = 0.1f
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(coloreHeader)
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = titolo.uppercase(),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(end = 8.dp),
                    fontFamily = PixelFont.famiglia,
                    fontWeight = FontWeight.Bold,
                    fontSize = UiFontSizes.titoloHeader.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = Color(PixelPalette.TAB_ATTIVO_GIALLO),
                    style = TextStyle(shadow = ombraHeader)
                )
                Text(
                    text = dataTesto.uppercase(),
                    fontFamily = PixelFont.famiglia,
                    fontWeight = FontWeight.Bold,
                    fontSize = UiFontSizes.dataHeader.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = Color.White,
                    style = TextStyle(shadow = ombraHeader)
                )
            }
        }

        // Body Frame (adatta lo spazio alla tastiera sottraendo l'altezza del footer coperto dall'IME)
        val bodyFrameModifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .windowInsetsPadding(
                imeInsets.exclude(WindowInsets(bottom = footerHeightPx))
            )
            .consumeWindowInsets(imeInsets)
            .padding(horizontal = 16.dp, vertical = 8.dp)

        if (usaFramePredefinito) {
            PixelPanel(
                colore = PixelPalette.BODY_FRAME_AZZURRO,
                ombra = 4f,
                modifier = bodyFrameModifier
                    .border(2.dp, Color(PixelPalette.CONTORNO))
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    body()
                }
            }
        } else {
            Box(modifier = bodyFrameModifier) {
                body()
            }
        }

        // Footer
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { footerHeightPx = it.height }
        ) {
            val isCompact = maxWidth < 400.dp
            CompositionLocalProvider(LocalFooterCompact provides isCompact) {
                if (usaFooterIncorniciato) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(footerBottomInsets)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .drawBehind {
                                disegnaPixelBox(
                                    coloreSuperficie = coloreFooter,
                                    coloreBevel = Color(TemaShibaInu.COLORE_BARRA_INCORNICIATA_BEVEL),
                                    coloreContorno = Color(PixelPalette.CONTORNO),
                                    coloreOmbra = Color(PixelPalette.OMBRA_GRIGIA),
                                    coloreChiaro = Color(TemaShibaInu.COLORE_BARRA_INCORNICIATA_LUCE),
                                    spessoreBordo = 2.dp.toPx(),
                                    notch = 2.dp.toPx(),
                                    altezzaBevel = 4.dp.toPx(),
                                    altezzaOmbra = 3.dp.toPx(),
                                    larghezzaOmbra = 3.dp.toPx()
                                )
                            }
                            .padding(start = 12.dp, end = 15.dp, top = 8.dp, bottom = 11.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f, fill = false),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                footerAzioniSinistra()
                            }
                            HamburgerMenuButton(
                                attivo = menuAttivo,
                                onClick = onApriMenu
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(coloreFooter)
                            .windowInsetsPadding(footerBottomInsets)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f, fill = false),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            footerAzioniSinistra()
                        }
                        HamburgerMenuButton(
                            attivo = menuAttivo,
                            onClick = onApriMenu
                        )
                    }
                }
            }
        }
    }
}
