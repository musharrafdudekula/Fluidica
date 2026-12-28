package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.Divider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Immutable
data class FluidicaColors(
    val background: Color,
    val surface: Color,
    val card: Color,
    val onBackground: Color,
    val onSurface: Color,
    val primary: Color,
    val onPrimary: Color,
    val secondary: Color,
    val surfaceVariant: Color,
    val accent: Color,
    val onSurfaceVariant: Color
)

private val DefaultLightFluidicaColors = FluidicaColors(
    background = LightBackground,
    surface = LightSurface,
    card = LightSurface,
    onBackground = LightOnBackground,
    onSurface = LightOnSurface,
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    secondary = LightSecondary,
    surfaceVariant = LightSurfaceVariant,
    accent = LightAccent,
    onSurfaceVariant = LightOnSurfaceVariant
)

private val DefaultDarkFluidicaColors = FluidicaColors(
    background = DarkBackground,
    surface = DarkSurface,
    card = DarkSurface,
    onBackground = DarkOnBackground,
    onSurface = DarkOnSurface,
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    secondary = DarkSecondary,
    surfaceVariant = DarkSurfaceVariant,
    accent = DarkAccent,
    onSurfaceVariant = DarkOnSurfaceVariant
)

private fun defaultFluidicaShadows(isDark: Boolean, primary: Color): FluidicaShadows {
    val art = if (isDark) {
        FluidicaShadowStyle(
            elevation = 14.dp,
            ambientColor = Color.Black.copy(alpha = 0.36f),
            spotColor = Color.Black.copy(alpha = 0.50f)
        )
    } else {
        FluidicaShadowStyle(
            elevation = 10.dp,
            ambientColor = LightOnBackground.copy(alpha = 0.08f),
            spotColor = LightOnBackground.copy(alpha = 0.14f)
        )
    }

    val glow = FluidicaShadowStyle(
        elevation = if (isDark) 14.dp else 12.dp,
        ambientColor = primary.copy(alpha = if (isDark) 0.34f else 0.28f),
        spotColor = primary.copy(alpha = if (isDark) 0.52f else 0.42f)
    )

    return FluidicaShadows(art = art, glow = glow)
}

val LocalFluidicaColors = staticCompositionLocalOf { DefaultLightFluidicaColors }
val LocalFluidicaShadows = staticCompositionLocalOf {
    defaultFluidicaShadows(isDark = false, primary = LightPrimary)
}

object FluidicaTheme {
    val colors: FluidicaColors
        @Composable get() = LocalFluidicaColors.current

    val shadows: FluidicaShadows
        @Composable get() = LocalFluidicaShadows.current

    val fullShape: RoundedCornerShape = FluidicaFullShape
}

// Legacy iOS Palette Helper (teal-aligned, zero indigo)
object IosColors {
    val SystemBlue = LightPrimary
    val SystemPink = RoseAccent
    val SystemTeal = DarkPrimary
    val SystemGreen = EmeraldAccent
    val SystemGray = LightOnSurfaceVariant

    @Composable
    fun background(isDark: Boolean = isSystemInDarkTheme()) =
        if (isDark) DarkBackground else LightBackground

    @Composable
    fun groupedBackground(isDark: Boolean = isSystemInDarkTheme()) =
        if (isDark) DarkSurface else LightBackground

    @Composable
    fun secondaryGroupedBackground(isDark: Boolean = isSystemInDarkTheme()) =
        if (isDark) DarkSecondary else LightSurface

    @Composable
    fun label(isDark: Boolean = isSystemInDarkTheme()) =
        if (isDark) DarkOnBackground else LightOnBackground

    @Composable
    fun secondaryLabel(isDark: Boolean = isSystemInDarkTheme()) =
        if (isDark) DarkOnSurfaceVariant else LightOnSurfaceVariant

    @Composable
    fun tertiaryLabel(isDark: Boolean = isSystemInDarkTheme()) =
        if (isDark) DarkOnSurfaceVariant.copy(alpha = 0.5f) else LightOnSurfaceVariant.copy(alpha = 0.5f)

