package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object FluidicaRadius {
    val Base: Dp = 12.dp
    val Full: Dp = 9999.dp
}

val FluidicaFullShape = RoundedCornerShape(FluidicaRadius.Full)

val FluidicaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(FluidicaRadius.Base),
    medium = RoundedCornerShape(FluidicaRadius.Base),
    large = RoundedCornerShape(FluidicaRadius.Base),
    extraLarge = RoundedCornerShape(24.dp)
)

@Immutable
data class FluidicaShadowStyle(
    val elevation: Dp,
    val ambientColor: Color,
    val spotColor: Color
)

@Immutable
data class FluidicaShadows(
    val art: FluidicaShadowStyle,
    val glow: FluidicaShadowStyle
)

fun Modifier.artShadow(
    shape: Shape = RoundedCornerShape(FluidicaRadius.Base),
    elevation: Dp? = null
): Modifier = composed {
    val art = FluidicaTheme.shadows.art
    this.shadow(
        elevation = elevation ?: art.elevation,
        shape = shape,
        clip = false,
        ambientColor = art.ambientColor,
        spotColor = art.spotColor
    )
}

fun Modifier.glowShadow(
    shape: Shape = FluidicaFullShape,
    elevation: Dp? = null,
    tint: Color? = null
): Modifier = composed {
    val glow = FluidicaTheme.shadows.glow
    val resolvedTint = tint ?: MaterialTheme.colorScheme.primary
    this.shadow(
        elevation = elevation ?: glow.elevation,
        shape = shape,
        clip = false,
        ambientColor = if (tint != null) resolvedTint.copy(alpha = 0.32f) else glow.ambientColor,
        spotColor = if (tint != null) resolvedTint.copy(alpha = 0.48f) else glow.spotColor
    )
}
