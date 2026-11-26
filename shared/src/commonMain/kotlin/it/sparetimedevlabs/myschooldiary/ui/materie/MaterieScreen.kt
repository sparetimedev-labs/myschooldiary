package it.sparetimedevlabs.myschooldiary.ui.materie

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import it.sparetimedevlabs.myschooldiary.design.ConfigScrollMetrics
import it.sparetimedevlabs.myschooldiary.design.rememberScrollMetrics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import it.sparetimedevlabs.myschooldiary.design.CatalogoSprite
import it.sparetimedevlabs.myschooldiary.design.DataHeaderFormatter
import it.sparetimedevlabs.myschooldiary.design.MateriaChip
import it.sparetimedevlabs.myschooldiary.design.PixelButton
import it.sparetimedevlabs.myschooldiary.design.PixelPalette
import it.sparetimedevlabs.myschooldiary.design.RetroBoxConScroll
import it.sparetimedevlabs.myschooldiary.design.TemaShibaInu
import it.sparetimedevlabs.myschooldiary.design.RetroCard
import it.sparetimedevlabs.myschooldiary.design.RetroGameScaffold
import it.sparetimedevlabs.myschooldiary.design.StileDiarioCorrente
import it.sparetimedevlabs.myschooldiary.design.TestoPixelNitido
import it.sparetimedevlabs.myschooldiary.design.UiFontSizes
import it.sparetimedevlabs.myschooldiary.model.ProfiloMateria
import it.sparetimedevlabs.myschooldiary.model.oggi
import kotlinx.datetime.LocalDate

