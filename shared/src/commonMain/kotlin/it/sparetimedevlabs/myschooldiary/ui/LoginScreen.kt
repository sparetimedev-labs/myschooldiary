package it.sparetimedevlabs.myschooldiary.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.sparetimedevlabs.myschooldiary.design.PixelPalette
import it.sparetimedevlabs.myschooldiary.ui.login.LoginBackground
import it.sparetimedevlabs.myschooldiary.ui.login.LoginScreen as LoginScreenImpl
import it.sparetimedevlabs.myschooldiary.ui.login.LoginViewModel

typealias LoginBackground = it.sparetimedevlabs.myschooldiary.ui.login.LoginBackground

@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    onLoginSuccess: (primoAccesso: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    sfondo: LoginBackground = LoginBackground.Predefinito,
    colorePannello: Int = PixelPalette.PANNELLO,
    richiediSbloccoAutomatico: Boolean = false
) {
    LoginScreenImpl(
        viewModel = viewModel,
        onLoginSuccess = onLoginSuccess,
        modifier = modifier,
        sfondo = sfondo,
        colorePannello = colorePannello,
        richiediSbloccoAutomatico = richiediSbloccoAutomatico
    )
}
