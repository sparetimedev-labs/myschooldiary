package it.sparetimedevlabs.myschooldiary.ui.orario

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import it.sparetimedevlabs.myschooldiary.ui.navigazione.PlatformBackHandler
import it.sparetimedevlabs.myschooldiary.data.diario.RigaOrario
import it.sparetimedevlabs.myschooldiary.design.CondividiButton
import it.sparetimedevlabs.myschooldiary.design.DataHeaderFormatter
import it.sparetimedevlabs.myschooldiary.design.ModificaButton
import it.sparetimedevlabs.myschooldiary.design.PixelFont
import it.sparetimedevlabs.myschooldiary.design.PixelPalette
import it.sparetimedevlabs.myschooldiary.design.PixelRetroButton
import it.sparetimedevlabs.myschooldiary.design.RetroGameScaffold
import it.sparetimedevlabs.myschooldiary.design.StileDiarioCorrente
import it.sparetimedevlabs.myschooldiary.design.TemaShibaInu
import it.sparetimedevlabs.myschooldiary.design.TestoPixelNitido
import it.sparetimedevlabs.myschooldiary.design.UiFontSizes
import it.sparetimedevlabs.myschooldiary.model.ProfiloMateria
import it.sparetimedevlabs.myschooldiary.model.oggi
import kotlinx.datetime.LocalDate

val SLOTS_ORARIO = (8..13).toList()

@Composable
fun OrarioScreen(
    viewModel: OrarioViewModel,
    onApriMenu: () -> Unit,
    modifier: Modifier = Modifier,
    onChiudiOrario: () -> Unit = {},
    onToggleCalendario: () -> Unit = {},
    dataOggi: LocalDate = oggi(),
    menuAttivo: Boolean = false,
    onCondividiOrario: (() -> Unit)? = null,
    provenienzaDaMenu: Boolean = false
) {
    val tabAttiva by viewModel.tabAttiva.collectAsState()
    val modificaAttiva by viewModel.modificaAttiva.collectAsState()
    val giornoSelezionato by viewModel.giornoSelezionato.collectAsState()
    val orarioSettimana by viewModel.orarioSettimana.collectAsState()
    val profiliMateria by viewModel.profiliMateria.collectAsState()

    OrarioScreen(
        tabAttiva = tabAttiva,
        modificaAttiva = modificaAttiva,
        onToggleModifica = { viewModel.toggleModifica() },
        giornoSelezionato = giornoSelezionato,
        orario = orarioSettimana,
        profiliMateria = profiliMateria,
        onTabSelezionata = { viewModel.impostaTab(it) },
        onGiornoSelezionato = { viewModel.impostaGiorno(it) },
        onSalvaSlot = { g, slot, mat -> viewModel.salvaMateriaNelloSlot(g, slot, mat) },
        onCondividiOrario = onCondividiOrario ?: { viewModel.condividiOrario() },
        onApriMenu = onApriMenu,
        onChiudiOrario = onChiudiOrario,
        onToggleCalendario = onToggleCalendario,
        modifier = modifier,
        dataOggi = dataOggi,
        menuAttivo = menuAttivo,
        provenienzaDaMenu = provenienzaDaMenu
    )
}

