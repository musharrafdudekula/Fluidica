package com.example.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MusicViewModel
import com.example.ui.theme.FluidicaFullShape
import com.example.ui.theme.FluidicaRadius
import kotlin.math.roundToInt

/** A page inside Settings. */
@Composable
internal fun SettingsSubPage(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 4.dp, bottom = 20.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        content = content
    )
}

/** Settings > Crossfade */
@Composable
internal fun CrossfadeSettings(viewModel: MusicViewModel) {
    val isOn by viewModel.isFadeEnabled.collectAsStateWithLifecycle()
    val seconds by viewModel.crossfadeDuration.collectAsStateWithLifecycle()

    SettingsSubPage {
        SettingsGroupCard {
            SettingsGroupSwitchRow(
                icon = Icons.Outlined.MusicNote,
                title = "Crossfade",
                subtitle = "Blend the end of each song into the next",
                checked = isOn,
                onCheckedChange = { viewModel.toggleFadeEnabled() },
                switchTestTag = "settings_fade_switch"
            )
            GroupRowDivider()
            Column(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .alpha(if (isOn) 1f else 0.45f)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = "Length",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$seconds seconds",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = seconds.toFloat(),
                    onValueChange = { viewModel.setCrossfadeDuration(it.roundToInt()) },
                    enabled = isOn,
                    valueRange = 2f..10f,
                    steps = 7,
                    colors = SliderDefaults.colors(
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                        thumbColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("crossfade_length_slider")
                )
            }
        }
    }
}

/** Settings > Equalizer */
@Composable
internal fun EqualizerSettings(viewModel: MusicViewModel) {
    val eqEnabled by viewModel.equalizerEnabled.collectAsStateWithLifecycle()
    val eqPreset by viewModel.equalizerPreset.collectAsStateWithLifecycle()
    val eqBands by viewModel.equalizerBands.collectAsStateWithLifecycle()
    val eqAvailable by viewModel.equalizerAvailable.collectAsStateWithLifecycle()
    val eqMinLevel by viewModel.equalizerMinLevel.collectAsStateWithLifecycle()
    val eqMaxLevel by viewModel.equalizerMaxLevel.collectAsStateWithLifecycle()
    val customPresets by viewModel.customPresets.collectAsStateWithLifecycle()
    val bassLevel by viewModel.bassLevel.collectAsStateWithLifecycle()
    val midLevel by viewModel.midLevel.collectAsStateWithLifecycle()
    val trebleLevel by viewModel.trebleLevel.collectAsStateWithLifecycle()

    var showSavePresetDialog by remember { mutableStateOf(false) }
    var savePresetName by remember { mutableStateOf("") }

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

    if (!eqAvailable) {
        SettingsSubPage {
            SettingsGroupCard {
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
            }
        }
        return
    }

    SettingsSubPage {
        SettingsGroupCard {
            SettingsGroupSwitchRow(
                icon = Icons.Outlined.GraphicEq,
                title = "Equalizer",
                subtitle = "Pick a preset or move the bars yourself",
                checked = eqEnabled,
                onCheckedChange = { viewModel.setEqualizerEnabled(it) },
                switchTestTag = "settings_eq_switch"
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SettingsGroupLabel("BANDS")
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
            }
            SettingsGroupCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 18.dp, bottom = 14.dp)
                ) {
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

                    // Scrollable presets, with "Save preset" at the end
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
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingsGroupLabel("TONE CONTROL")
            SettingsGroupCard {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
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
