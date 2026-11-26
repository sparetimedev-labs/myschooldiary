package it.sparetimedevlabs.myschooldiary.ui.splash

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import it.sparetimedevlabs.myschooldiary.design.PixelPalette
import it.sparetimedevlabs.myschooldiary.design.StileDiarioCorrente
import it.sparetimedevlabs.myschooldiary.design.disegnaSfondoShiba
import myschooldiary.shared.generated.resources.Res
import myschooldiary.shared.generated.resources.shiba_splash
import org.jetbrains.compose.resources.imageResource

@Composable
fun SplashScreen(
    modifier: Modifier = Modifier
) {
    val mostraPattern = StileDiarioCorrente.stile.mostraPatternSfondoShiba
    val sfondoModifier = if (mostraPattern) {
        Modifier.disegnaSfondoShiba(Color(PixelPalette.FONDO))
    } else {
        Modifier.background(Color(PixelPalette.FONDO))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(sfondoModifier)
            .testTag("schermata_splash"),
        contentAlignment = Alignment.Center
    ) {
        Image(
            bitmap = imageResource(Res.drawable.shiba_splash),
            contentDescription = "My School Diary",
            contentScale = ContentScale.FillWidth,
            filterQuality = FilterQuality.None,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .testTag("splash_logo")
        )
    }
}