@Composable
fun OrarioScreen(
    tabAttiva: OrarioTab,
    giornoSelezionato: Int,
    orario: List<RigaOrario>,
    profiliMateria: List<ProfiloMateria>,
    onTabSelezionata: (OrarioTab) -> Unit,
    onGiornoSelezionato: (Int) -> Unit,
    onSalvaSlot: (giorno: Int, slot: Int, materia: String) -> Unit,
    onApriMenu: () -> Unit,
    modifier: Modifier = Modifier,
    onChiudiOrario: () -> Unit = {},
    onToggleCalendario: () -> Unit = {},
    dataOggi: LocalDate = oggi(),
    menuAttivo: Boolean = false,
    onCondividiOrario: () -> Unit = {},
    provenienzaDaMenu: Boolean = false,
    modificaAttiva: Boolean = false,
    onToggleModifica: () -> Unit = {}
) {
    val effettivaModifica = modificaAttiva || tabAttiva == OrarioTab.EDIT
    val tabFolder = if (tabAttiva == OrarioTab.EDIT) OrarioTab.GIORNO else tabAttiva

    PlatformBackHandler(enabled = effettivaModifica) {
        onToggleModifica()
    }

    RetroGameScaffold(
        titolo = "ORARIO",
        dataTesto = DataHeaderFormatter.formatta(dataOggi),
        modifier = modifier,
        onApriMenu = onApriMenu,
        menuAttivo = menuAttivo,
        usaFramePredefinito = false,
        footerAzioniSinistra = {
            CondividiButton(
                onClick = onCondividiOrario
            )
            ModificaButton(
                attivo = effettivaModifica,
                onClick = onToggleModifica
            )
        }
    ) {
        val usaStileShiba = StileDiarioCorrente.stile.mostraScrollbarFolder
        val paddingOrizzontale = if (usaStileShiba) 12.dp else 16.dp
        val paddingVerticale = if (usaStileShiba) 4.dp else 8.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = paddingOrizzontale, vertical = paddingVerticale)
        ) {
            OrarioFolderBox(
                tabAttiva = tabFolder,
                onTabSelezionata = onTabSelezionata,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(bottom = if (usaStileShiba) 0.dp else 8.dp)
            ) {
                if (effettivaModifica) {
                    TabEdit(
                        giornoSelezionato = giornoSelezionato,
                        onGiornoSelezionato = onGiornoSelezionato,
                        orario = orario.filter { it.giorno == giornoSelezionato },
                        profiliMateria = profiliMateria,
                        onSalva = { slot, mat -> onSalvaSlot(giornoSelezionato, slot, mat) }
                    )
                } else {
                    when (tabFolder) {
                        OrarioTab.GIORNO -> TabGiorno(
                            giornoSelezionato = giornoSelezionato,
                            onGiornoSelezionato = onGiornoSelezionato,
                            orario = orario.filter { it.giorno == giornoSelezionato }
                        )
                        OrarioTab.SETTIMANA -> TabSettimana(
                            orario = orario
                        )
                        else -> Unit
                    }
                }
            }
        }
    }
}

