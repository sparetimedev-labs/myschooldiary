package it.sparetimedevlabs.myschooldiary.ui.settimana

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import it.sparetimedevlabs.myschooldiary.design.MateriaChip
import it.sparetimedevlabs.myschooldiary.design.PixelSprite

@Composable
fun IconaMateria(
    icona: IconaUi,
    modifier: Modifier = Modifier,
    sprite: PixelSprite? = null,
    onToggle: (() -> Unit)? = null
) {
    MateriaChip(
        sprite = sprite,
        nome = icona.nome,
        colore = icona.colore,
        premuto = icona.fatto,
        onClick = onToggle,
        mostraTimbro = false,
        dimensione = 16.dp,
        modifier = modifier
            .testTag("icona_materia_${icona.chiave}")
    )
}
