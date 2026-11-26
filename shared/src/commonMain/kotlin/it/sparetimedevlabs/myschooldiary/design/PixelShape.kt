package it.sparetimedevlabs.myschooldiary.design

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection

class PixelShape(
    private val notch: Dp,
    private val shadowWidth: Dp,
    private val shadowHeight: Dp
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = with(density) {
            creaPercorsoScalettato(
                left = 0f,
                top = 0f,
                right = size.width - shadowWidth.toPx(),
                bottom = size.height - shadowHeight.toPx(),
                notch = notch.toPx()
            )
        }
        return Outline.Generic(path)
    }
}
