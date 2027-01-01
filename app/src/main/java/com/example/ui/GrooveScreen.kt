package com.example.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.GlassmorphicAlbumArt
import com.example.GrooveGame
import com.example.GrooveItem
import com.example.SongEntity
import com.example.ui.theme.FluidicaFullShape
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private const val BEST_SCORE = "groove_best_score"
private const val OUTER_GROOVE = 0.84f
private const val INNER_GROOVE = 0.58f
private const val LABEL = 0.34f
private val Vinyl = Color(0xFF14171A)
private val ScratchColor = Color(0xFFFF5A5F)

private enum class GroovePhase { READY, PLAYING, PAUSED, OVER }

/** The hidden game. The record's label shows [song], the one playing now. */
@Composable
fun GrooveScreen(song: SongEntity?, onNote: () -> Unit, onScratch: () -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("music_settings", Context.MODE_PRIVATE) }
    var game by remember { mutableStateOf(GrooveGame()) }
    var phase by remember { mutableStateOf(GroovePhase.READY) }
    var best by remember { mutableIntStateOf(prefs.getInt(BEST_SCORE, 0)) }
    var isNewBest by remember { mutableStateOf(false) }

    BackHandler(onBack = onClose)
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        if (phase == GroovePhase.PLAYING) phase = GroovePhase.PAUSED
    }

    LaunchedEffect(phase) {
        if (phase != GroovePhase.PLAYING) return@LaunchedEffect
        var last = withFrameMillis { it }
        while (phase == GroovePhase.PLAYING) {
            val now = withFrameMillis { it }
            val before = game.score
            game = game.step(now - last, Random.Default)
            last = now
            if (game.score > before) onNote()
            if (game.isOver) {
                isNewBest = game.score > best
                if (isNewBest) {
                    best = game.score
                    prefs.edit().putInt(BEST_SCORE, best).apply()
                }
                onScratch()
                phase = GroovePhase.OVER
            }
        }
    }

    ImmersiveGlassScreen(
        title = "Groove",
        onDismiss = onClose,
        // Also keeps taps from reaching the page underneath
        modifier = Modifier
            .pointerInput(Unit) {
                awaitEachGesture {
                    // Reacts when the finger lands, not when it lifts
                    val down = awaitFirstDown()
                    down.consume()
                    when (phase) {
                        GroovePhase.PLAYING -> game = game.switchLane()
                        GroovePhase.READY, GroovePhase.PAUSED -> phase = GroovePhase.PLAYING
                        GroovePhase.OVER -> Unit // Only the button starts again, so a late tap can't
                    }
                }
            }
            .testTag("groove_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                ScoreText(label = "Notes", value = game.score)
                ScoreText(label = "Best", value = best)
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val recordSize = minOf(maxWidth, maxHeight, 440.dp)
                Box(modifier = Modifier.size(recordSize), contentAlignment = Alignment.Center) {
                    Record(game = game, droplet = MaterialTheme.colorScheme.primary)
                    Box(
                        modifier = Modifier
                            .size(recordSize * LABEL)
                            .graphicsLayer { rotationZ = game.turned % 360f }
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    ) {
                        if (song != null) {
                            GlassmorphicAlbumArt(
                                albumId = song.albumId,
                                isDemo = song.isDemo,
                                isPlaying = false,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(Vinyl)
                    )
                }
            }

            Column(
                // The same height in every phase, so the record never moves
                modifier = Modifier.heightIn(min = 128.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = when (phase) {
                        GroovePhase.READY -> "You found the hidden groove"
                        GroovePhase.PLAYING -> "Tap to switch grooves"
                        GroovePhase.PAUSED -> "Paused"
                        GroovePhase.OVER -> if (isNewBest) "New best!" else "Scratched!"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                when (phase) {
                    GroovePhase.READY -> Hint("Collect the notes and dodge the red scratches.\nTap anywhere to start.")
                    GroovePhase.PAUSED -> Hint("Tap anywhere to carry on.")
                    GroovePhase.OVER -> Button(
                        onClick = {
                            game = GrooveGame()
                            phase = GroovePhase.PLAYING
                        },
                        shape = FluidicaFullShape,
                        modifier = Modifier.testTag("groove_play_again")
                    ) {
                        Text("Play again")
                    }
                    GroovePhase.PLAYING -> Unit
                }
            }
        }
    }
}

@Composable
private fun ScoreText(label: String, value: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "$value",
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun Hint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun Record(game: GrooveGame, droplet: Color) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val radius = min(size.width, size.height) / 2f
        fun grooveRadius(position: Float) = radius * (OUTER_GROOVE + (INNER_GROOVE - OUTER_GROOVE) * position)

        drawCircle(color = Vinyl, radius = radius)
        for (ring in 0..11) {
            drawCircle(
                color = Color.White.copy(alpha = 0.05f),
                radius = radius * (0.40f + ring * 0.05f),
                style = Stroke(width = 1.dp.toPx())
            )
        }
        // The two grooves the droplet can ride in
        for (lane in 0..1) {
            drawCircle(
                color = Color.White.copy(alpha = 0.09f),
                radius = grooveRadius(lane.toFloat()),
                style = Stroke(width = radius * 0.13f)
            )
        }

        game.marks.forEach { mark ->
            val ahead = mark.at - game.turned
            // Marks fade in on the far side and fade out after the droplet
            val alpha = when {
                ahead < 0f -> 1f + ahead / GrooveGame.VISIBLE_BEHIND
                else -> (GrooveGame.VISIBLE_AHEAD - ahead) / 40f
            }.coerceIn(0f, 1f)
            val markRadius = grooveRadius(mark.lane.toFloat())
            // The record turns clockwise, so what comes next is to the left of the top
            val angle = -90f - ahead
            when (mark.item) {
                GrooveItem.SCRATCH -> drawArc(
                    color = ScratchColor.copy(alpha = alpha),
                    startAngle = angle - GrooveGame.SCRATCH_REACH,
                    sweepAngle = GrooveGame.SCRATCH_REACH * 2f,
                    useCenter = false,
                    topLeft = Offset(center.x - markRadius, center.y - markRadius),
                    size = Size(markRadius * 2f, markRadius * 2f),
                    style = Stroke(width = radius * 0.11f)
                )
                GrooveItem.NOTE -> drawNote(pointAt(angle, markRadius), radius * 0.042f, Color.White.copy(alpha = alpha))
            }
        }

        val dropletRadius = grooveRadius(game.position)
        // A short trail shows which way the record turns
        for (step in 6 downTo 1) {
            drawCircle(
                color = droplet.copy(alpha = 0.32f - step * 0.045f),
                radius = radius * (0.058f - step * 0.006f),
                center = pointAt(-90f + step * 4f, dropletRadius)
            )
        }
        drawCircle(color = droplet.copy(alpha = 0.3f), radius = radius * 0.088f, center = pointAt(-90f, dropletRadius))
        drawCircle(color = droplet, radius = radius * 0.06f, center = pointAt(-90f, dropletRadius))
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = radius * 0.017f,
            center = pointAt(-90f, dropletRadius) + Offset(-radius * 0.02f, -radius * 0.02f)
        )
    }
}

private fun DrawScope.pointAt(angle: Float, distance: Float): Offset {
    val radians = Math.toRadians(angle.toDouble())
    return Offset(center.x + distance * cos(radians).toFloat(), center.y + distance * sin(radians).toFloat())
}

private fun DrawScope.drawNote(at: Offset, unit: Float, color: Color) {
    val head = at + Offset(-unit * 0.35f, unit * 0.8f)
    val stemBottom = head + Offset(unit * 0.8f, 0f)
    val stemTop = stemBottom + Offset(0f, -unit * 2.3f)
    drawCircle(color = color, radius = unit, center = head)
    drawLine(color, stemBottom, stemTop, strokeWidth = unit * 0.45f, cap = StrokeCap.Round)
    drawLine(color, stemTop, stemTop + Offset(unit * 1.1f, unit * 0.9f), strokeWidth = unit * 0.45f, cap = StrokeCap.Round)
}
