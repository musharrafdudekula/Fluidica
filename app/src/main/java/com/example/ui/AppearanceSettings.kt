package com.example.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MusicViewModel
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DarkPrimary
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.FluidicaFullShape
import com.example.ui.theme.FluidicaRadius
import com.example.ui.theme.FluidicaTheme
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LightPrimary
import com.example.ui.theme.MintAccent
import com.example.ui.theme.RoseAccent
import com.example.ui.theme.isSystemInDarkTheme

/** Settings > Appearance */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AppearanceSettings(viewModel: MusicViewModel) {
    val followsPhone by viewModel.followSystemTheme.collectAsStateWithLifecycle()
    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val isDynamic by viewModel.dynamicThemeEnabled.collectAsStateWithLifecycle()
    val themePreset by viewModel.themePreset.collectAsStateWithLifecycle()
    val customPrimary by viewModel.customPrimary.collectAsStateWithLifecycle()
    val isDark = isSystemInDarkTheme()

    SettingsSubPage {
        SettingsGroupCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ThemeModeTile(
                        label = "Auto",
                        icon = Icons.Outlined.Smartphone,
                        isSelected = followsPhone,
                        onClick = { viewModel.setFollowSystemTheme(true) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_theme_auto")
                    )
                    ThemeModeTile(
                        label = "Light",
                        icon = Icons.Outlined.WbSunny,
                        isSelected = !followsPhone && !isDarkMode,
                        onClick = { viewModel.setIsDarkMode(false) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_theme_light")
                    )
                    ThemeModeTile(
                        label = "Dark",
                        icon = Icons.Outlined.DarkMode,
                        isSelected = !followsPhone && isDarkMode,
                        onClick = { viewModel.setIsDarkMode(true) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_theme_dark")
                    )
                }
                Text(
                    text = when {
                        followsPhone -> "Following your phone's setting · currently ${if (isDark) "dark" else "light"}"
                        isDarkMode -> "Always using dark appearance"
                        else -> "Always using light appearance"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        SettingsGroupCard {
            SettingsGroupSwitchRow(
                icon = Icons.Outlined.Palette,
                title = "Dynamic colours",
                subtitle = "Match player to album art",
                checked = isDynamic,
                onCheckedChange = { viewModel.setDynamicThemeEnabled(it) },
                switchTestTag = "settings_dynamic_color_switch"
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingsGroupLabel("ACCENT THEME")
            SettingsGroupCard {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FluidicaThemeChip(
                        label = "Fluidica Teal",
                        swatchColor = if (isDark) DarkPrimary else LightPrimary,
                        isSelected = themePreset == "Fluidica Teal",
                        onClick = { viewModel.setThemePreset("Fluidica Teal") }
                    )
                    FluidicaThemeChip(
                        label = MATERIAL_YOU,
                        swatchColor = materialYouColor(isDark),
                        leadingIcon = Icons.Default.Wallpaper,
                        showSwatch = true,
                        isSelected = themePreset == MATERIAL_YOU,
                        onClick = { viewModel.setThemePreset(MATERIAL_YOU) },
                        modifier = Modifier.testTag("theme_preset_material_you")
                    )
                    builtInThemes.forEach { (preset, swatchColor) ->
                        FluidicaThemeChip(
                            label = preset,
                            swatchColor = swatchColor,
                            isSelected = themePreset == preset,
                            onClick = { viewModel.setThemePreset(preset) }
                        )
                    }
                    FluidicaThemeChip(
                        label = "Custom",
                        swatchColor = Color(customPrimary),
                        leadingIcon = Icons.Default.Palette,
                        isSelected = themePreset == CUSTOM_THEME,
                        onClick = { viewModel.setThemePreset(CUSTOM_THEME) }
                    )
                }
                if (themePreset == MATERIAL_YOU) {
                    Text(
                        text = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            "Matches your phone's wallpaper"
                        } else {
                            "Needs Android 12 or newer"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 16.dp)
                    )
                }
            }
        }

        if (themePreset == CUSTOM_THEME) CustomColours(viewModel)
    }
}

/** What the Appearance row in Settings says about the current choice. */
internal fun appearanceSummary(followsPhone: Boolean, isDarkMode: Boolean, themePreset: String): String {
    val mode = when {
        followsPhone -> "Auto"
        isDarkMode -> "Dark"
        else -> "Light"
    }
    return "$mode · ${if (themePreset == CUSTOM_THEME) "Custom" else themePreset}"
}

private const val MATERIAL_YOU = "Material You"
private const val CUSTOM_THEME = "Custom Design"

private val builtInThemes = listOf(
    "Emerald Aurora" to EmeraldAccent,
    "Crimson Rose" to RoseAccent,
    "Sunset Amber" to AmberAccent,
    "Ocean Cyan" to CyanAccent,
    "Midnight Neon" to DarkPrimary,
    "Nordic Mint" to MintAccent,
    "Retro Gold" to GoldAccent
)

@Composable
private fun materialYouColor(isDark: Boolean): Color {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return MaterialTheme.colorScheme.primary
    val context = LocalContext.current
    return if (isDark) dynamicDarkColorScheme(context).primary else dynamicLightColorScheme(context).primary
}

@Composable
private fun CustomColours(viewModel: MusicViewModel) {
    val customPrimary by viewModel.customPrimary.collectAsStateWithLifecycle()
    val customSecondary by viewModel.customSecondary.collectAsStateWithLifecycle()
    val customBackground by viewModel.customBackground.collectAsStateWithLifecycle()
    var inputPrimary by remember(customPrimary) { mutableStateOf(hexOf(customPrimary)) }
    var inputSecondary by remember(customSecondary) { mutableStateOf(hexOf(customSecondary)) }
    var inputBackground by remember(customBackground) { mutableStateOf(hexOf(customBackground)) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SettingsGroupLabel("CUSTOM COLOURS")
        SettingsGroupCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ColorInputRow(
                    label = "Primary Accent",
                    value = inputPrimary,
                    currentColor = Color(customPrimary),
                    onValueChange = { hex ->
                        inputPrimary = hex
                        parseHexColor(hex)?.let { viewModel.setCustomPrimary(it.toArgb()) }
                    }
                )

                ColorInputRow(
                    label = "Secondary Accent",
                    value = inputSecondary,
                    currentColor = Color(customSecondary),
                    onValueChange = { hex ->
                        inputSecondary = hex
                        parseHexColor(hex)?.let { viewModel.setCustomSecondary(it.toArgb()) }
                    }
                )

                ColorInputRow(
                    label = "Background Tint",
                    value = inputBackground,
                    currentColor = Color(customBackground),
                    onValueChange = { hex ->
                        inputBackground = hex
                        parseHexColor(hex)?.let { viewModel.setCustomBackground(it.toArgb()) }
                    }
                )

                val swatches = listOf(
                    Triple(0xFF009891, 0xFF00E3D1, 0xFF060A0D),
                    Triple(0xFFF43F5E, 0xFFFDA4AF, 0xFF0F0C0E),
                    Triple(0xFF10B981, 0xFF6EE7B7, 0xFF060D0B),
                    Triple(0xFFF59E0B, 0xFFFCD34D, 0xFF0F0E0A),
                    Triple(0xFF06B6D4, 0xFF67E8F9, 0xFF080C0E)
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    swatches.forEach { (p, s, b) ->
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(b))
                                .border(2.dp, Color(p), CircleShape)
                                .clickable {
                                    viewModel.setCustomPrimary(p.toInt())
                                    viewModel.setCustomSecondary(s.toInt())
                                    viewModel.setCustomBackground(b.toInt())
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(Color(s))
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun hexOf(color: Int): String = String.format("#%06X", 0xFFFFFF and color)

private fun parseHexColor(hex: String): Color? {
    val cleanHex = hex.trim().replace("#", "")
    if (cleanHex.length != 6) return null
    return try {
        Color(android.graphics.Color.parseColor("#$cleanHex"))
    } catch (_: Exception) {
        null
    }
}

@Composable
private fun ThemeModeTile(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val tileShape = RoundedCornerShape(14.dp)
    val bgColor = if (isSelected) {
        MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.12f else 0.10f)
    } else {
        MaterialTheme.colorScheme.secondary.copy(alpha = if (isDark) 0.72f else 0.85f)
    }
    val borderColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        Color.Transparent
    }
    val contentTint = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = modifier
            .heightIn(min = 84.dp)
            .clip(tileShape)
            .background(bgColor, tileShape)
            .border(
                width = if (isSelected) 1.5.dp else 0.dp,
                color = borderColor,
                shape = tileShape
            )
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentTint,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        )
    }
}

@Composable
private fun FluidicaThemeChip(
    label: String,
    swatchColor: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    showSwatch: Boolean = leadingIcon == null
) {
    val bgColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.secondary
    }
    val contentColor = if (isSelected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = modifier
            .heightIn(min = 36.dp)
            .clip(FluidicaFullShape)
            .background(bgColor, shape = FluidicaFullShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp)
            )
        }
        if (showSwatch) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(swatchColor)
                    .border(
                        width = 1.dp,
                        color = contentColor.copy(alpha = if (isSelected) 0.7f else 0.25f),
                        shape = CircleShape
                    )
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = contentColor
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun ColorInputRow(
    label: String,
    value: String,
    currentColor: Color,
    onValueChange: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
                value = value,
                onValueChange = { input ->
                    if (input.length <= 7 && (input.isEmpty() || input.startsWith("#"))) {
                        onValueChange(input)
                    }
                },
                placeholder = { Text("#009891", style = MaterialTheme.typography.labelSmall) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Done
                ),
                textStyle = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedContainerColor = FluidicaTheme.colors.card,
                    unfocusedContainerColor = FluidicaTheme.colors.card
                ),
                shape = RoundedCornerShape(FluidicaRadius.Base),
                modifier = Modifier.fillMaxWidth(0.88f)
            )
        }

        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(currentColor)
                .border(2.dp, MaterialTheme.colorScheme.outline, CircleShape)
        )
    }
}