@Composable
fun MaterieScreen(
    viewModel: MaterieViewModel,
    modifier: Modifier = Modifier,
    onApriMenu: () -> Unit = {},
    menuAttivo: Boolean = false,
    dataOggi: LocalDate = oggi()
) {
    val profili by viewModel.stato.collectAsState()

    MaterieScreen(
        profili = profili,
        onCambiaIcona = { pk, icona -> viewModel.cambiaIcona(pk, icona) },
        onCambiaColore = { pk, colore -> viewModel.cambiaColore(pk, colore) },
        modifier = modifier,
        onApriMenu = onApriMenu,
        menuAttivo = menuAttivo,
        dataOggi = dataOggi
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MaterieScreen(
    profili: List<ProfiloMateria>,
    onCambiaIcona: (String, String?) -> Unit,
    onCambiaColore: (String, Int) -> Unit,
    modifier: Modifier = Modifier,
    onApriMenu: () -> Unit = {},
    menuAttivo: Boolean = false,
    dataOggi: LocalDate = oggi()
) {
    val usaStileShiba = StileDiarioCorrente.stile.mostraScrollbarFolder
    val listState = rememberLazyListState()
    val (scrollProgress, scrollThumbFraction) = listState.rememberScrollMetrics(CONFIG_SCROLL)

    RetroGameScaffold(
        titolo = "MATERIE",
        dataTesto = DataHeaderFormatter.formatta(dataOggi),
        modifier = modifier,
        onApriMenu = onApriMenu,
        menuAttivo = menuAttivo,
        usaFramePredefinito = false
    ) {
        RetroBoxConScroll(
            scrollProgress = scrollProgress,
            scrollThumbFraction = scrollThumbFraction,
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(profili, key = { it.pkMateria }) { profilo ->
                    MateriaCard(
                        profilo = profilo,
                        usaStileShiba = usaStileShiba,
                        onCambiaIcona = onCambiaIcona,
                        onCambiaColore = onCambiaColore
                    )
                }
            }
        }
    }
}

enum class SezioneSceltaMateria {
    ICONA,
    COLORE
}

internal val SezioneSceltaMateriaSaver: Saver<SezioneSceltaMateria?, String> = Saver(
    save = { it?.name ?: "NONE" },
    restore = { if (it == "NONE") null else runCatching { SezioneSceltaMateria.valueOf(it) }.getOrNull() }
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MateriaCard(
    profilo: ProfiloMateria,
    usaStileShiba: Boolean,
    onCambiaIcona: (String, String?) -> Unit,
    onCambiaColore: (String, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var sezioneAperta by rememberSaveable(profilo.pkMateria, stateSaver = SezioneSceltaMateriaSaver) {
        mutableStateOf<SezioneSceltaMateria?>(null)
    }

    RetroCard(
        premuto = false,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val spriteAttuale = profilo.icona?.let { CatalogoSprite.perNome(it) }
                MateriaChip(
                    sprite = spriteAttuale,
                    nome = profilo.materia,
                    colore = profilo.colore,
                    premuto = false,
                    dimensione = 24.dp,
                    mostraTimbro = false
                )
                Spacer(modifier = Modifier.width(12.dp))
                if (usaStileShiba) {
                    TestoPixelNitido(
                        text = profilo.materia,
                        color = Color(PixelPalette.TESTO),
                        targetFontSizeSp = UiFontSizes.materiaRiga,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Text(
                        text = profilo.materia,
                        color = Color(PixelPalette.TESTO),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PixelButton(
                    testo = "Icona",
                    attivo = sezioneAperta == SezioneSceltaMateria.ICONA,
                    primario = false,
                    onClick = {
                        sezioneAperta = if (sezioneAperta == SezioneSceltaMateria.ICONA) null else SezioneSceltaMateria.ICONA
                    },
                    modifier = Modifier.testTag("btn_icona_${profilo.pkMateria}")
                )
                PixelButton(
                    testo = "Colore",
                    attivo = sezioneAperta == SezioneSceltaMateria.COLORE,
                    primario = false,
                    onClick = {
                        sezioneAperta = if (sezioneAperta == SezioneSceltaMateria.COLORE) null else SezioneSceltaMateria.COLORE
                    },
                    modifier = Modifier.testTag("btn_colore_${profilo.pkMateria}")
                )
            }

            if (sezioneAperta == SezioneSceltaMateria.ICONA) {
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val nessunaSelezionata = profilo.icona == null || profilo.icona == ProfiloMateria.NESSUNA_ICONA
                    val bordoNessuna = if (usaStileShiba) {
                        if (nessunaSelezionata) 2.dp else 1.dp
                    } else {
                        1.dp
                    }
                    val coloreBordoNessuna = if (usaStileShiba) {
                        if (nessunaSelezionata) Color(PixelPalette.CONTORNO) else Color(TemaShibaInu.COLORE_SELETTORE_ICONA_BORDO_INATTIVO)
                    } else {
                        if (nessunaSelezionata) Color(PixelPalette.ACCENTO) else Color(PixelPalette.CONTORNO)
                    }
                    val coloreTestoNessuna = if (usaStileShiba) {
                        Color(PixelPalette.TESTO)
                    } else {
                        if (nessunaSelezionata) Color(PixelPalette.ACCENTO) else Color(PixelPalette.TESTO_DIMOSTRATIVO)
                    }
                    val modifierNessuna = Modifier
                        .then(
                            if (usaStileShiba && nessunaSelezionata) {
                                Modifier.background(Color(TemaShibaInu.COLORE_SELETTORE_ICONA_SFONDO_ATTIVO))
                            } else Modifier
                        )
                        .border(bordoNessuna, coloreBordoNessuna)
                        .clickable { onCambiaIcona(profilo.pkMateria, ProfiloMateria.NESSUNA_ICONA) }
                        .padding(horizontal = 6.dp, vertical = 2.dp)

                    Text(
                        text = "Nessuna",
                        color = coloreTestoNessuna,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = modifierNessuna
                    )

                    val iconeDisponibili = CatalogoSprite.iconePerMateria(profilo.materia)
                    iconeDisponibili.forEach { spr ->
                        val nomeSprite = spr.nome
                        val selezionato = profilo.icona == nomeSprite
                        val bordoIcona = if (selezionato) 2.dp else 1.dp
                        val coloreBordoIcona = if (usaStileShiba) {
                            if (selezionato) Color(PixelPalette.CONTORNO) else Color(TemaShibaInu.COLORE_SELETTORE_ICONA_BORDO_INATTIVO)
                        } else {
                            if (selezionato) Color(PixelPalette.ACCENTO) else Color(PixelPalette.CONTORNO)
                        }
                        Box(
                            modifier = Modifier
                                .then(
                                    if (usaStileShiba && selezionato) {
                                        Modifier.background(Color(TemaShibaInu.COLORE_SELETTORE_ICONA_SFONDO_ATTIVO))
                                    } else Modifier
                                )
                                .border(bordoIcona, coloreBordoIcona)
                                .clickable { onCambiaIcona(profilo.pkMateria, nomeSprite) }
                                .padding(2.dp)
                        ) {
                            MateriaChip(
                                sprite = spr,
                                nome = nomeSprite,
                                colore = profilo.colore,
                                premuto = false,
                                dimensione = 24.dp,
                                onClick = { onCambiaIcona(profilo.pkMateria, nomeSprite) },
                                mostraTimbro = false
                            )
                        }
                    }
                }
            } else if (sezioneAperta == SezioneSceltaMateria.COLORE) {
                Spacer(modifier = Modifier.height(10.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PixelPalette.COLORI_MATERIA.chunked(8).forEach { rigaColori ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rigaColori.forEach { colore ->
                                val selezionato = profilo.colore == colore
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .background(Color(colore))
                                        .then(
                                            if (selezionato) {
                                                Modifier.border(1.dp, Color(PixelPalette.BORDO_QUADRATINO_MATERIA))
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clickable { onCambiaColore(profilo.pkMateria, colore) }
                                        .testTag("selettore_colore_${profilo.pkMateria}_$colore")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private val CONFIG_SCROLL = ConfigScrollMetrics(
    thumbMin = 0.18f,
    thumbMax = 0.75f,
    thumbDefault = 0.28f,
    usaOffsetPixel = false
)