    @Composable
    fun separator(isDark: Boolean = isSystemInDarkTheme()) =
        if (isDark) DarkAccent else LightSecondary

    @Composable
    fun fill(isDark: Boolean = isSystemInDarkTheme()) =
        if (isDark) DarkSurfaceVariant else LightSecondary
}

@Composable
fun MyApplicationTheme(
    themePreset: String = "Fluidica Teal",
    customPrimary: Color = LightPrimary,
    customSecondary: Color = LightSecondary,
    customBackground: Color = DarkBackground,
    isDarkMode: Boolean = androidx.compose.foundation.isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    // Observe configuration so wallpaper-derived dynamic schemes refresh on system updates
    LocalConfiguration.current
    val isLight = !isDarkMode
    val defaultPrimary = if (isLight) LightPrimary else DarkPrimary
    val isMaterialYouSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val useMaterialYou = themePreset == "Material You" && isMaterialYouSupported

    val dynamicScheme = if (useMaterialYou) {
        if (isLight) dynamicLightColorScheme(context) else dynamicDarkColorScheme(context)
    } else {
        null
    }

    val accentColor = when {
        dynamicScheme != null -> dynamicScheme.primary
        themePreset == "Material You" -> defaultPrimary
        themePreset == "Fluidica Teal" -> defaultPrimary
        themePreset == "Emerald Aurora" -> EmeraldAccent
        themePreset == "Crimson Rose" -> RoseAccent
        themePreset == "Sunset Amber" -> AmberAccent
        themePreset == "Ocean Cyan" -> CyanAccent
        themePreset == "Midnight Neon" -> DarkPrimary
        themePreset == "Nordic Mint" -> MintAccent
        themePreset == "Retro Gold" -> GoldAccent
        else -> customPrimary
    }

    val fluidicaColors = when {
        dynamicScheme != null && isLight -> FluidicaColors(
            background = dynamicScheme.background,
            surface = dynamicScheme.surfaceContainerLow,
            card = dynamicScheme.surfaceContainerLowest,
            onBackground = dynamicScheme.onBackground,
            onSurface = dynamicScheme.onSurface,
            primary = dynamicScheme.primary,
            onPrimary = dynamicScheme.onPrimary,
            secondary = dynamicScheme.surfaceContainerHigh,
            surfaceVariant = dynamicScheme.surfaceVariant,
            accent = dynamicScheme.surfaceContainerHighest,
            onSurfaceVariant = dynamicScheme.onSurfaceVariant
        )
        dynamicScheme != null -> FluidicaColors(
            background = dynamicScheme.background,
            surface = dynamicScheme.surfaceContainerLow,
            card = dynamicScheme.surfaceContainer,
            onBackground = dynamicScheme.onBackground,
            onSurface = dynamicScheme.onSurface,
            primary = dynamicScheme.primary,
            onPrimary = dynamicScheme.onPrimary,
            secondary = dynamicScheme.surfaceContainerHigh,
            surfaceVariant = dynamicScheme.surfaceVariant,
            accent = dynamicScheme.surfaceContainerHighest,
            onSurfaceVariant = dynamicScheme.onSurfaceVariant
        )
        isLight -> DefaultLightFluidicaColors.copy(primary = accentColor)
        else -> DefaultDarkFluidicaColors.copy(primary = accentColor)
    }

    val colorScheme = when {
        dynamicScheme != null -> dynamicScheme.copy(
            primaryContainer = dynamicScheme.primary.copy(alpha = if (isLight) 0.14f else 0.18f),
            onPrimaryContainer = dynamicScheme.primary,
            secondary = dynamicScheme.surfaceContainerHigh,
            onSecondary = dynamicScheme.onSurface,
            secondaryContainer = dynamicScheme.surfaceContainerHigh,
            onSecondaryContainer = dynamicScheme.onSurface,
            outline = dynamicScheme.outlineVariant
        )
        isLight -> lightColorScheme(
            primary = accentColor,
            onPrimary = LightOnPrimary,
            primaryContainer = accentColor.copy(alpha = 0.12f),
            onPrimaryContainer = accentColor,
            secondary = LightSecondary,
            onSecondary = LightOnBackground,
            secondaryContainer = LightSecondary,
            onSecondaryContainer = LightOnBackground,
            tertiary = accentColor,
            onTertiary = LightOnPrimary,
            tertiaryContainer = accentColor.copy(alpha = 0.12f),
            onTertiaryContainer = accentColor,
            background = LightBackground,
            onBackground = LightOnBackground,
            surface = LightSurface,
            onSurface = LightOnSurface,
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = LightOnSurfaceVariant,
            outline = LightOnBackground.copy(alpha = 0.12f)
        )
        else -> darkColorScheme(
            primary = accentColor,
            onPrimary = DarkOnPrimary,
            primaryContainer = accentColor.copy(alpha = 0.15f),
            onPrimaryContainer = accentColor,
            secondary = DarkSecondary,
            onSecondary = DarkOnBackground,
            secondaryContainer = DarkSecondary,
            onSecondaryContainer = DarkOnBackground,
            tertiary = accentColor,
            onTertiary = DarkOnPrimary,
            tertiaryContainer = DarkAccent,
            onTertiaryContainer = DarkOnBackground,
            background = DarkBackground,
            onBackground = DarkOnBackground,
            surface = DarkSurface,
            onSurface = DarkOnSurface,
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = DarkOnSurfaceVariant,
            outline = DarkAccent
        )
    }

    val fluidicaShadows = defaultFluidicaShadows(isDark = isDarkMode, primary = accentColor)

    val customTextSelectionColors = TextSelectionColors(
        handleColor = accentColor,
        backgroundColor = accentColor.copy(alpha = 0.3f)
    )

    CompositionLocalProvider(
        LocalTextSelectionColors provides customTextSelectionColors,
        LocalFluidicaColors provides fluidicaColors,
        LocalFluidicaShadows provides fluidicaShadows
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = FluidicaShapes,
            typography = Typography,
            content = content
        )
    }
}

