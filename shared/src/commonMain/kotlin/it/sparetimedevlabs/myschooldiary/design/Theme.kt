package it.sparetimedevlabs.myschooldiary.design

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val LocalTemaGrafico = compositionLocalOf<TemaGrafico> { CatalogoTemi.DEFAULT }

object StileDiarioCorrente {
    val tema: TemaGrafico
        @Composable
        @ReadOnlyComposable
        get() = LocalTemaGrafico.current

    val palette: PaletteTema
        @Composable
        @ReadOnlyComposable
        get() = LocalTemaGrafico.current.palette

    val dimensioniTesto: DimensioniTestoTema
        @Composable
        @ReadOnlyComposable
        get() = LocalTemaGrafico.current.dimensioniTesto

    val stile: StileTema
        @Composable
        @ReadOnlyComposable
        get() = LocalTemaGrafico.current.stile
}

@Composable
fun DiarioTheme(
    tema: TemaGrafico,
    content: @Composable () -> Unit
) {
    val retro = PixelFont.rememberFamigliaRetro()
    val shiba = PixelFont.rememberFamigliaShiba()
    PixelFont.famigliaRetro = retro
    PixelFont.famigliaShiba = shiba

    GestoreTema.applica(tema)

    val palette = tema.palette
    val dimensioni = tema.dimensioniTesto
    val famigliaFont = tema.fontFamily

    val tipografia = Typography(
        bodySmall = TextStyle(
            fontFamily = famigliaFont,
            fontWeight = FontWeight.Normal,
            fontSize = dimensioni.bodySmall.sp,
            color = Color(palette.testo)
        ),
        bodyMedium = TextStyle(
            fontFamily = famigliaFont,
            fontWeight = FontWeight.Normal,
            fontSize = dimensioni.bodyMedium.sp,
            color = Color(palette.testo)
        ),
        bodyLarge = TextStyle(
            fontFamily = famigliaFont,
            fontWeight = FontWeight.Normal,
            fontSize = dimensioni.bodyLarge.sp,
            color = Color(palette.testo)
        ),
        labelSmall = TextStyle(
            fontFamily = famigliaFont,
            fontWeight = FontWeight.Bold,
            fontSize = dimensioni.labelSmall.sp,
            color = Color(palette.inchiostro)
        ),
        labelMedium = TextStyle(
            fontFamily = famigliaFont,
            fontWeight = FontWeight.Bold,
            fontSize = dimensioni.labelMedium.sp,
            color = Color(palette.inchiostro)
        ),
        labelLarge = TextStyle(
            fontFamily = famigliaFont,
            fontWeight = FontWeight.Bold,
            fontSize = dimensioni.labelLarge.sp,
            color = Color(palette.inchiostro)
        )
    )

    CompositionLocalProvider(LocalTemaGrafico provides tema) {
        MaterialTheme(
            colorScheme = androidx.compose.material3.darkColorScheme(
                background = Color(palette.fondo),
                surface = Color(palette.pannello),
                primary = Color(palette.accento),
                onPrimary = Color(palette.inchiostro),
                secondary = Color(palette.successo),
                outline = Color(palette.contorno)
            ),
            typography = tipografia,
            content = content
        )
    }
}

@Composable
fun DiarioTheme(content: @Composable () -> Unit) {
    val temaAttivo by GestoreTema.temaCorrente.collectAsState()
    DiarioTheme(tema = temaAttivo, content = content)
}
