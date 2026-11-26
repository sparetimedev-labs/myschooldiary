package it.sparetimedevlabs.myschooldiary.ui.login

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.sparetimedevlabs.myschooldiary.design.CatalogoSprite
import it.sparetimedevlabs.myschooldiary.design.PixelFont
import it.sparetimedevlabs.myschooldiary.design.PixelPalette
import it.sparetimedevlabs.myschooldiary.design.PixelPanel
import it.sparetimedevlabs.myschooldiary.design.PixelRetroButton
import it.sparetimedevlabs.myschooldiary.design.RetroTextField
import it.sparetimedevlabs.myschooldiary.design.SecureScreenEffect
import it.sparetimedevlabs.myschooldiary.design.StileDiarioCorrente
import it.sparetimedevlabs.myschooldiary.design.TemaShibaInu
import it.sparetimedevlabs.myschooldiary.design.TestoPixelNitido
import it.sparetimedevlabs.myschooldiary.design.UiFontSizes
import it.sparetimedevlabs.myschooldiary.ui.alunno.ConSelezioneAlunno

/**
 * Configurazione dello sfondo della schermata di login.
 * Supporta colore solido oppure gradiente verticale a due colori.
 */
sealed interface LoginBackground {
    data class Solido(val colore: Color) : LoginBackground
    data class Gradiente(val inizio: Color, val fine: Color) : LoginBackground

    companion object {
        val Predefinito = Gradiente(
            inizio = Color(0xFF26334D),
            fine = Color(0xFF5A6E8C)
        )
    }
}

fun Modifier.applicaLoginBackground(background: LoginBackground): Modifier = when (background) {
    is LoginBackground.Solido -> this.background(background.colore)
    is LoginBackground.Gradiente -> this.background(
        Brush.verticalGradient(listOf(background.inizio, background.fine))
    )
}

/**
 * Titolo retrò pixel art per la pagina di login con contorno nero e ombra solida.
 */
@Composable
fun RetroLoginTitle(
    modifier: Modifier = Modifier,
    testo: String = "ACCEDI"
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        // Ombra netta posteriore (decorativa)
        Text(
            text = testo,
            fontFamily = PixelFont.famiglia,
            fontWeight = FontWeight.Bold,
            fontSize = UiFontSizes.titoloLogin.sp,
            color = Color(PixelPalette.CONTORNO),
            modifier = Modifier
                .offset(x = 3.dp, y = 3.dp)
                .clearAndSetSemantics {}
        )

        // Contorno spesso nero disegnato come Stroke
        Text(
            text = testo,
            fontFamily = PixelFont.famiglia,
            fontWeight = FontWeight.Bold,
            fontSize = UiFontSizes.titoloLogin.sp,
            style = TextStyle(
                drawStyle = Stroke(
                    width = 4.dp.value * 2f,
                    join = StrokeJoin.Round
                ),
                color = Color(PixelPalette.CONTORNO)
            ),
            modifier = Modifier.clearAndSetSemantics {}
        )

        // Testo in primo piano giallo brillante
        Text(
            text = testo,
            fontFamily = PixelFont.famiglia,
            fontWeight = FontWeight.Bold,
            fontSize = UiFontSizes.titoloLogin.sp,
            color = Color(PixelPalette.TAB_ATTIVO_GIALLO)
        )
    }
}