@Composable
fun isSystemInDarkTheme(): Boolean {
    return MaterialTheme.colorScheme.background.luminance() < 0.5f
}

// Opacity-Based Feedback Modifier
fun Modifier.iosClickable(
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier = this.composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed = interactionSource.collectIsPressedAsState()
    val opacity = if (isPressed.value) 0.6f else 1.0f

    this.then(
        Modifier
            .alpha(opacity)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
    )
}

@Composable
fun <T> IosActionSheet(
    visible: Boolean,
    title: String,
    options: List<Pair<T, String>>,
    onDismiss: () -> Unit,
    onSelect: (T) -> Unit,
    isDark: Boolean = isSystemInDarkTheme()
) {
    if (!visible) return

    val containerBg = if (isDark) DarkSurface.copy(alpha = 0.94f) else LightSurface.copy(alpha = 0.96f)
    val cancelBg = if (isDark) DarkSecondary else LightSurface
    val actionColor = MaterialTheme.colorScheme.primary

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.4f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onDismiss() },
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 20.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { /* Stop propagation */ }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = containerBg,
                            shape = FluidicaShapes.medium
                        )
                        .border(
                            width = 0.5.dp,
                            color = IosColors.separator(isDark),
                            shape = FluidicaShapes.medium
                        )
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = IosColors.secondaryLabel(isDark)
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp, horizontal = 16.dp)
                    )

                    options.forEach { (value, label) ->
                        Divider(color = IosColors.separator(isDark))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .iosClickable {
                                    onSelect(value)
                                    onDismiss()
                                }
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = actionColor
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = cancelBg,
                            shape = FluidicaShapes.medium
                        )
                        .border(
                            width = 0.5.dp,
                            color = IosColors.separator(isDark),
                            shape = FluidicaShapes.medium
                        )
                        .iosClickable { onDismiss() }
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = actionColor
                        )
                    )
                }
            }
        }
    }
}
