package it.sparetimedevlabs.myschooldiary.ui.impostazioni

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.sparetimedevlabs.myschooldiary.design.ConfigScrollMetrics
import it.sparetimedevlabs.myschooldiary.design.DataHeaderFormatter
import it.sparetimedevlabs.myschooldiary.design.PixelButton
import it.sparetimedevlabs.myschooldiary.design.PixelFont
import it.sparetimedevlabs.myschooldiary.design.PixelPalette
import it.sparetimedevlabs.myschooldiary.design.RetroBoxConScroll
import it.sparetimedevlabs.myschooldiary.design.RetroCard
import it.sparetimedevlabs.myschooldiary.design.RetroGameScaffold
import it.sparetimedevlabs.myschooldiary.design.RetroTextField
import it.sparetimedevlabs.myschooldiary.design.StileDiarioCorrente
import it.sparetimedevlabs.myschooldiary.design.TestoPixelNitido
import it.sparetimedevlabs.myschooldiary.design.UiFontSizes
import it.sparetimedevlabs.myschooldiary.design.rememberScrollMetrics
import it.sparetimedevlabs.myschooldiary.model.oggi
import it.sparetimedevlabs.myschooldiary.ui.alunno.ConSelezioneAlunno
import kotlinx.coroutines.launch
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

private val CONFIG_SCROLL = ConfigScrollMetrics.STANDARD

