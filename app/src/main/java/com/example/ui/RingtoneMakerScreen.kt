package com.example.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.GlassmorphicAlbumArt
import com.example.RingtoneRange
import com.example.RingtoneViewModel
import com.example.SongEntity
import com.example.ui.theme.FluidicaFullShape
import com.example.ui.theme.FluidicaRadius
import com.example.ui.theme.FluidicaTheme
import java.util.Locale
import kotlin.math.abs

private const val NUDGE_MS = 500L

/** Picks a part of a song, plays it, and sets it as the phone's ringtone. */
@Composable
fun RingtoneMakerScreen(song: SongEntity, startAtMs: Long, onClose: () -> Unit) {
    val viewModel: RingtoneViewModel = viewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val range = state.range

    LaunchedEffect(song.id) { viewModel.open(song, startAtMs) }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { viewModel.stopPreview() }

    fun close() {
        viewModel.close()
        onClose()
    }

    // Android shows a settings page for this instead of a pop-up
    val settingsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        viewModel.setSavedRingtone()
        close()
    }

    fun save() {
        viewModel.save {
            if (viewModel.canSetRingtone) {
                viewModel.setSavedRingtone()
                close()
            } else {
                settingsLauncher.launch(
                    Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}"))
                )
            }
        }
    }

    // Only Android 9 and older ask before saving into the Ringtones folder
    val storageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { save() }

    BackHandler { close() }

    ImmersiveGlassScreen(
        title = "Make Ringtone",
        onDismiss = { close() },
        // Keeps taps from reaching the page underneath
        modifier = Modifier
            .pointerInput(Unit) { detectTapGestures { } }
            .testTag("ringtone_maker_screen")
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassmorphicAlbumArt(
                    albumId = song.albumId,
                    isDemo = song.isDemo,
                    isPlaying = false,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = song.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (range == null) {
                Box(modifier = Modifier.fillMaxWidth().height(140.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RingtoneWaveform(
                        range = range,
                        waveform = state.waveform,
                        playheadMs = if (state.isPreviewing) state.previewMs else null,
                        onChange = viewModel::changeRange
                    )
                    Text(
                        text = "${formatTenths(range.lengthMs)} selected. Drag the ends or the middle.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TimeControl(
                        label = "Start",
                        timeMs = range.startMs,
                        onNudge = { by -> viewModel.changeRange { it.withStart(it.startMs + by) } },
                        modifier = Modifier.weight(1f)
                    )
                    TimeControl(
                        label = "End",
                        timeMs = range.endMs,
                        onNudge = { by -> viewModel.changeRange { it.withEnd(it.endMs + by) } },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Fade in and out",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Switch(
                        checked = state.hasFade,
                        onCheckedChange = viewModel::setFade,
                        modifier = Modifier.testTag("ringtone_fade_switch")
                    )
                }

                OutlinedButton(
                    onClick = viewModel::togglePreview,
                    enabled = !state.isSaving,
                    shape = FluidicaFullShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("ringtone_preview_button")
                ) {
                    Icon(
                        imageVector = if (state.isPreviewing) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (state.isPreviewing) "Stop" else "Play this part", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (!viewModel.canSetRingtone) {
            Text(
                text = "The first time, Android opens a page where you let Fluidica change your ringtone.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
            )
        }
        Button(
            onClick = {
                val needsStorage = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && ContextCompat.checkSelfPermission(
                    context, Manifest.permission.WRITE_EXTERNAL_STORAGE
                ) != PackageManager.PERMISSION_GRANTED
                if (needsStorage) storageLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE) else save()
            },
            enabled = range != null && !state.isSaving,
            shape = FluidicaFullShape,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(vertical = 12.dp)
                .height(52.dp)
                .testTag("ringtone_set_button")
        ) {
            if (state.isSaving) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Text("Making your ringtone...", fontWeight = FontWeight.Bold)
            } else {
                Text("Set as ringtone", fontWeight = FontWeight.Bold)
            }
        }
    }
}

private enum class DragTarget { START, END, MIDDLE }

@Composable
private fun RingtoneWaveform(
    range: RingtoneRange,
    waveform: List<Float>,
    playheadMs: Long?,
    onChange: ((RingtoneRange) -> RingtoneRange) -> Unit
) {
    val currentRange by rememberUpdatedState(range)
    val currentOnChange by rememberUpdatedState(onChange)
    val selectedColor = MaterialTheme.colorScheme.primary
    val otherColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
    val playheadColor = MaterialTheme.colorScheme.onSurface
    val touchX = remember { FloatArray(1) }
    val loudest = remember(waveform) { (waveform.maxOrNull() ?: 0f).coerceAtLeast(0.05f) }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .clip(RoundedCornerShape(FluidicaRadius.Base))
            .background(FluidicaTheme.colors.card)
            .pointerInput(Unit) {
                // A drag is only noticed after the finger has moved, which can be past a narrow part
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.changedToDown() }
                            ?.let { touchX[0] = it.position.x }
                    }
                }
            }
            .pointerInput(range.durationMs) {
                val msPerPx = range.durationMs.toFloat() / size.width
                var target = DragTarget.MIDDLE
                var grabbedAtMs = 0L // Distance from the start of the part to the finger
                detectHorizontalDragGestures(
                    onDragStart = {
                        val x = touchX[0]
                        val now = currentRange
                        val startPx = now.startMs / msPerPx
                        val endPx = now.endMs / msPerPx
                        val reach = 24.dp.toPx()
                        val toStart = abs(x - startPx)
                        val toEnd = abs(x - endPx)
                        // Short parts are narrow, so the outer side of an end always grabs that end
                        target = when {
                            x <= startPx && toStart < reach -> DragTarget.START
                            x >= endPx && toEnd < reach -> DragTarget.END
                            endPx - startPx > reach * 2 && toStart < reach -> DragTarget.START
                            endPx - startPx > reach * 2 && toEnd < reach -> DragTarget.END
                            else -> DragTarget.MIDDLE
                        }
                        val touchedMs = (x * msPerPx).toLong()
                        grabbedAtMs = if (touchedMs in now.startMs..now.endMs) touchedMs - now.startMs else now.lengthMs / 2
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val ms = (change.position.x * msPerPx).toLong()
                        currentOnChange {
                            when (target) {
                                DragTarget.START -> it.withStart(ms)
                                DragTarget.END -> it.withEnd(ms)
                                DragTarget.MIDDLE -> it.movedTo(ms - grabbedAtMs)
                            }
                        }
                    }
                )
            }
            .pointerInput(range.durationMs) {
                detectTapGestures { offset ->
                    val ms = (offset.x * range.durationMs / size.width).toLong()
                    currentOnChange { it.movedTo(ms - it.lengthMs / 2) }
                }
            }
            .testTag("ringtone_waveform")
    ) {
        val startX = size.width * range.startMs / range.durationMs
        val endX = size.width * range.endMs / range.durationMs
        drawRect(selectedColor.copy(alpha = 0.14f), Offset(startX, 0f), Size(endX - startX, size.height))

        val count = RingtoneViewModel.WAVEFORM_BARS
        val slot = size.width / count
        for (i in 0 until count) {
            val level = (waveform.getOrNull(i) ?: 0f) / loudest
            val height = (level * size.height * 0.72f).coerceAtLeast(3.dp.toPx())
            val center = slot * (i + 0.5f)
            drawRoundRect(
                color = if (center in startX..endX) selectedColor else otherColor,
                topLeft = Offset(center - slot * 0.3f, (size.height - height) / 2),
                size = Size(slot * 0.6f, height),
                cornerRadius = CornerRadius(slot * 0.3f)
            )
        }

        for (x in listOf(startX, endX)) {
            val lineX = x.coerceIn(1.5.dp.toPx(), size.width - 1.5.dp.toPx())
            drawLine(selectedColor, Offset(lineX, 0f), Offset(lineX, size.height), 3.dp.toPx())
            val knob = 7.dp.toPx()
            drawCircle(selectedColor, knob, Offset(lineX.coerceIn(knob, size.width - knob), size.height / 2))
        }
        playheadMs?.let {
            val x = size.width * it / range.durationMs
            drawLine(playheadColor, Offset(x, 0f), Offset(x, size.height), 2.dp.toPx())
        }
    }
}

@Composable
private fun TimeControl(label: String, timeMs: Long, onNudge: (Long) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(FluidicaRadius.Base))
            .background(FluidicaTheme.colors.card)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            FilledTonalIconButton(onClick = { onNudge(-NUDGE_MS) }, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Default.Remove, contentDescription = "$label half a second earlier")
            }
            Text(
                text = formatTenths(timeMs),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            FilledTonalIconButton(onClick = { onNudge(NUDGE_MS) }, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Default.Add, contentDescription = "$label half a second later")
            }
        }
    }
}

private fun formatTenths(ms: Long): String =
    String.format(Locale.US, "%d:%02d.%d", ms / 60_000, ms / 1000 % 60, ms / 100 % 10)
