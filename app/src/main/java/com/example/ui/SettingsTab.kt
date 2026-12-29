package com.example.ui

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.MusicTab
import com.example.MusicViewModel
import com.example.rememberLiquidFlingBehavior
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
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsTab(
    viewModel: MusicViewModel,
    onScanClick: () -> Unit = { viewModel.scanFiles() },
    modifier: Modifier = Modifier
) {
    val themePreset by viewModel.themePreset.collectAsStateWithLifecycle()
    val customPrimary by viewModel.customPrimary.collectAsStateWithLifecycle()
    val customSecondary by viewModel.customSecondary.collectAsStateWithLifecycle()
    val customBackground by viewModel.customBackground.collectAsStateWithLifecycle()
    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val followSystemTheme by viewModel.followSystemTheme.collectAsStateWithLifecycle()

    val eqEnabled by viewModel.equalizerEnabled.collectAsStateWithLifecycle()
    val eqPreset by viewModel.equalizerPreset.collectAsStateWithLifecycle()
    val eqBands by viewModel.equalizerBands.collectAsStateWithLifecycle()
    val eqAvailable by viewModel.equalizerAvailable.collectAsStateWithLifecycle()
    val eqMinLevel by viewModel.equalizerMinLevel.collectAsStateWithLifecycle()
    val eqMaxLevel by viewModel.equalizerMaxLevel.collectAsStateWithLifecycle()
    val isFade by viewModel.isFadeEnabled.collectAsStateWithLifecycle()
    val crossfadeDuration by viewModel.crossfadeDuration.collectAsStateWithLifecycle()
    val isSmartShuffleEnabled by viewModel.isSmartShuffleEnabled.collectAsStateWithLifecycle()
    val isNormalizationEnabled by viewModel.volumeNormalizationEnabled.collectAsStateWithLifecycle()
    val isDynamicThemeEnabled by viewModel.dynamicThemeEnabled.collectAsStateWithLifecycle()
    val sleepTimerRemaining by viewModel.sleepTimerRemaining.collectAsStateWithLifecycle()

    val songs by viewModel.songs.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val hasUnreadNotifications by viewModel.hasUnreadNotifications.collectAsStateWithLifecycle()

    val customPresets by viewModel.customPresets.collectAsStateWithLifecycle()
    val bassLevel by viewModel.bassLevel.collectAsStateWithLifecycle()
    val midLevel by viewModel.midLevel.collectAsStateWithLifecycle()
    val trebleLevel by viewModel.trebleLevel.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()
    val primaryColor = MaterialTheme.colorScheme.primary
    val isMaterialYouSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val materialYouPreviewColor = if (isMaterialYouSupported) {
        if (isDark) dynamicDarkColorScheme(context).primary else dynamicLightColorScheme(context).primary
    } else {
        primaryColor
    }

    val localTrackCount = remember(songs) { songs.count { !it.isDemo } }

    var showSavePresetDialog by remember { mutableStateOf(false) }
    var savePresetName by remember { mutableStateOf("") }
    var showSleepTimerSheet by remember { mutableStateOf(false) }
    var showClearStorageDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showToneControls by remember { mutableStateOf(false) }

    var inputPrimary by remember(customPrimary) {
        mutableStateOf(String.format("#%06X", (0xFFFFFF and customPrimary)))
    }
    var inputSecondary by remember(customSecondary) {
        mutableStateOf(String.format("#%06X", (0xFFFFFF and customSecondary)))
    }
    var inputBackground by remember(customBackground) {
        mutableStateOf(String.format("#%06X", (0xFFFFFF and customBackground)))
    }

    var showCustomCreator by remember { mutableStateOf(themePreset == "Custom Design") }
    LaunchedEffect(themePreset) {
        if (themePreset == "Custom Design") {
            showCustomCreator = true
        }
    }

    // Dialog: Save Custom Equalizer Preset
    if (showSavePresetDialog) {
        AlertDialog(
            onDismissRequest = {
                showSavePresetDialog = false
                savePresetName = ""
            },
            title = {
                Text(
                    text = "Save EQ Preset",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                OutlinedTextField(
                    value = savePresetName,
                    onValueChange = { savePresetName = it },
                    label = { Text("Preset Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(FluidicaRadius.Base),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (savePresetName.isNotBlank()) {
                            viewModel.saveCustomPreset(savePresetName.trim())
                        }
                        showSavePresetDialog = false
                        savePresetName = ""
                    },
                    shape = FluidicaFullShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showSavePresetDialog = false
                        savePresetName = ""
                    }
                ) {
                    Text("Cancel")
                }
            },
            shape = RoundedCornerShape(FluidicaRadius.Base)
        )
    }

    // Dialog: Clear Imported Tracks Cache
    if (showClearStorageDialog) {
        AlertDialog(
            onDismissRequest = { showClearStorageDialog = false },
            title = {
                Text(
                    text = "Clear cached library?",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    text = "Removes scanned local and imported entries from Fluidica's database. Built-in demo tracks remain available and audio files on your phone are untouched.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearScannedSongs()
                        showClearStorageDialog = false
                    },
                    shape = FluidicaFullShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text("Clear", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearStorageDialog = false }) {
                    Text("Cancel")
                }
            },
            shape = RoundedCornerShape(FluidicaRadius.Base)
        )
    }

    // Dialog: About Fluidica
    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = {
                Text(
                    text = "About Fluidica",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Fluidica · Version ${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Text(
                        text = "Lightweight offline and direct-link music player featuring 5-band hardware EQ, volume normalization, crossfade transitions, synced lyrics, and Material You theming.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("Close", fontWeight = FontWeight.Bold)
                }
            },
            shape = RoundedCornerShape(FluidicaRadius.Base)
        )
    }

    // Bottom Sheet: Sleep Timer
    if (showSleepTimerSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSleepTimerSheet = false },
            containerColor = FluidicaTheme.colors.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Sleep timer",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                val timerOptions = listOf(
                    0 to "Off",
                    15 to "15 minutes",
                    30 to "30 minutes",
                    45 to "45 minutes",
                    60 to "1 hour",
                    90 to "90 minutes"
                )
                timerOptions.forEach { (mins, label) ->
                    val isCurrentlyOff = mins == 0 && sleepTimerRemaining == null
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isCurrentlyOff) MaterialTheme.colorScheme.primaryContainer
                                else Color.Transparent
                            )
                            .clickable {
                                viewModel.setSleepTimer(mins)
                                showSleepTimerSheet = false
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (isCurrentlyOff) FontWeight.Bold else FontWeight.Medium,
                                color = if (isCurrentlyOff) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        )
                        if (isCurrentlyOff) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        // Subtle radial ambient matching the rest of Fluidica
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = if (isDark) 0.11f else 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.06f),
                    radius = size.width * 0.68f
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Minimal Left-Aligned Header matching mockup (< Settings)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .padding(top = 8.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.goBackFromSettings() },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Go Back",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                flingBehavior = rememberLiquidFlingBehavior()
            ) {
                // SECTION 1: PLAYBACK
                item(key = "settings_section_playback") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SettingsGroupLabel("PLAYBACK")

                        SettingsGroupCard {
                            // Crossfade with inline slider matching mockup
                            val sliderVal = if (isFade) crossfadeDuration.toFloat() else 0f
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .clickable { viewModel.toggleFadeEnabled() }
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                                    .testTag("settings_fade_switch"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MusicNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Crossfade",
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    )
                                    Text(
                                        text = if (isFade) "Blend songs · ${crossfadeDuration}s" else "Blend songs together",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Slider(
                                    value = sliderVal,
                                    onValueChange = { raw ->
                                        val rounded = raw.roundToInt()
                                        if (rounded == 0) {
                                            if (isFade) viewModel.toggleFadeEnabled()
                                        } else {
                                            if (!isFade) viewModel.toggleFadeEnabled()
                                            viewModel.setCrossfadeDuration(rounded.coerceIn(2, 10))
                                        }
                                    },
                                    valueRange = 0f..10f,
                                    colors = SliderDefaults.colors(
                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                        inactiveTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                        thumbColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier.width(116.dp)
                                )
                            }

                            GroupRowDivider()

                            // Volume normalization
                            SettingsGroupSwitchRow(
                                icon = Icons.AutoMirrored.Outlined.VolumeUp,
                                title = "Volume normalization",
                                subtitle = "Keep perceived loudness balanced",
                                checked = isNormalizationEnabled,
                                onCheckedChange = { viewModel.toggleVolumeNormalization() },
                                switchTestTag = "settings_normalization_switch"
                            )

                            GroupRowDivider()

                            // Weighted shuffle
                            SettingsGroupSwitchRow(
                                icon = Icons.Default.Shuffle,
                                title = "Weighted shuffle",
                                subtitle = "Favor frequently played & genre matches",
                                checked = isSmartShuffleEnabled,
                                onCheckedChange = { viewModel.setSmartShuffleEnabled(it) },
                                switchTestTag = "settings_weighted_shuffle_switch"
                            )

                            GroupRowDivider()

                            // Sleep timer
                            val timerSubtitle = sleepTimerRemaining?.let { secs ->
                                val mins = secs / 60
                                val rem = secs % 60
                                if (mins > 0) "${mins}m ${rem}s remaining" else "${rem}s remaining"
                            } ?: "Off"

                            SettingsGroupNavRow(
                                icon = Icons.Outlined.Timer,
                                title = "Sleep timer",
                                subtitle = timerSubtitle,
                                onClick = { showSleepTimerSheet = true },
                                modifier = Modifier.testTag("settings_sleep_timer_row")
                            )
                        }
                    }
                }

                // SECTION 2: EQUALIZER
                item(key = "settings_section_equalizer") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SettingsGroupLabel("EQUALIZER")

                            if (eqAvailable) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Reset",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        ),
                                        modifier = Modifier
                                            .clip(FluidicaFullShape)
                                            .clickable { viewModel.setEqualizerPreset("Flat") }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                    FluidicaSwitch(
                                        checked = eqEnabled,
                                        onCheckedChange = { viewModel.setEqualizerEnabled(it) },
                                        modifier = Modifier.testTag("settings_eq_switch")
                                    )
                                }
                            }
                        }

                        SettingsGroupCard {
                            if (!eqAvailable) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Equalizer unavailable",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        )
                                        Text(
                                            text = "Hardware audio effects are not supported on this device.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 18.dp, bottom = 14.dp)
                                ) {
                                    // 5 Interactive Vertical Bar Columns matching mockup (60, 230, 910, 3.6k, 14k)
                                    val freqLabels = listOf("60", "230", "910", "3.6k", "14k")
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp)
                                            .alpha(if (eqEnabled) 1f else 0.45f),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Bottom
                                    ) {
                                        eqBands.take(5).forEachIndexed { idx, levelDb ->
                                            EqualizerBarColumn(
                                                freqLabel = freqLabels.getOrElse(idx) { "" },
                                                levelDb = levelDb,
                                                minDb = eqMinLevel,
                                                maxDb = eqMaxLevel,
                                                enabled = eqEnabled,
                                                onLevelChange = { newDb ->
                                                    if (!eqEnabled) viewModel.setEqualizerEnabled(true)
                                                    viewModel.setEqualizerBand(idx, newDb)
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))

                                    // Scrollable Preset Pill Row + "+ Save preset" matching mockup
                                    val presets = listOf(
                                        "Flat",
                                        "Classical",
                                        "Dance",
                                        "Heavy Metal",
                                        "Hip Hop",
                                        "Jazz",
                                        "Pop",
                                        "Rock"
                                    ) + customPresets.keys.toList()

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .padding(horizontal = 14.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        presets.forEach { name ->
                                            val isSelected = eqPreset == name
                                            val chipBg = if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.secondary
                                            }
                                            val chipText = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }

                                            Row(
                                                modifier = Modifier
                                                    .heightIn(min = 36.dp)
                                                    .clip(FluidicaFullShape)
                                                    .background(chipBg)
                                                    .clickable {
                                                        if (!eqEnabled) viewModel.setEqualizerEnabled(true)
                                                        viewModel.setEqualizerPreset(name)
                                                    }
                                                    .padding(horizontal = 14.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = name,
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        color = chipText
                                                    ),
                                                    maxLines = 1
                                                )
                                                if (name in customPresets.keys) {
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Icon(
                                                        imageVector = Icons.Default.Close,
                                                        contentDescription = "Delete Custom Preset",
                                                        tint = chipText.copy(alpha = 0.8f),
                                                        modifier = Modifier
                                                            .size(14.dp)
                                                            .clickable { viewModel.deleteCustomPreset(name) }
                                                    )
                                                }
                                            }
                                        }

                                        // + Save preset pill
                                        Row(
                                            modifier = Modifier
                                                .heightIn(min = 36.dp)
                                                .clip(FluidicaFullShape)
                                                .background(MaterialTheme.colorScheme.secondary)
                                                .clickable { showSavePresetDialog = true }
                                                .padding(horizontal = 14.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Save preset",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                ),
                                                maxLines = 1
                                            )
                                        }
                                    }

                                    // Expandable Bass / Mid / Treble quick tone control (keeps existing feature)
                                    GroupRowDivider(modifier = Modifier.padding(top = 14.dp))

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { showToneControls = !showToneControls }
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Tone control (Bass · Mid · Treble)",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        )
                                        Icon(
                                            imageVector = if (showToneControls) {
                                                Icons.Default.KeyboardArrowUp
                                            } else {
                                                Icons.Default.KeyboardArrowDown
                                            },
                                            contentDescription = if (showToneControls) "Hide Tone Control" else "Show Tone Control",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    AnimatedVisibility(
                                        visible = showToneControls,
                                        enter = expandVertically() + fadeIn(),
                                        exit = shrinkVertically() + fadeOut()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp)
                                                .padding(top = 4.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            ToneControlSliderRow(
                                                label = "Bass",
                                                levelDb = bassLevel,
                                                minDb = eqMinLevel,
                                                maxDb = eqMaxLevel,
                                                onLevelChange = { viewModel.setBassLevel(it) }
                                            )
                                            ToneControlSliderRow(
                                                label = "Mid",
                                                levelDb = midLevel,
                                                minDb = eqMinLevel,
                                                maxDb = eqMaxLevel,
                                                onLevelChange = { viewModel.setMidLevel(it) }
                                            )
                                            ToneControlSliderRow(
                                                label = "Treble",
                                                levelDb = trebleLevel,
                                                minDb = eqMinLevel,
                                                maxDb = eqMaxLevel,
                                                onLevelChange = { viewModel.setTrebleLevel(it) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // SECTION 3: DOWNLOADS & STORAGE
                item(key = "settings_section_storage") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SettingsGroupLabel("DOWNLOADS & STORAGE")

                        SettingsGroupCard {
                            // Local Library Scan Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 58.dp)
                                    .clickable(enabled = !isScanning) { onScanClick() }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LibraryMusic,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Local library",
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    )
                                    Text(
                                        text = "$localTrackCount local · ${songs.size} total tracks",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isScanning) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    Text(
                                        text = "Scan library",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    )
                                }
                            }

                            GroupRowDivider()

                            // Storage / Clear cache row matching mockup
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 58.dp)
                                    .clickable(enabled = localTrackCount > 0) { showClearStorageDialog = true }
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                                    .alpha(if (localTrackCount > 0) 1f else 0.55f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Storage,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Storage",
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    )
                                    Text(
                                        text = if (localTrackCount > 0) {
                                            "$localTrackCount scanned & imported tracks"
                                        } else {
                                            "No scanned tracks cached"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "Clear cache",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (localTrackCount > 0) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                )
                            }
                        }
                    }
                }

                // SECTION 4: APPEARANCE (3-card Auto / Light / Dark selector matching mockup)
                item(key = "settings_section_appearance") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SettingsGroupLabel("APPEARANCE")

                        SettingsGroupCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ThemeModeTile(
                                        label = "Auto",
                                        icon = Icons.Outlined.Smartphone,
                                        isSelected = followSystemTheme,
                                        onClick = { viewModel.setFollowSystemTheme(true) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_theme_auto")
                                    )
                                    ThemeModeTile(
                                        label = "Light",
                                        icon = Icons.Outlined.WbSunny,
                                        isSelected = !followSystemTheme && !isDarkMode,
                                        onClick = { viewModel.setIsDarkMode(false) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_theme_light")
                                    )
                                    ThemeModeTile(
                                        label = "Dark",
                                        icon = Icons.Outlined.DarkMode,
                                        isSelected = !followSystemTheme && isDarkMode,
                                        onClick = { viewModel.setIsDarkMode(true) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_theme_dark")
                                    )
                                }

                                val appearanceStatus = when {
                                    followSystemTheme -> "Following your phone's setting · currently ${if (isDark) "dark" else "light"}"
                                    isDarkMode -> "Always using dark appearance"
                                    else -> "Always using light appearance"
                                }

                                Text(
                                    text = appearanceStatus,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // SECTION 5: APP
                item(key = "settings_section_app") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SettingsGroupLabel("APP")

                        SettingsGroupCard {
                            // Notifications
                            SettingsGroupNavRow(
                                icon = Icons.Outlined.NotificationsNone,
                                title = "Notifications",
                                subtitle = if (hasUnreadNotifications) "Unread updates available" else null,
                                showBadgeDot = hasUnreadNotifications,
                                onClick = { viewModel.selectTab(MusicTab.NOTIFICATIONS) },
                                modifier = Modifier.testTag("settings_notifications_row")
                            )

                            GroupRowDivider()

                            // Dynamic colours
                            SettingsGroupSwitchRow(
                                icon = Icons.Outlined.Palette,
                                title = "Dynamic colours",
                                subtitle = "Match player to album art",
                                checked = isDynamicThemeEnabled,
                                onCheckedChange = { viewModel.setDynamicThemeEnabled(it) },
                                switchTestTag = "settings_dynamic_color_switch"
                            )

                            GroupRowDivider()

                            // Accent Theme & Material You Wallpaper Theme
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Wallpaper,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Accent theme",
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        )
                                        Text(
                                            text = if (themePreset == "Material You") {
                                                if (isMaterialYouSupported) {
                                                    "Material You · Matches phone wallpaper"
                                                } else {
                                                    "Requires Android 12+"
                                                }
                                            } else {
                                                themePreset
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                val builtInThemes = remember(isDark) {
                                    listOf(
                                        "Emerald Aurora" to EmeraldAccent,
                                        "Crimson Rose" to RoseAccent,
                                        "Sunset Amber" to AmberAccent,
                                        "Ocean Cyan" to CyanAccent,
                                        "Midnight Neon" to DarkPrimary,
                                        "Nordic Mint" to MintAccent,
                                        "Retro Gold" to GoldAccent
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FluidicaThemeChip(
                                        label = "Fluidica Teal",
                                        swatchColor = if (isDark) DarkPrimary else LightPrimary,
                                        isSelected = themePreset == "Fluidica Teal" && !showCustomCreator,
                                        onClick = {
                                            viewModel.setThemePreset("Fluidica Teal")
                                            showCustomCreator = false
                                        }
                                    )

                                    FluidicaThemeChip(
                                        label = "Material You",
                                        swatchColor = materialYouPreviewColor,
                                        leadingIcon = Icons.Default.Wallpaper,
                                        showSwatch = true,
                                        isSelected = themePreset == "Material You" && !showCustomCreator,
                                        modifier = Modifier.testTag("theme_preset_material_you"),
                                        onClick = {
                                            viewModel.setThemePreset("Material You")
                                            showCustomCreator = false
                                        }
                                    )

                                    builtInThemes.forEach { (preset, swatchColor) ->
                                        FluidicaThemeChip(
                                            label = preset,
                                            swatchColor = swatchColor,
                                            isSelected = themePreset == preset && !showCustomCreator,
                                            onClick = {
                                                viewModel.setThemePreset(preset)
                                                showCustomCreator = false
                                            }
                                        )
                                    }

                                    FluidicaThemeChip(
                                        label = "Custom",
                                        swatchColor = Color(customPrimary),
                                        leadingIcon = Icons.Default.Palette,
                                        isSelected = showCustomCreator,
                                        onClick = {
                                            viewModel.setThemePreset("Custom Design")
                                            showCustomCreator = !showCustomCreator || themePreset != "Custom Design"
                                        }
                                    )
                                }

                                AnimatedVisibility(
                                    visible = showCustomCreator,
                                    enter = expandVertically() + fadeIn(),
                                    exit = shrinkVertically() + fadeOut()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp)
                                            .padding(top = 12.dp)
                                            .clip(RoundedCornerShape(FluidicaRadius.Base))
                                            .background(MaterialTheme.colorScheme.secondary.copy(alpha = if (isDark) 0.65f else 0.55f))
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "Custom Color Builder",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        )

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

                            GroupRowDivider()

                            // About Fluidica
                            SettingsGroupNavRow(
                                icon = Icons.Outlined.Info,
                                title = "About Fluidica",
                                subtitle = "Version ${BuildConfig.VERSION_NAME}",
                                onClick = { showAboutDialog = true },
                                modifier = Modifier.testTag("settings_about_row")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsGroupLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 11.sp,
            letterSpacing = 1.2.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun SettingsGroupCard(
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(FluidicaTheme.colors.card)
            .border(
                width = if (isDark) 0.75.dp else 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.45f else 0.75f),
                shape = shape
            ),
        content = content
    )
}

@Composable
private fun GroupRowDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.padding(horizontal = 16.dp),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    )
}

@Composable
private fun SettingsGroupSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    switchTestTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .alpha(if (enabled) 1f else 0.55f),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        FluidicaSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = if (switchTestTag != null) Modifier.testTag(switchTestTag) else Modifier
        )
    }
}