@Composable
fun ImpostazioniScreen(
    viewModel: ImpostazioniViewModel,
    onEsci: () -> Unit,
    modifier: Modifier = Modifier,
    onApriMenu: () -> Unit = {},
    menuAttivo: Boolean = false,
    dataOggi: LocalDate = oggi(),
    onEsportaBackup: (() -> Unit)? = null,
    onImportaBackup: (() -> Unit)? = null,
    onSalvaPayloadGrezzo: (() -> Unit)? = null
) {
    val meta by viewModel.meta.collectAsState()
    val versioneCorrente by viewModel.versioneCorrente.collectAsState()
    val erroreVersione by viewModel.erroreVersione.collectAsState()
    val alunniDisponibili by viewModel.alunniDisponibili.collectAsState()
    val alunnoAttivoId by viewModel.alunnoAttivoId.collectAsState()
    var mostraSelezioneAlunno by remember { mutableStateOf(false) }
    val piuAlunni = alunniDisponibili.size > 1

    var testoVersione by remember { mutableStateOf("") }
    var messaggioStatoDati by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val usaStileShiba = StileDiarioCorrente.stile.mostraScrollbarFolder
    val listState = rememberLazyListState()
    val (scrollProgress, scrollThumbFraction) = listState.rememberScrollMetrics(CONFIG_SCROLL)
    val coloreTitoloSezione = if (usaStileShiba) Color(PixelPalette.TESTO) else Color(PixelPalette.ACCENTO)

    ConSelezioneAlunno(
        mostra = mostraSelezioneAlunno && piuAlunni,
        profili = alunniDisponibili,
        alunnoAttivoId = alunnoAttivoId,
        onSeleziona = { id ->
            mostraSelezioneAlunno = false
            viewModel.cambiaAlunno(id)
        },
        onAnnulla = { mostraSelezioneAlunno = false }
    ) {
    RetroGameScaffold(
        titolo = "IMPOSTAZIONI",
        dataTesto = DataHeaderFormatter.formatta(dataOggi),
        usaFramePredefinito = false,
        modifier = modifier.testTag("schermata_impostazioni"),
        onApriMenu = onApriMenu,
        menuAttivo = menuAttivo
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
                item {
                    RetroCard(
                        premuto = false,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            TitoloSezioneImpostazioni(
                                testo = "Stato sincronizzazione",
                                usaStileShiba = usaStileShiba,
                                coloreTitoloSezione = coloreTitoloSezione
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            val ultimoSuccesso = meta?.ultimoSuccesso
                            val dataFormattata = if (ultimoSuccesso != null) {
                                formattaTimestamp(ultimoSuccesso)
                            } else {
                                "Mai"
                            }
                            RigaInfoImpostazioni("Ultimo sync:", dataFormattata, usaStileShiba)
                            val errore = meta?.ultimoErrore
                            if (errore != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                RigaInfoImpostazioni("Ultimo errore:", errore, usaStileShiba, coloreValore = Color(PixelPalette.ERRORE))
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            PixelButton(
                                testo = "Sincronizza ora",
                                primario = false,
                                onClick = { viewModel.sincronizzaOra() },
                                modifier = Modifier.testTag("btn_sincronizza_ora")
                            )
                        }
                    }
                }

                item {
                    RetroCard(
                        premuto = false,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            TitoloSezioneImpostazioni(
                                testo = "Versione client Argo",
                                usaStileShiba = usaStileShiba,
                                coloreTitoloSezione = coloreTitoloSezione
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            RigaInfoImpostazioni("Versione in uso:", versioneCorrente, usaStileShiba)
                            Spacer(modifier = Modifier.height(8.dp))
                            RetroTextField(
                                value = testoVersione,
                                onValueChange = { testoVersione = it },
                                placeholder = "es. 2.1.0",
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (erroreVersione != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = erroreVersione ?: "",
                                    color = Color(PixelPalette.ERRORE),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PixelButton(
                                    testo = "Salva",
                                    onClick = {
                                        viewModel.aggiornaVersione(testoVersione)
                                        testoVersione = ""
                                    },
                                    modifier = Modifier.testTag("btn_salva_versione")
                                )
                                PixelButton(
                                    testo = "Ripristina predefinita",
                                    primario = false,
                                    onClick = { viewModel.resetVersionePredefinita() },
                                    modifier = Modifier.testTag("btn_reset_versione")
                                )
                            }
                        }
                    }
                }

                item {
                    RetroCard(
                        premuto = false,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            TitoloSezioneImpostazioni(
                                testo = "Dati utente",
                                usaStileShiba = usaStileShiba,
                                coloreTitoloSezione = coloreTitoloSezione
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            val avviaExport = {
                                if (onEsportaBackup != null) {
                                    onEsportaBackup()
                                } else {
                                    scope.launch {
                                        try {
                                            val ok = viewModel.esportaConGateway()
                                            messaggioStatoDati = if (ok) "Dati esportati con successo!" else "Esportazione backup eseguita."
                                        } catch (e: Exception) {
                                            messaggioStatoDati = "Errore esportazione: ${e.message}"
                                        }
                                    }
                                }
                            }
                            val avviaImport = {
                                if (onImportaBackup != null) {
                                    onImportaBackup()
                                } else {
                                    scope.launch {
                                        try {
                                            val esito = viewModel.importaConGateway()
                                            messaggioStatoDati = when (esito) {
                                                is ResultatoImport.Ok -> "Importati ${esito.sovrascritti} elementi!"
                                                is ResultatoImport.Rifiutato -> "File non valido: ${esito.motivi.firstOrNull()}"
                                                null -> null
                                            }
                                        } catch (e: Exception) {
                                            messaggioStatoDati = "Errore importazione: ${e.message}"
                                        }
                                    }
                                }
                            }

                            if (usaStileShiba) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PixelButton(
                                        testo = "Esporta dati",
                                        primario = false,
                                        onClick = { avviaExport() },
                                        modifier = Modifier.testTag("btn_esporta_dati")
                                    )
                                    PixelButton(
                                        testo = "Importa dati",
                                        primario = false,
                                        onClick = { avviaImport() },
                                        modifier = Modifier.testTag("btn_importa_dati")
                                    )
                                }
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PixelButton(
                                        testo = "Esporta dati",
                                        primario = false,
                                        onClick = { avviaExport() },
                                        modifier = Modifier.testTag("btn_esporta_dati")
                                    )
                                    PixelButton(
                                        testo = "Importa dati",
                                        primario = false,
                                        onClick = { avviaImport() },
                                        modifier = Modifier.testTag("btn_importa_dati")
                                    )
                                }
                            }
                            if (messaggioStatoDati != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = messaggioStatoDati ?: "",
                                    color = Color(PixelPalette.TESTO),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }

                if (viewModel.isDebug) {
                    item {
                        RetroCard(
                            premuto = false,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                TitoloSezioneImpostazioni(
                                    testo = "Debug",
                                    usaStileShiba = usaStileShiba,
                                    coloreTitoloSezione = coloreTitoloSezione
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                PixelButton(
                                    testo = "Salva ultimo payload grezzo",
                                    primario = false,
                                    onClick = {
                                        if (onSalvaPayloadGrezzo != null) {
                                            onSalvaPayloadGrezzo()
                                        } else {
                                            scope.launch {
                                                try {
                                                    val ok = viewModel.salvaPayloadGrezzoConGateway()
                                                    messaggioStatoDati = if (ok) "Payload salvato con successo!" else null
                                                } catch (e: Exception) {
                                                    messaggioStatoDati = "Errore durante il salvataggio: ${e.message}"
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("btn_salva_payload_grezzo")
                                )
                            }
                        }
                    }
                }

                item {
                    RetroCard(
                        premuto = false,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            TitoloSezioneImpostazioni(
                                testo = "Account",
                                usaStileShiba = usaStileShiba,
                                coloreTitoloSezione = coloreTitoloSezione
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            if (piuAlunni) {
                                val nomeAlunno = alunniDisponibili
                                    .firstOrNull { it.alunnoId == alunnoAttivoId }?.nominativo.orEmpty()
                                RigaInfoImpostazioni("Alunno:", nomeAlunno, usaStileShiba)
                                Spacer(modifier = Modifier.height(8.dp))
                                PixelButton(
                                    testo = "Cambia alunno",
                                    primario = false,
                                    onClick = { mostraSelezioneAlunno = true },
                                    modifier = Modifier.testTag("btn_cambia_alunno")
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                            PixelButton(
                                testo = "Disconnetti",
                                primario = false,
                                onClick = {
                                    viewModel.logout {
                                        onEsci()
                                    }
                                },
                                modifier = Modifier.testTag("btn_logout")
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
private fun TitoloSezioneImpostazioni(
    testo: String,
    usaStileShiba: Boolean,
    coloreTitoloSezione: Color
) {
    if (usaStileShiba) {
        TestoPixelNitido(
            text = testo.uppercase(),
            color = coloreTitoloSezione,
            targetFontSizeSp = UiFontSizes.materiaRiga,
            fontWeight = FontWeight.Bold
        )
    } else {
        Text(
            text = testo,
            fontFamily = PixelFont.famiglia,
            fontWeight = FontWeight.Bold,
            fontSize = UiFontSizes.materiaRiga.sp,
            color = coloreTitoloSezione
        )
    }
}

@Composable
private fun RigaInfoImpostazioni(
    etichetta: String,
    valore: String,
    usaStileShiba: Boolean,
    coloreValore: Color = Color(PixelPalette.TESTO)
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (usaStileShiba) {
            TestoPixelNitido(
                text = etichetta,
                color = Color(PixelPalette.TESTO_ATTENUATO),
                targetFontSizeSp = UiFontSizes.testoRiga,
                fontWeight = FontWeight.Bold
            )
            TestoPixelNitido(
                text = valore,
                color = coloreValore,
                targetFontSizeSp = UiFontSizes.testoRiga,
                fontWeight = FontWeight.Bold
            )
        } else {
            Text(
                text = etichetta,
                fontFamily = PixelFont.famiglia,
                fontSize = UiFontSizes.testoRiga.sp,
                color = Color(PixelPalette.TESTO_ATTENUATO)
            )
            Text(
                text = valore,
                fontFamily = PixelFont.famiglia,
                fontSize = UiFontSizes.testoRiga.sp,
                fontWeight = FontWeight.Bold,
                color = coloreValore
            )
        }
    }
}

private fun formattaTimestamp(epochMs: Long): String {
    val instant = Instant.fromEpochMilliseconds(epochMs)
    val dt = instant.toLocalDateTime(TimeZone.currentSystemDefault())
    val giorno = dt.dayOfMonth.toString().padStart(2, '0')
    val mese = dt.monthNumber.toString().padStart(2, '0')
    val anno = dt.year
    val ora = dt.hour.toString().padStart(2, '0')
    val min = dt.minute.toString().padStart(2, '0')
    return "$giorno/$mese/$anno $ora:$min"
}