@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    onLoginSuccess: (primoAccesso: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    sfondo: LoginBackground = LoginBackground.Predefinito,
    colorePannello: Int = PixelPalette.PANNELLO,
    richiediSbloccoAutomatico: Boolean = false
) {
    SecureScreenEffect()

    val stato by viewModel.stato.collectAsState()
    val codiceScuola by viewModel.codiceScuola.collectAsState()
    val username by viewModel.username.collectAsState()
    val password by viewModel.password.collectAsState()
    val haCredenzialiSalvate by viewModel.haCredenzialiSalvate.collectAsState()

    val eseguiSbloccoBiometrico = remember(viewModel) {
        {
            viewModel.accediConCredenzialiSalvate()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.verificaCredenzialiSalvate()
    }

    LaunchedEffect(haCredenzialiSalvate, richiediSbloccoAutomatico) {
        if (richiediSbloccoAutomatico && haCredenzialiSalvate && stato !is LoginUiState.InCorso) {
            eseguiSbloccoBiometrico()
        }
    }

    LaunchedEffect(stato) {
        val s = stato
        if (s is LoginUiState.Riuscito) {
            viewModel.consumaStatoRiuscito()
            onLoginSuccess(s.primoAccesso)
        }
    }

    val entraAbilitato = codiceScuola.isNotBlank() &&
            username.isNotBlank() &&
            password.isNotBlank() &&
            stato !is LoginUiState.InCorso

    val scrollState = rememberScrollState()
    val selezione = stato as? LoginUiState.SelezioneAlunno

    ConSelezioneAlunno(
        mostra = selezione != null,
        profili = selezione?.profili.orEmpty(),
        alunnoAttivoId = null,
        onSeleziona = viewModel::selezionaAlunno,
        onAnnulla = viewModel::annullaSelezioneAlunno
    ) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .applicaLoginBackground(sfondo)
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(scrollState)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Titolo retrò "ACCEDI"
            RetroLoginTitle(
                modifier = Modifier.padding(bottom = 24.dp)
            )

            // Pannello centrale unico che racchiude i 3 campi e il pulsante conferma
            val formaPannello = RoundedCornerShape(12.dp)
            PixelPanel(
                colore = colorePannello,
                ombra = 4f,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(formaPannello)
                    .border(width = 2.dp, color = Color(PixelPalette.CONTORNO), shape = formaPannello)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Campo 1: CODICE SCUOLA
                    RetroTextField(
                        value = codiceScuola,
                        onValueChange = viewModel::aggiornaCodiceScuola,
                        placeholder = "CODICE SCUOLA",
                        sprite = CatalogoSprite.IconaScuola,
                        testTag = "campo_codice_scuola",
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Campo 2: NOME UTENTE
                    RetroTextField(
                        value = username,
                        onValueChange = viewModel::aggiornaUsername,
                        placeholder = "NOME UTENTE",
                        sprite = CatalogoSprite.IconaUtente,
                        testTag = "campo_username",
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Campo 3: PASSWORD
                    RetroTextField(
                        value = password,
                        onValueChange = viewModel::aggiornaPassword,
                        placeholder = "PASSWORD",
                        sprite = CatalogoSprite.IconaChiave,
                        visualTransformation = PasswordVisualTransformation(),
                        testTag = "campo_password",
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (stato is LoginUiState.Errore) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = (stato as LoginUiState.Errore).messaggio,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(PixelPalette.ERRORE),
                            fontFamily = PixelFont.famiglia,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Bottone di conferma
                    val usaShiba = StileDiarioCorrente.stile.usaFooterIncorniciato
                    val coloreBottone = when {
                        usaShiba -> TemaShibaInu.COLORE_PULSANTE_NEUTRO
                        entraAbilitato -> PixelPalette.TAB_ATTIVO_GIALLO
                        else -> PixelPalette.GRIGIO_FATTO
                    }
                    val coloreBevelBottone = if (usaShiba) TemaShibaInu.COLORE_PULSANTE_NEUTRO_BEVEL else null
                    val coloreChiaroBottone = if (usaShiba) TemaShibaInu.COLORE_PULSANTE_NEUTRO_LUCE else null
                    val coloreContornoBottone = if (usaShiba) TemaShibaInu.COLORE_PULSANTE_NEUTRO_BORDO else PixelPalette.CONTORNO
                    val coloreTestoBottone = when {
                        usaShiba -> Color(PixelPalette.TESTO)
                        entraAbilitato -> Color(PixelPalette.CONTORNO)
                        else -> Color(PixelPalette.TESTO_ATTENUATO)
                    }

                    PixelRetroButton(
                        onClick = viewModel::accedi,
                        enabled = entraAbilitato,
                        colore = coloreBottone,
                        coloreBevel = coloreBevelBottone,
                        coloreChiaro = coloreChiaroBottone,
                        coloreContorno = coloreContornoBottone,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        if (usaShiba) {
                            TestoPixelNitido(
                                text = "CONFERMA",
                                color = coloreTestoBottone,
                                targetFontSizeSp = UiFontSizes.testoPulsante,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Text(
                                text = "CONFERMA",
                                fontFamily = PixelFont.famiglia,
                                fontWeight = FontWeight.Bold,
                                fontSize = UiFontSizes.testoPulsante.sp,
                                color = coloreTestoBottone
                            )
                        }
                    }

                    if (haCredenzialiSalvate) {
                        Spacer(modifier = Modifier.height(12.dp))
                        val disabilitatoSblocco = stato is LoginUiState.InCorso
                        val coloreSblocco = when {
                            usaShiba -> TemaShibaInu.COLORE_PULSANTE_NEUTRO
                            !disabilitatoSblocco -> PixelPalette.TAB_ATTIVO_GIALLO
                            else -> PixelPalette.GRIGIO_FATTO
                        }
                        val coloreTestoSblocco = when {
                            usaShiba -> Color(PixelPalette.TESTO)
                            !disabilitatoSblocco -> Color(PixelPalette.CONTORNO)
                            else -> Color(PixelPalette.TESTO_ATTENUATO)
                        }

                        PixelRetroButton(
                            onClick = { eseguiSbloccoBiometrico() },
                            enabled = !disabilitatoSblocco,
                            colore = coloreSblocco,
                            coloreBevel = coloreBevelBottone,
                            coloreChiaro = coloreChiaroBottone,
                            coloreContorno = coloreContornoBottone,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            if (usaShiba) {
                                TestoPixelNitido(
                                    text = "IMPRONTA / PIN",
                                    color = coloreTestoSblocco,
                                    targetFontSizeSp = UiFontSizes.testoPulsante,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Text(
                                    text = "IMPRONTA / PIN",
                                    fontFamily = PixelFont.famiglia,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = UiFontSizes.testoPulsante.sp,
                                    color = coloreTestoSblocco
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
