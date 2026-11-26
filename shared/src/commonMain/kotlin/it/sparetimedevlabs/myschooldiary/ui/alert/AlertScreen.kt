package it.sparetimedevlabs.myschooldiary.ui.alert

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import it.sparetimedevlabs.myschooldiary.design.DataHeaderFormatter
import it.sparetimedevlabs.myschooldiary.design.PixelPalette
import it.sparetimedevlabs.myschooldiary.design.RetroBoxConScroll
import it.sparetimedevlabs.myschooldiary.design.RetroCard
import it.sparetimedevlabs.myschooldiary.design.RetroGameScaffold
import it.sparetimedevlabs.myschooldiary.design.StileDiarioCorrente
import it.sparetimedevlabs.myschooldiary.design.TestoPixelNitido
import it.sparetimedevlabs.myschooldiary.design.UiFontSizes
import it.sparetimedevlabs.myschooldiary.model.Alert
import it.sparetimedevlabs.myschooldiary.model.TipoAlert
import it.sparetimedevlabs.myschooldiary.model.oggi
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

@Composable
fun AlertScreen(
    viewModel: AlertViewModel,
    modifier: Modifier = Modifier,
    onApriMenu: () -> Unit = {},
    menuAttivo: Boolean = false,
    dataOggi: LocalDate = oggi()
) {
    val attivi by viewModel.attivi.collectAsState()
    val risolti by viewModel.risolti.collectAsState()

    AlertScreen(
        attivi = attivi,
        risolti = risolti,
        onSegnaLetto = { viewModel.segnaLetto(it) },
        modifier = modifier,
        onApriMenu = onApriMenu,
        menuAttivo = menuAttivo,
        dataOggi = dataOggi
    )
}

@Composable
fun AlertScreen(
    attivi: List<Alert>,
    risolti: List<Alert>,
    onSegnaLetto: (String) -> Unit,
    modifier: Modifier = Modifier,
    onApriMenu: () -> Unit = {},
    menuAttivo: Boolean = false,
    dataOggi: LocalDate = oggi()
) {
    val usaStileShiba = StileDiarioCorrente.stile.mostraScrollbarFolder

    RetroGameScaffold(
        titolo = "ALERT",
        dataTesto = DataHeaderFormatter.formatta(dataOggi),
        usaFramePredefinito = false,
        modifier = modifier,
        onApriMenu = onApriMenu,
        menuAttivo = menuAttivo
    ) {
        RetroBoxConScroll(
            mostraPozzoScuro = false,
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    if (usaStileShiba) {
                        TestoPixelNitido(
                            text = "Attivi",
                            color = Color(PixelPalette.TESTO),
                            targetFontSizeSp = UiFontSizes.materiaRiga,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    } else {
                        Text(
                            text = "Attivi",
                            color = Color(PixelPalette.ACCENTO),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                }

                if (attivi.isEmpty()) {
                    item {
                        Text(
                            text = "Nessun alert attivo",
                            color = Color(PixelPalette.TESTO_ATTENUATO),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                } else {
                    items(attivi, key = { it.chiave }) { alert ->
                        ElementoAlert(
                            alert = alert,
                            risolto = false,
                            usaStileShiba = usaStileShiba,
                            onClick = { onSegnaLetto(alert.chiave) }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    if (usaStileShiba) {
                        TestoPixelNitido(
                            text = "Risolti",
                            color = Color(PixelPalette.TESTO_ATTENUATO),
                            targetFontSizeSp = UiFontSizes.materiaRiga,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    } else {
                        Text(
                            text = "Risolti",
                            color = Color(PixelPalette.TESTO_ATTENUATO),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                }

                if (risolti.isEmpty()) {
                    item {
                        Text(
                            text = "Nessun alert risolto",
                            color = Color(PixelPalette.TESTO_ATTENUATO),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                } else {
                    items(risolti, key = { it.chiave }) { alert ->
                        ElementoAlert(
                            alert = alert,
                            risolto = true,
                            usaStileShiba = usaStileShiba,
                            onClick = {}
                        )
                    }
                }
            }
        }
    }
}


@Composable
private fun ElementoAlert(
    alert: Alert,
    risolto: Boolean,
    usaStileShiba: Boolean,
    onClick: () -> Unit
) {
    val titoloTipo = when (alert.tipo) {
        TipoAlert.COMPITO_SENZA_SCADENZA -> "Compito senza scadenza"
        TipoAlert.SESSIONE_SCADUTA -> "Sessione scaduta"
        TipoAlert.ERRORE_SINCRO -> "Errore sincronizzazione"
    }

    RetroCard(
        premuto = false,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (usaStileShiba) {
                    TestoPixelNitido(
                        text = titoloTipo,
                        color = if (risolto) Color(PixelPalette.TESTO_ATTENUATO) else Color(PixelPalette.TESTO),
                        targetFontSizeSp = UiFontSizes.materiaRiga,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Text(
                        text = titoloTipo,
                        color = if (risolto) Color(PixelPalette.TESTO_ATTENUATO) else Color(PixelPalette.ACCENTO),
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                if (!risolto && !alert.letto) {
                    Text(
                        text = "NON LETTO",
                        color = Color(PixelPalette.SUCCESSO),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            if (alert.materia.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                if (usaStileShiba) {
                    TestoPixelNitido(
                        text = alert.materia,
                        color = Color(PixelPalette.TESTO),
                        targetFontSizeSp = UiFontSizes.materiaRiga,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Text(
                        text = alert.materia,
                        color = Color(PixelPalette.TESTO),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            if (alert.docente.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = alert.docente,
                    color = Color(PixelPalette.TESTO_ATTENUATO),
                    style = MaterialTheme.typography.bodySmall
                )
            }

            if (alert.dataLezione.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Lezione del ${alert.dataLezione}",
                    color = Color(PixelPalette.TESTO_ATTENUATO),
                    style = MaterialTheme.typography.bodySmall
                )
            }

            if (alert.testo.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = alert.testo,
                    color = if (usaStileShiba) Color(PixelPalette.TESTO) else Color(PixelPalette.TESTO_DIMOSTRATIVO),
                    style = MaterialTheme.typography.bodySmall
                )
            }

            if (risolto && alert.risoltoIl != null) {
                Spacer(modifier = Modifier.height(6.dp))
                val dt = Instant.fromEpochMilliseconds(alert.risoltoIl)
                    .toLocalDateTime(TimeZone.currentSystemDefault())
                val dataRisoluzione = "${dt.dayOfMonth}/${dt.monthNumber}/${dt.year} ${dt.hour.toString().padStart(2, '0')}:${dt.minute.toString().padStart(2, '0')}"
                Text(
                    text = "Risolto il $dataRisoluzione",
                    color = Color(PixelPalette.SUCCESSO),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}