@Composable
fun SelettoreGiorni(
    giornoSelezionato: Int,
    onGiornoSelezionato: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val usaStileShiba = StileDiarioCorrente.stile.mostraScrollbarFolder
    val giorni = listOf(1 to "L", 2 to "M", 3 to "M", 4 to "G", 5 to "V")
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        giorni.forEach { (num, etichetta) ->
            val attivo = num == giornoSelezionato
            val colore = if (usaStileShiba) {
                if (attivo) TemaShibaInu.COLORE_PULSANTE_VERDE else TemaShibaInu.COLORE_PULSANTE_NEUTRO
            } else {
                if (attivo) PixelPalette.TAB_ATTIVO_GIALLO else PixelPalette.TAB_INATTIVO_GRIGIO
            }
            val coloreBevel = if (usaStileShiba) {
                if (attivo) TemaShibaInu.COLORE_PULSANTE_VERDE_BEVEL else TemaShibaInu.COLORE_PULSANTE_NEUTRO_BEVEL
            } else {
                if (attivo) PixelPalette.OGGI_BEVEL_OCRA else PixelPalette.TAB_INATTIVO_BEVEL
            }
            val coloreTesto = if (usaStileShiba) {
                if (attivo) Color(TemaShibaInu.COLORE_PULSANTE_VERDE_BORDO) else Color(PixelPalette.TESTO)
            } else {
                if (attivo) Color(PixelPalette.CONTORNO) else Color(PixelPalette.GRIGIO_FATTO)
            }

            PixelRetroButton(
                attivo = attivo,
                onClick = { onGiornoSelezionato(num) },
                colore = colore,
                coloreBevel = coloreBevel,
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .testTag("orario_giorno_$num")
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (usaStileShiba) {
                        TestoPixelNitido(
                            text = etichetta,
                            color = coloreTesto,
                            targetFontSizeSp = UiFontSizes.materiaRiga,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Text(
                            text = etichetta,
                            fontFamily = PixelFont.famiglia,
                            fontWeight = FontWeight.Bold,
                            fontSize = UiFontSizes.calendarioGiorniLettera.sp,
                            color = coloreTesto
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TabGiorno(
    giornoSelezionato: Int,
    onGiornoSelezionato: (Int) -> Unit,
    orario: List<RigaOrario>,
    modifier: Modifier = Modifier
) {
    val usaStileShiba = StileDiarioCorrente.stile.mostraScrollbarFolder
    val spacingRighe = if (usaStileShiba) OrarioStileConfig.SPACING_CASELLE_DP else 4.dp

    Column(modifier = modifier.fillMaxSize()) {
        SelettoreGiorni(giornoSelezionato, onGiornoSelezionato)
        Spacer(modifier = Modifier.height(10.dp))
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(spacingRighe),
            modifier = Modifier.fillMaxSize()
        ) {
            items(SLOTS_ORARIO) { slot ->
                val riga = orario.find { it.slot == slot }
                RigaSlotOrario(
                    slot = slot,
                    materia = riga?.materia ?: "",
                    usaStileShiba = usaStileShiba
                )
            }
        }
    }
}

@Composable
fun TabSettimana(
    orario: List<RigaOrario>,
    modifier: Modifier = Modifier
) {
    val usaStileShiba = StileDiarioCorrente.stile.mostraScrollbarFolder

    Column(modifier = modifier.fillMaxSize()) {
        val etichetteGiorni = listOf("L", "M", "M", "G", "V")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            etichetteGiorni.forEach {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (usaStileShiba) {
                        TestoPixelNitido(
                            text = it,
                            color = Color(PixelPalette.CONTORNO),
                            targetFontSizeSp = UiFontSizes.giornoSettimanaHeader,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Text(
                            text = it,
                            fontFamily = PixelFont.famiglia,
                            fontWeight = FontWeight.Bold,
                            fontSize = UiFontSizes.giornoSettimanaHeader.sp,
                            color = Color(PixelPalette.CONTORNO),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(SLOTS_ORARIO) { slot ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    (1..5).forEach { giorno ->
                        val riga = orario.find { it.giorno == giorno && it.slot == slot }
                        val matAbbrev = riga?.materia?.take(3)?.lowercase()?.replaceFirstChar { it.uppercase() } ?: ""
                        if (usaStileShiba) {
                            CasellaOrario(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(OrarioStileConfig.ALTEZZA_CASELLA_DP),
                                contentAlignment = Alignment.Center
                            ) {
                                TestoPixelNitido(
                                    text = matAbbrev,
                                    color = Color(PixelPalette.CONTORNO),
                                    targetFontSizeSp = UiFontSizes.materiaSettimana,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Clip
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .background(Color(PixelPalette.PANNELLO))
                                    .border(2.dp, Color(PixelPalette.CONTORNO)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = matAbbrev,
                                    fontFamily = PixelFont.famiglia,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = UiFontSizes.materiaSettimana.sp,
                                    color = Color(PixelPalette.TESTO),
                                    maxLines = 1,
                                    overflow = TextOverflow.Clip
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TabEdit(
    giornoSelezionato: Int,
    onGiornoSelezionato: (Int) -> Unit,
    orario: List<RigaOrario>,
    profiliMateria: List<ProfiloMateria>,
    onSalva: (Int, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val usaStileShiba = StileDiarioCorrente.stile.mostraScrollbarFolder
    val spacingSlot = if (usaStileShiba) OrarioStileConfig.SPACING_CASELLE_DP else 4.dp
    var slotSelezionato by rememberSaveable { mutableStateOf<Int?>(null) }
    var materiaSelezionata by remember { mutableStateOf<ProfiloMateria?>(null) }
    var testoManuale by rememberSaveable { mutableStateOf("") }

    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        SelettoreGiorni(
            giornoSelezionato = giornoSelezionato,
            onGiornoSelezionato = {
                onGiornoSelezionato(it)
                slotSelezionato = null
                materiaSelezionata = null
                testoManuale = ""
            }
        )
        Spacer(modifier = Modifier.height(8.dp))

        Column(
            verticalArrangement = Arrangement.spacedBy(spacingSlot),
            modifier = Modifier.fillMaxWidth()
        ) {
            SLOTS_ORARIO.forEach { slot ->
                val riga = orario.find { it.slot == slot }
                val isSelected = slotSelezionato == slot

                if (usaStileShiba) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(OrarioStileConfig.ALTEZZA_CASELLA_DP)
                            .clickable {
                                val materia = materiaSelezionata
                                if (materia != null) {
                                    onSalva(slot, materia.materia)
                                    slotSelezionato = null
                                    materiaSelezionata = null
                                    testoManuale = ""
                                } else if (isSelected) {
                                    slotSelezionato = null
                                    testoManuale = ""
                                } else {
                                    slotSelezionato = slot
                                    testoManuale = riga?.materia ?: ""
                                }
                            }
                            .testTag("orario_slot_$slot"),
                        horizontalArrangement = Arrangement.spacedBy(OrarioStileConfig.SPACING_CASELLE_DP),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CasellaOrario(
                            selezionata = isSelected,
                            modifier = Modifier
                                .width(OrarioStileConfig.LARGHEZZA_CASELLA_ORA_DP)
                                .height(OrarioStileConfig.ALTEZZA_CASELLA_DP)
                        ) {
                            TestoPixelNitido(
                                text = "$slot",
                                color = Color(PixelPalette.CONTORNO),
                                targetFontSizeSp = UiFontSizes.materiaRiga,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        CasellaOrario(
                            selezionata = isSelected,
                            modifier = Modifier
                                .weight(1f)
                                .height(OrarioStileConfig.ALTEZZA_CASELLA_DP),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = OrarioStileConfig.PADDING_ORIZZONTALE_MATERIA_DP),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (isSelected) {
                                    BasicTextField(
                                        value = testoManuale,
                                        onValueChange = { nuovoTesto ->
                                            testoManuale = nuovoTesto
                                            onSalva(slot, nuovoTesto)
                                        },
                                        textStyle = TextStyle(
                                            fontFamily = PixelFont.famiglia,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = UiFontSizes.materiaRiga.sp,
                                            color = Color(PixelPalette.CONTORNO)
                                        ),
                                        cursorBrush = SolidColor(Color(PixelPalette.CONTORNO)),
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("orario_slot_input_$slot"),
                                        decorationBox = { innerTextField ->
                                            if (testoManuale.isEmpty()) {
                                                Text(
                                                    text = "Scrivi materia...",
                                                    fontFamily = PixelFont.famiglia,
                                                    fontSize = UiFontSizes.materiaRiga.sp,
                                                    color = Color(PixelPalette.GRIGIO_FATTO),
                                                    maxLines = 1
                                                )
                                            }
                                            innerTextField()
                                        }
                                    )
                                } else {
                                    TestoPixelNitido(
                                        text = riga?.materia ?: "",
                                        color = Color(PixelPalette.CONTORNO),
                                        targetFontSizeSp = UiFontSizes.materiaRiga,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                } else {
                    val coloreSfondo = if (isSelected) Color(PixelPalette.TAB_ATTIVO_GIALLO) else Color(PixelPalette.PANNELLO)
                    val coloreTesto = if (isSelected) Color(PixelPalette.CONTORNO) else Color(PixelPalette.TESTO)
                    val coloreSlot = if (isSelected) Color(PixelPalette.CONTORNO) else Color(PixelPalette.ACCENTO)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .background(coloreSfondo)
                            .border(2.dp, Color(PixelPalette.CONTORNO))
                            .clickable {
                                val materia = materiaSelezionata
                                if (materia != null) {
                                    onSalva(slot, materia.materia)
                                    slotSelezionato = null
                                    materiaSelezionata = null
                                    testoManuale = ""
                                } else if (isSelected) {
                                    slotSelezionato = null
                                    testoManuale = ""
                                } else {
                                    slotSelezionato = slot
                                    testoManuale = riga?.materia ?: ""
                                }
                            }
                            .testTag("orario_slot_$slot"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.width(44.dp).fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$slot",
                                fontFamily = PixelFont.famiglia,
                                fontWeight = FontWeight.Bold,
                                fontSize = UiFontSizes.inputLogin.sp,
                                color = coloreSlot
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .fillMaxHeight()
                                .background(Color(PixelPalette.CONTORNO))
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (isSelected) {
                                BasicTextField(
                                    value = testoManuale,
                                    onValueChange = { nuovoTesto ->
                                        testoManuale = nuovoTesto
                                        onSalva(slot, nuovoTesto)
                                    },
                                    textStyle = TextStyle(
                                        fontFamily = PixelFont.famiglia,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = UiFontSizes.materiaRiga.sp,
                                        color = Color(PixelPalette.CONTORNO)
                                    ),
                                    cursorBrush = SolidColor(Color(PixelPalette.CONTORNO)),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("orario_slot_input_$slot"),
                                    decorationBox = { innerTextField ->
                                        if (testoManuale.isEmpty()) {
                                            Text(
                                                text = "Scrivi materia...",
                                                fontFamily = PixelFont.famiglia,
                                                fontSize = UiFontSizes.materiaRiga.sp,
                                                color = Color(PixelPalette.GRIGIO_FATTO),
                                                maxLines = 1
                                            )
                                        }
                                        innerTextField()
                                    }
                                )
                            } else {
                                Text(
                                    text = riga?.materia ?: "",
                                    fontFamily = PixelFont.famiglia,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = UiFontSizes.materiaRiga.sp,
                                    color = coloreTesto,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Inventario materie
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
        ) {
            if (profiliMateria.isEmpty()) {
                if (usaStileShiba) {
                    CasellaOrario(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        TestoPixelNitido(
                            text = "Nessuna materia.\nSincronizza per caricare le materie.",
                            color = Color(PixelPalette.TESTO_ATTENUATO),
                            targetFontSizeSp = UiFontSizes.bodySmall
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .background(Color(PixelPalette.PANNELLO))
                            .border(2.dp, Color(PixelPalette.CONTORNO))
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Nessuna materia.\nSincronizza per caricare le materie.",
                            fontFamily = PixelFont.famiglia,
                            fontSize = UiFontSizes.bodySmall.sp,
                            color = Color(PixelPalette.TESTO_ATTENUATO),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    profiliMateria.chunked(5).forEach { riga ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            riga.forEach { mat ->
                                val isSelected = materiaSelezionata?.pkMateria == mat.pkMateria
                                val matAbbrev = mat.materia.take(3).lowercase().replaceFirstChar { it.uppercase() }

                                if (usaStileShiba) {
                                    val colore = if (isSelected) TemaShibaInu.COLORE_PULSANTE_VERDE else TemaShibaInu.COLORE_PULSANTE_NEUTRO
                                    val coloreBevel = if (isSelected) TemaShibaInu.COLORE_PULSANTE_VERDE_BEVEL else TemaShibaInu.COLORE_PULSANTE_NEUTRO_BEVEL
                                    val coloreTesto = if (isSelected) Color(TemaShibaInu.COLORE_PULSANTE_VERDE_BORDO) else Color(PixelPalette.TESTO)

                                    PixelRetroButton(
                                        attivo = isSelected,
                                        colore = colore,
                                        coloreBevel = coloreBevel,
                                        onClick = {
                                            val slot = slotSelezionato
                                            if (slot != null) {
                                                onSalva(slot, mat.materia)
                                                slotSelezionato = null
                                                materiaSelezionata = null
                                                testoManuale = ""
                                            } else {
                                                materiaSelezionata = if (isSelected) null else mat
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(OrarioStileConfig.ALTEZZA_CASELLA_DP)
                                            .testTag("orario_materia_${mat.pkMateria}")
                                    ) {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            TestoPixelNitido(
                                                text = matAbbrev,
                                                color = coloreTesto,
                                                targetFontSizeSp = UiFontSizes.materiaSettimana,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Clip
                                            )
                                        }
                                    }
                                } else {
                                    val coloreSfondo = if (isSelected) Color(PixelPalette.TAB_ATTIVO_GIALLO) else Color(PixelPalette.PANNELLO)
                                    val coloreTesto = if (isSelected) Color(PixelPalette.CONTORNO) else Color(PixelPalette.TESTO)

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(38.dp)
                                            .background(coloreSfondo)
                                            .border(2.dp, Color(PixelPalette.CONTORNO))
                                            .clickable {
                                                val slot = slotSelezionato
                                                if (slot != null) {
                                                    onSalva(slot, mat.materia)
                                                    slotSelezionato = null
                                                    materiaSelezionata = null
                                                    testoManuale = ""
                                                } else {
                                                    materiaSelezionata = if (isSelected) null else mat
                                                }
                                            }
                                            .testTag("orario_materia_${mat.pkMateria}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = matAbbrev,
                                            fontFamily = PixelFont.famiglia,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = UiFontSizes.materiaSettimana.sp,
                                            color = coloreTesto,
                                            maxLines = 1,
                                            overflow = TextOverflow.Clip
                                        )
                                    }
                                }
                            }
                            if (riga.size < 5) {
                                repeat(5 - riga.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