@Composable
private fun SettingsGroupNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    showBadgeDot: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (showBadgeDot) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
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
private fun EqualizerBarColumn(
    freqLabel: String,
    levelDb: Int,
    minDb: Int,
    maxDb: Int,
    enabled: Boolean,
    onLevelChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val span = (maxDb - minDb).coerceAtLeast(1)
    val targetFraction = ((levelDb - minDb).toFloat() / span.toFloat()).coerceIn(0.12f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 400f),
        label = "eqBarFraction"
    )
    var barHeightPx by remember { mutableStateOf(1f) }

    fun updateFromOffsetY(offsetY: Float) {
        if (barHeightPx <= 1f) return
        val normalized = (1f - (offsetY / barHeightPx)).coerceIn(0f, 1f)
        val rawDb = minDb + normalized * span
        onLevelChange(rawDb.roundToInt().coerceIn(minDb, maxDb))
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f))
                .onSizeChanged { barHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                .pointerInput(minDb, maxDb, enabled) {
                    detectTapGestures { offset ->
                        updateFromOffsetY(offset.y)
                    }
                }
                .pointerInput(minDb, maxDb, enabled) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        updateFromOffsetY(change.position.y)
                    }
                },
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(animatedFraction)
                    .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                    .background(
                        if (enabled) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                    )
            )
            Text(
                text = if (levelDb > 0) "+$levelDb" else "$levelDb",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (animatedFraction > 0.28f && enabled) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                ),
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = freqLabel,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            maxLines = 1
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
private fun ToneControlSliderRow(
    label: String,
    levelDb: Int,
    minDb: Int,
    maxDb: Int,
    onLevelChange: (Int) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier.width(50.dp)
        )
        Slider(
            value = levelDb.toFloat().coerceIn(minDb.toFloat(), maxDb.toFloat()),
            onValueChange = { onLevelChange(it.toInt()) },
            valueRange = minDb.toFloat()..maxDb.toFloat(),
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.outline,
                thumbColor = MaterialTheme.colorScheme.primary
            )
        )
        Spacer(modifier = Modifier.width(6.dp))
        Box(
            modifier = Modifier.width(54.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            ValuePill(
                text = "${if (levelDb > 0) "+" else ""}${levelDb}dB",
                isHighlighted = levelDb != 0
            )
        }
    }
}

@Composable
private fun ValuePill(
    text: String,
    isHighlighted: Boolean
) {
    Box(
        modifier = Modifier
            .clip(FluidicaFullShape)
            .background(
                if (isHighlighted) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.secondary
                }
            )
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                color = if (isHighlighted) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            ),
            maxLines = 1
        )
    }
}

@Composable
fun ColorInputRow(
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
fun FluidicaSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 3.dp,
        animationSpec = spring(dampingRatio = 0.78f),
        label = "fluidicaSwitchOffset"
    )

    val trackColor = if (checked) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.secondary
    }
    val thumbColor = if (checked) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(FluidicaFullShape)
            .clickable(enabled = enabled) { onCheckedChange(!checked) },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(46.dp)
                .height(26.dp)
                .clip(FluidicaFullShape)
                .background(trackColor)
                .border(
                    width = 1.dp,
                    color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    shape = FluidicaFullShape
                ),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(20.dp)
                    .shadow(elevation = if (checked) 2.dp else 1.dp, shape = CircleShape)
                    .clip(CircleShape)
                    .background(thumbColor)
            )
        }
    }
}
