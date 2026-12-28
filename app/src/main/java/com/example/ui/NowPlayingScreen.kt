package com.example.ui

import android.content.ContentUris
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.example.CircularProgressIndicatorSpinner
import com.example.DevicePickerBottomSheet
import com.example.HapticStrength
import com.example.LiquidGlassProgressBar
import com.example.LyricsState
import com.example.MusicViewModel
import com.example.PlaybackState
import com.example.RepeatMode as PlayerRepeatMode
import com.example.SongEntity
import com.example.fluidicaPlaceholderPalette
import com.example.ui.theme.FluidicaFullShape
import com.example.ui.theme.FluidicaRadius
import com.example.ui.theme.FluidicaTheme
import com.example.ui.theme.artShadow
import com.example.ui.theme.glowShadow
import com.example.ui.theme.isSystemInDarkTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.abs

private enum class NowPlayingPanel(val label: String) {
    LYRICS("Lyrics"),
    UP_NEXT("Up Next")
}

@Composable
fun NowPlayingScreen(
    viewModel: MusicViewModel,
    activeSong: SongEntity?,
    playbackState: PlaybackState,
    onMoreClick: (SongEntity) -> Unit,
    onGoToQueue: () -> Unit
) {
    // Always observe the reactive songs flow so favorite status updates live
    val allSongs by viewModel.songs.collectAsStateWithLifecycle()
    val liveSong = remember(activeSong, allSongs) {
        activeSong?.let { current ->
            allSongs.find { it.id == current.id } ?: current
        }
    }

    if (liveSong == null) {
        NowPlayingEmptyState(onDismiss = { viewModel.dismissNowPlaying() })
        return
    }

    var offsetY by remember(liveSong.id) { mutableStateOf(0f) }
    var isVerticalDrag by remember { mutableStateOf(false) }
    var dragStartTime by remember { mutableStateOf(0L) }
    val portraitScrollState = rememberScrollState()
    var hasFiredMinimizeHaptic by remember { mutableStateOf(false) }

    val animatedOffsetY by animateFloatAsState(
        targetValue = offsetY,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "NowPlayingSwipeOffsetY"
    )

    val customBackgroundInt by viewModel.customBackground.collectAsStateWithLifecycle()
    val customPrimaryInt by viewModel.customPrimary.collectAsStateWithLifecycle()
    val dynamicThemeEnabled by viewModel.dynamicThemeEnabled.collectAsStateWithLifecycle()
    val isDarkTheme = isSystemInDarkTheme()
    val fallbackPrimaryColor = MaterialTheme.colorScheme.primary

    val targetAmbientColor = remember(
        customBackgroundInt,
        customPrimaryInt,
        dynamicThemeEnabled,
        isDarkTheme,
        fallbackPrimaryColor
    ) {
        if (dynamicThemeEnabled) {
            Color(customPrimaryInt)
        } else {
            fallbackPrimaryColor
        }
    }

    val animatedAmbientColor by animateColorAsState(
        targetValue = targetAmbientColor,
        animationSpec = tween(durationMillis = 900),
        label = "NowPlayingAmbientBg"
    )

    val baseBg = MaterialTheme.colorScheme.background
    val topAmbientTint = animatedAmbientColor
        .copy(alpha = if (isDarkTheme) 0.38f else 0.18f)
        .compositeOver(baseBg)
    val midAmbientTint = animatedAmbientColor
        .copy(alpha = if (isDarkTheme) 0.14f else 0.06f)
        .compositeOver(baseBg)
    val ambientGradient = Brush.verticalGradient(
        0.0f to topAmbientTint,
        0.48f to midAmbientTint,
        0.82f to baseBg,
        1.0f to baseBg
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .offset { IntOffset(0, animatedOffsetY.toInt()) }
            .background(baseBg)
            .background(ambientGradient)
            .pointerInput(liveSong.id) {
                detectDragGestures(
                    onDragStart = {
                        isVerticalDrag = false
                        dragStartTime = System.currentTimeMillis()
                    },
                    onDragEnd = {
                        if (isVerticalDrag) {
                            val dragDuration = System.currentTimeMillis() - dragStartTime
                            val dragVelocityY = if (dragDuration > 0) (offsetY / dragDuration) * 1000f else 0f
                            if (offsetY > 180f || dragVelocityY > 1000f) {
                                viewModel.dismissNowPlaying()
                            }
                        }
                        offsetY = 0f
                        hasFiredMinimizeHaptic = false
                    },
                    onDragCancel = {
                        offsetY = 0f
                        hasFiredMinimizeHaptic = false
                    },
                    onDrag = { change, dragAmount ->
                        if (!isVerticalDrag) {
                            if (dragAmount.y > 0 && portraitScrollState.value == 0 && abs(dragAmount.y) > abs(dragAmount.x)) {
                                isVerticalDrag = true
                                viewModel.triggerHaptic(HapticStrength.LIGHT)
                            }
                        }
                        if (isVerticalDrag) {
                            change.consume()
                            if (dragAmount.y > 0 || offsetY > 0f) {
                                offsetY = (offsetY + dragAmount.y).coerceAtLeast(0f)
                                if (offsetY > 180f && !hasFiredMinimizeHaptic) {
                                    viewModel.triggerHaptic(HapticStrength.MEDIUM)
                                    hasFiredMinimizeHaptic = true
                                }
                            }
                        }
                    }
                )
            }
    ) {
        val configuration = LocalConfiguration.current
        val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        if (isLandscape) {
            NowPlayingLandscapeContent(
                viewModel = viewModel,
                activeSong = liveSong,
                playbackState = playbackState,
                onMoreClick = onMoreClick,
                onGoToQueue = onGoToQueue
            )
        } else {
            NowPlayingPortraitContent(
                viewModel = viewModel,
                activeSong = liveSong,
                playbackState = playbackState,
                onMoreClick = onMoreClick,
                onGoToQueue = onGoToQueue,
                dragOffsetY = animatedOffsetY
            )
        }
    }
}

@Composable
private fun NowPlayingEmptyState(
    onDismiss: () -> Unit
) {
    var emptyOffsetY by remember { mutableStateOf(0f) }
    val animatedEmptyOffsetY by animateFloatAsState(
        targetValue = emptyOffsetY,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "EmptyNowPlayingSwipeOffsetY"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .offset { IntOffset(0, animatedEmptyOffsetY.toInt()) }
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        if (emptyOffsetY > 180f) {
                            onDismiss()
                        }
                        emptyOffsetY = 0f
                    },
                    onDragCancel = { emptyOffsetY = 0f },
                    onDrag = { change, dragAmount ->
                        if (dragAmount.y > 0 || emptyOffsetY > 0f) {
                            change.consume()
                            emptyOffsetY = (emptyOffsetY + dragAmount.y).coerceAtLeast(0f)
                        }
                    }
                )
            }
    ) {
        IconButton(
            onClick = onDismiss,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp)
                .size(48.dp)
                .background(MaterialTheme.colorScheme.secondary, shape = CircleShape)
        ) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = "Minimize Player",
                tint = MaterialTheme.colorScheme.onBackground
            )
        }

        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = "No Active Song",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "No track playing",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Select a track from your library to start listening.",
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 40.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NowPlayingPortraitContent(
    viewModel: MusicViewModel,
    activeSong: SongEntity,
    playbackState: PlaybackState,
    onMoreClick: (SongEntity) -> Unit,
    onGoToQueue: () -> Unit,
    dragOffsetY: Float
) {
    val currentPosition by viewModel.currentPosition.collectAsStateWithLifecycle()
    val duration by viewModel.duration.collectAsStateWithLifecycle()
    val isShuffleEnabled by viewModel.isShuffleEnabled.collectAsStateWithLifecycle()
    val repeatMode by viewModel.repeatMode.collectAsStateWithLifecycle()
    val sleepTimerRemaining by viewModel.sleepTimerRemaining.collectAsStateWithLifecycle()
    val amplitude by viewModel.audioAmplitude.collectAsStateWithLifecycle()
    val playbackSource by viewModel.playbackSource.collectAsStateWithLifecycle()

    val isPlaying = playbackState is PlaybackState.Playing
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    var albumOffsetX by remember(activeSong.id) { mutableStateOf(0f) }
    val animatedAlbumOffsetX by animateFloatAsState(
        targetValue = albumOffsetX,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "AlbumSwipeOffsetX"
    )
    var hasFiredAlbumSwipeHaptic by remember(activeSong.id) { mutableStateOf(false) }

    var showDevicePickerSheet by remember { mutableStateOf(false) }
    var showLyricsSheet by remember { mutableStateOf(false) }
    var showUpNextSheet by remember { mutableStateOf(false) }
    var showSleepTimerMenu by remember { mutableStateOf(false) }
    var showRemainingTime by rememberSaveable { mutableStateOf(true) }

    val dragProgress = (dragOffsetY / 600f).coerceIn(0f, 1f)
    val dragDismissScale = (1f - (dragProgress * 0.35f)).coerceIn(0.65f, 1.0f)

    val sourceLabel = remember(playbackSource) {
        if (playbackSource.contains("ALBUM", ignoreCase = true)) {
            "PLAYING FROM ALBUM"
        } else {
            playbackSource.substringBefore(":").uppercase(Locale.getDefault()).ifBlank { "PLAYING FROM LIBRARY" }
        }
    }
    val sourceTitle = remember(playbackSource, activeSong.album, activeSong.artist) {
        val afterColon = playbackSource.substringAfter(":", "").trim()
        when {
            afterColon.isNotEmpty() -> afterColon
            activeSong.album.isNotBlank() -> activeSong.album
            else -> activeSong.artist
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Minimalist Top Header: Down chevron left, Source label + album/context center, More dots right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 8.dp)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDrag = { _, dragAmount ->
                            if (dragAmount.y > 10f) {
                                viewModel.dismissNowPlaying()
                            }
                        }
                    )
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = { viewModel.dismissNowPlaying() },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("now_playing_minimize_button")
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Minimize Player",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(28.dp)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = sourceLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.4.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f)
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = sourceTitle,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = { onMoreClick(activeSong) },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("now_playing_more_button")
            ) {
                Icon(
                    imageVector = Icons.Default.MoreHoriz,
                    contentDescription = "Track Options",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        // 2. Large centered album art filling available vertical space cleanly
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .offset { IntOffset(animatedAlbumOffsetX.toInt(), 0) }
                    .graphicsLayer(scaleX = dragDismissScale, scaleY = dragDismissScale)
                    .pointerInput(activeSong.id) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (albumOffsetX > 150f) {
                                    viewModel.playPrevious()
                                } else if (albumOffsetX < -150f) {
                                    viewModel.playNext()
                                }
                                albumOffsetX = 0f
                                hasFiredAlbumSwipeHaptic = false
                            },
                            onDragCancel = {
                                albumOffsetX = 0f
                                hasFiredAlbumSwipeHaptic = false
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                albumOffsetX += dragAmount
                                if (abs(albumOffsetX) > 150f && !hasFiredAlbumSwipeHaptic) {
                                    viewModel.triggerHaptic(HapticStrength.LIGHT)
                                    hasFiredAlbumSwipeHaptic = true
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                NowPlayingHeroAlbumArt(
                    song = activeSong,
                    isPlaying = isPlaying,
                    amplitude = amplitude,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 3. Title + Artist + Favorite Heart
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            ) {
                Text(
                    text = activeSong.title,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = activeSong.artist,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable {
                        viewModel.selectArtistForDetail(activeSong.artist)
                    }
                )
            }

            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.toggleFavorite(activeSong.id)
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("favorite_button")
            ) {
                Icon(
                    imageVector = if (activeSong.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = if (activeSong.isFavorite) "Remove from Favorites" else "Add to Favorites",
                    tint = if (activeSong.isFavorite) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 4. Sleek progress bar + elapsed / remaining-or-total timestamps
        LiquidGlassProgressBar(
            positionMs = currentPosition,
            durationMs = duration,
            onSeek = { viewModel.seekTo(it) },
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatCompactPlaybackMs(currentPosition),
                style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
            )

            val rightTimestamp = if (showRemainingTime && duration > 0L) {
                "-${formatCompactPlaybackMs((duration - currentPosition).coerceAtLeast(0L))}"
            } else {
                formatCompactPlaybackMs(duration)
            }
            Text(
                text = rightTimestamp,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                ),
                modifier = Modifier.clickable { showRemainingTime = !showRemainingTime }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 5. Clean Transport Row: Shuffle, Previous, High-Contrast Play/Pause Circle, Next, Repeat
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.toggleShuffle()
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("shuffle_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Shuffle,
                    contentDescription = "Toggle Shuffle",
                    tint = if (isShuffleEnabled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f)
                    },
                    modifier = Modifier.size(24.dp)
                )
            }

            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.playPrevious()
                },
                modifier = Modifier
                    .size(54.dp)
                    .testTag("prev_button")
            ) {
                Icon(
                    imageVector = Icons.Default.SkipPrevious,
                    contentDescription = "Previous Track",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(38.dp)
                )
            }

            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.togglePlayPause()
                },
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onBackground, shape = CircleShape)
                    .testTag("play_pause_button")
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = "Play/Pause Toggle",
                    tint = MaterialTheme.colorScheme.background,
                    modifier = Modifier.size(36.dp)
                )
            }

            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.playNext()
                },
                modifier = Modifier
                    .size(54.dp)
                    .testTag("next_button")
            ) {
                Icon(
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = "Next Track",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(38.dp)
                )
            }

            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.toggleRepeatMode()
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("repeat_button")
            ) {
                Icon(
                    imageVector = if (repeatMode == PlayerRepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                    contentDescription = "Toggle Repeat",
                    tint = if (repeatMode != PlayerRepeatMode.OFF) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f)
                    },
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 6. Clean 4-Icon Bottom Utility Row: Lyrics, Sleep Timer, Share, Up Next Queue
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { showLyricsSheet = true },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("lyrics_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Mic,
                    contentDescription = "Lyrics",
                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.76f),
                    modifier = Modifier.size(22.dp)
                )
            }

            Box {
                IconButton(
                    onClick = { showSleepTimerMenu = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("sleep_timer_badge")
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.Bedtime,
                            contentDescription = "Sleep Timer",
                            tint = if (sleepTimerRemaining != null) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onBackground.copy(alpha = 0.76f)
                            },
                            modifier = Modifier.size(22.dp)
                        )
                        if (sleepTimerRemaining != null) {
                            val mins = sleepTimerRemaining!! / 60
                            val secs = sleepTimerRemaining!! % 60
                            Text(
                                text = String.format(Locale.getDefault(), "%d:%02d", mins, secs),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                }

                DropdownMenu(
                    expanded = showSleepTimerMenu,
                    onDismissRequest = { showSleepTimerMenu = false }
                ) {
                    listOf(
                        0 to "Turn Off",
                        5 to "5 minutes",
                        15 to "15 minutes",
                        30 to "30 minutes",
                        60 to "60 minutes"
                    ).forEach { (mins, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                viewModel.setSleepTimer(mins)
                                showSleepTimerMenu = false
                            }
                        )
                    }
                }
            }

            IconButton(
                onClick = {
                    val shareIntent = Intent().apply {
                        action = Intent.ACTION_SEND
                        type = "text/plain"
                        putExtra(
                            Intent.EXTRA_TEXT,
                            "Listening to '${activeSong.title}' by ${activeSong.artist} on Fluidica"
                        )
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share Track"))
                },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Share,
                    contentDescription = "Share Track",
                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.76f),
                    modifier = Modifier.size(22.dp)
                )
            }

            IconButton(
                onClick = { showUpNextSheet = true },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("now_playing_queue_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                    contentDescription = "Up Next Queue",
                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.76f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }

    if (showLyricsSheet) {
        val lyricsSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showLyricsSheet = false },
            sheetState = lyricsSheetState,
            containerColor = FluidicaTheme.colors.surface.copy(alpha = if (isDark) 0.96f else 0.98f),
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                SyncedLyricsPanel(
                    viewModel = viewModel,
                    currentPosition = currentPosition,
                    duration = duration
                )
            }
        }
    }

    if (showUpNextSheet) {
        val queueSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showUpNextSheet = false },
            sheetState = queueSheetState,
            containerColor = FluidicaTheme.colors.surface.copy(alpha = if (isDark) 0.96f else 0.98f),
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    Row(
                        modifier = Modifier
                            .clip(FluidicaFullShape)
                            .background(MaterialTheme.colorScheme.secondary)
                            .clickable {
                                showUpNextSheet = false
                                showDevicePickerSheet = true
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Devices,
                            contentDescription = "Connect to a device",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Devices",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                }
                WindowedQueuePanel(
                    viewModel = viewModel,
                    isPlaybackPlaying = isPlaying,
                    onMoreClick = onMoreClick,
                    onOpenFullQueue = {
                        showUpNextSheet = false
                        onGoToQueue()
                    }
                )
            }
        }
    }

    if (showDevicePickerSheet) {
        DevicePickerBottomSheet(onDismiss = { showDevicePickerSheet = false })
    }
}

@Composable
private fun NowPlayingLandscapeContent(
    viewModel: MusicViewModel,
    activeSong: SongEntity,
    playbackState: PlaybackState,
    onMoreClick: (SongEntity) -> Unit,
    onGoToQueue: () -> Unit
) {
    val currentPosition by viewModel.currentPosition.collectAsStateWithLifecycle()
    val duration by viewModel.duration.collectAsStateWithLifecycle()
    val isShuffleEnabled by viewModel.isShuffleEnabled.collectAsStateWithLifecycle()
    val repeatMode by viewModel.repeatMode.collectAsStateWithLifecycle()
    val sleepTimerRemaining by viewModel.sleepTimerRemaining.collectAsStateWithLifecycle()
    val queue by viewModel.queue.collectAsStateWithLifecycle()
    val amplitude by viewModel.audioAmplitude.collectAsStateWithLifecycle()

    val isPlaying = playbackState is PlaybackState.Playing
    val haptic = LocalHapticFeedback.current
    var activePanel by rememberSaveable { mutableStateOf(NowPlayingPanel.UP_NEXT) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = { viewModel.dismissNowPlaying() },
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.secondary, shape = CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Minimize Player",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }

            Text(
                text = "Now Playing",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            )

            IconButton(
                onClick = { onMoreClick(activeSong) },
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.secondary, shape = CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.MoreHoriz,
                    contentDescription = "Track Options",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1.05f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    NowPlayingHeroAlbumArt(
                        song = activeSong,
                        isPlaying = isPlaying,
                        amplitude = amplitude,
                        modifier = Modifier.size(112.dp)
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeSong.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = activeSong.artist,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = { viewModel.toggleFavorite(activeSong.id) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(
                                        color = if (activeSong.isFavorite) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondary,
                                        shape = CircleShape
                                    )
                                    .testTag("favorite_button_landscape")
                            ) {
                                Icon(
                                    imageVector = if (activeSong.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = "Toggle Favorite",
                                    tint = if (activeSong.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            SleepTimerPill(
                                sleepTimerRemaining = sleepTimerRemaining,
                                onSelectMinutes = { viewModel.setSleepTimer(it) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LiquidGlassProgressBar(
                    positionMs = currentPosition,
                    durationMs = duration,
                    onSeek = { viewModel.seekTo(it) },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatPlaybackMs(currentPosition),
                        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                    Text(
                        text = formatPlaybackMs(duration),
                        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.toggleShuffle()
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (isShuffleEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.playPrevious()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .background(MaterialTheme.colorScheme.secondary, shape = CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = "Previous",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.togglePlayPause()
                        },
                        modifier = Modifier
                            .size(60.dp)
                            .glowShadow(shape = CircleShape)
                            .background(MaterialTheme.colorScheme.primary, shape = CircleShape)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.playNext()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .background(MaterialTheme.colorScheme.secondary, shape = CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "Next",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.toggleRepeatMode()
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (repeatMode == PlayerRepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                            contentDescription = "Repeat",
                            tint = if (repeatMode != PlayerRepeatMode.OFF) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            val panelShape = RoundedCornerShape(FluidicaRadius.Base)
            Column(
                modifier = Modifier
                    .weight(1.15f)
                    .fillMaxHeight()
                    .artShadow(shape = panelShape)
                    .clip(panelShape)
                    .background(FluidicaTheme.colors.card)
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), panelShape)
                    .padding(12.dp)
            ) {
                NowPlayingSegmentedControl(
                    selectedPanel = activePanel,
                    queueSize = queue.size,
                    onSelectPanel = { activePanel = it }
                )

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    when (activePanel) {
                        NowPlayingPanel.LYRICS -> SyncedLyricsPanel(
                            viewModel = viewModel,
                            currentPosition = currentPosition,
                            duration = duration
                        )

                        NowPlayingPanel.UP_NEXT -> WindowedQueuePanel(
                            viewModel = viewModel,
                            isPlaybackPlaying = isPlaying,
                            onMoreClick = onMoreClick,
                            onOpenFullQueue = onGoToQueue
                        )
                    }
                }
            }
        }
    }
}

/**
 * Large Now Playing artwork with beat-reactive scale, ambient glow, and radial-gradient
 * placeholder (bright hue top-left -> darker) when there is no embedded album art.
 */
@Composable
private fun NowPlayingHeroAlbumArt(
    song: SongEntity,
    isPlaying: Boolean,
    amplitude: Float,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var artSource by remember(song.albumId) { mutableStateOf<Any?>(null) }

    LaunchedEffect(song.albumId) {
        if (song.albumId > 0) {
            val localArtFile = File(context.filesDir, "downloads/art_${song.albumId}.jpg")
            val hasLocalArt = withContext(Dispatchers.IO) { localArtFile.exists() }
            artSource = if (hasLocalArt) {
                localArtFile
            } else {
                ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), song.albumId)
            }
        } else {
            artSource = null
        }
    }

    val artModel = remember(artSource, context) {
        artSource?.let {
            ImageRequest.Builder(context)
                .data(it)
                .crossfade(true)
                .build()
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "hero_album_beat_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isPlaying) 1.035f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hero_pulse_scale"
    )
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(24000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hero_placeholder_rotation"
    )

    val reactiveScale = if (isPlaying) pulseScale + amplitude * 0.045f else 1f
    val glowScale = 1.0f + amplitude * 0.22f
    val glowAlpha = if (isPlaying) (0.20f + amplitude * 0.60f).coerceAtMost(0.88f) else 0.12f
    val artShape = RoundedCornerShape(18.dp)

    val (orbBright, orbMid, orbDark) = remember(song.albumId, song.id) {
        fluidicaPlaceholderPalette(song.albumId.takeIf { it > 0L } ?: song.id)
    }

    val painter = rememberAsyncImagePainter(model = artModel)
    val hasEmbeddedArt = artModel != null && painter.state is AsyncImagePainter.State.Success

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        // Ambient beat-reactive glow halo
        Box(
            modifier = Modifier
                .fillMaxSize()
                .scale(glowScale)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            orbBright.copy(alpha = glowAlpha),
                            Color.Transparent
                        )
                    ),
                    shape = artShape
                )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = reactiveScale
                    scaleY = reactiveScale
                }
                .artShadow(shape = artShape, elevation = 18.dp)
                .clip(artShape)
                .drawBehind {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(orbBright, orbMid, orbDark),
                            center = Offset(size.width * 0.28f, size.height * 0.26f),
                            radius = size.maxDimension * 1.15f
                        )
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            // Crisp unboxed translucent MusicNote icon when embedded cover art is unavailable
            if (!hasEmbeddedArt) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = "${song.title} artwork placeholder",
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.fillMaxSize(0.38f)
                )
            }

            if (artModel != null) {
                Image(
                    painter = painter,
                    contentDescription = "${song.title} album art",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(if (hasEmbeddedArt) 1f else 0f)
                )
            }
        }
    }
}

@Composable
private fun NowPlayingSegmentedControl(
    selectedPanel: NowPlayingPanel,
    queueSize: Int,
    onSelectPanel: (NowPlayingPanel) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(FluidicaFullShape)
            .background(MaterialTheme.colorScheme.secondary)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NowPlayingPanel.entries.forEach { panel ->
            val isSelected = selectedPanel == panel
            val label = when (panel) {
                NowPlayingPanel.UP_NEXT -> "Up Next ($queueSize)"
                else -> panel.label
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .sizeIn(minHeight = 40.dp)
                    .clip(FluidicaFullShape)
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                    )
                    .clickable { onSelectPanel(panel) }
                    .padding(horizontal = 8.dp, vertical = 10.dp)
                    .testTag("now_playing_segment_${panel.name.lowercase(Locale.getDefault())}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SyncedLyricsPanel(
    viewModel: MusicViewModel,
    currentPosition: Long,
    duration: Long
) {
    val lyricsState by viewModel.lyricsState.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Live Lyric Sync",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )

            Box(
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 40.dp)
                    .clip(FluidicaFullShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable { viewModel.fetchLyricsOnline() }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .testTag("lyrics_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CloudDownload,
                        contentDescription = "Fetch Lyrics",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Fetch",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Crossfade(targetState = lyricsState, label = "LyricsPanelCrossfade") { state ->
            when (state) {
                is LyricsState.Idle -> {
                    Text(
                        text = "Tap Fetch to sync lyrics from LRCLIB.",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp)
                    )
                }

                is LyricsState.Loading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicatorSpinner(modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Syncing lyrics...",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }

                is LyricsState.Success -> {
                    val parsedLrcLines = remember(state.lyrics) {
                        state.lyrics.split("\n")
                            .map { it.trim() }
                            .filter { it.isNotBlank() }
                            .mapNotNull { line ->
                                val closeIndex = line.indexOf(']')
                                if (line.startsWith("[") && closeIndex > 0) {
                                    val timeStr = line.substring(1, closeIndex)
                                    val text = line.substring(closeIndex + 1).trim()
                                    val timeMs = parseLrcTimestamp(timeStr)
                                    if (timeMs != null) Pair(timeMs, text) else null
                                } else {
                                    null
                                }
                            }
                    }

                    val isSynced = parsedLrcLines.isNotEmpty()
                    val lines = remember(state.lyrics, isSynced) {
                        if (isSynced) {
                            parsedLrcLines.map { it.second }
                        } else {
                            state.lyrics.split("\n")
                                .map { it.trim() }
                                .filter { it.isNotBlank() }
                        }
                    }

                    if (lines.isEmpty()) {
                        Text(
                            text = state.lyrics,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                lineHeight = 26.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        val currentLineIdx = remember(currentPosition, duration, lines, parsedLrcLines) {
                            if (isSynced) {
                                val idx = parsedLrcLines.indexOfLast { currentPosition >= it.first }
                                if (idx != -1) idx else 0
                            } else {
                                if (duration > 0 && lines.isNotEmpty()) {
                                    ((currentPosition.toFloat() / duration.toFloat()) * lines.size)
                                        .toInt()
                                        .coerceIn(0, lines.lastIndex)
                                } else {
                                    0
                                }
                            }
                        }

                        val listState = rememberLazyListState()
                        LaunchedEffect(currentLineIdx) {
                            if (currentLineIdx >= 0 && lines.isNotEmpty()) {
                                listState.animateScrollToItem(
                                    index = currentLineIdx,
                                    scrollOffset = -140
                                )
                            }
                        }

                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(300.dp)
                                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                                .drawWithContent {
                                    drawContent()
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(Color.Transparent, Color.Black),
                                            startY = 0f,
                                            endY = 44.dp.toPx()
                                        ),
                                        blendMode = BlendMode.DstIn
                                    )
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(Color.Black, Color.Transparent),
                                            startY = size.height - 44.dp.toPx(),
                                            endY = size.height
                                        ),
                                        blendMode = BlendMode.DstIn
                                    )
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 56.dp)
                        ) {
                            itemsIndexed(lines) { index, line ->
                                val isCurrent = index == currentLineIdx
                                val lineShape = RoundedCornerShape(FluidicaRadius.Base)

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(lineShape)
                                        .background(
                                            if (isCurrent) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                Color.Transparent
                                            }
                                        )
                                        .then(
                                            if (isSynced) {
                                                Modifier.clickable {
                                                    viewModel.seekTo(parsedLrcLines[index].first)
                                                }
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = line,
                                        style = if (isCurrent) {
                                            MaterialTheme.typography.bodyLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 17.sp,
                                                color = MaterialTheme.colorScheme.primary,
                                                lineHeight = 24.sp
                                            )
                                        } else {
                                            MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                                lineHeight = 22.sp
                                            )
                                        },
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }

                is LyricsState.Error -> {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WindowedQueuePanel(
    viewModel: MusicViewModel,
    isPlaybackPlaying: Boolean,
    onMoreClick: (SongEntity) -> Unit,
    onOpenFullQueue: () -> Unit
) {
    val queue by viewModel.queue.collectAsStateWithLifecycle()
    val allSongs by viewModel.songs.collectAsStateWithLifecycle()
    val currentIndex by viewModel.currentIndex.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Up Next Queue",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
            Text(
                text = "Full Queue",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .clip(FluidicaFullShape)
                    .clickable(onClick = onOpenFullQueue)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (queue.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Queue is empty. Play tracks from your library to build Up Next.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                itemsIndexed(
                    items = queue,
                    key = { index, song -> "${song.id}_$index" }
                ) { index, queueSong ->
                    val isCurrent = index == currentIndex
                    val liveSong = allSongs.find { it.id == queueSong.id } ?: queueSong

                    FluidicaSongRow(
                        song = liveSong,
                        isActive = isCurrent,
                        isPlaying = isCurrent && isPlaybackPlaying,
                        onClick = {
                            viewModel.seekTo(0)
                            viewModel.playQueueSongAtIndex(index)
                        },
                        onFavoriteClick = {
                            viewModel.toggleFavorite(liveSong.id)
                        },
                        onMoreClick = {
                            onMoreClick(liveSong)
                        },
                        horizontalPadding = 0.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun SleepTimerPill(
    sleepTimerRemaining: Long?,
    onSelectMinutes: (Int) -> Unit
) {
    var showTimerMenu by remember { mutableStateOf(false) }

    Box {
        Row(
            modifier = Modifier
                .sizeIn(minHeight = 40.dp)
                .clip(FluidicaFullShape)
                .background(
                    if (sleepTimerRemaining != null) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.secondary
                    }
                )
                .clickable { showTimerMenu = true }
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .testTag("sleep_timer_badge"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Timer,
                contentDescription = "Sleep Timer",
                tint = if (sleepTimerRemaining != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (sleepTimerRemaining != null) {
                    val minutes = sleepTimerRemaining / 60
                    val seconds = sleepTimerRemaining % 60
                    String.format(Locale.getDefault(), "Sleep %02d:%02d", minutes, seconds)
                } else {
                    "Sleep Timer"
                },
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = if (sleepTimerRemaining != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }

        DropdownMenu(
            expanded = showTimerMenu,
            onDismissRequest = { showTimerMenu = false }
        ) {
            listOf(
                0 to "Turn Off",
                5 to "5 minutes",
                15 to "15 minutes",
                30 to "30 minutes",
                60 to "60 minutes"
            ).forEach { (mins, label) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = {
                        onSelectMinutes(mins)
                        showTimerMenu = false
                    }
                )
            }
        }
    }
}

private fun parseLrcTimestamp(timeStr: String): Long? {
    val parts = timeStr.trim().removeSurrounding("[", "]").split(":")
    if (parts.size >= 2) {
        val min = parts[0].toLongOrNull() ?: return null
        val secAndMs = parts[1].split(".", ":")
        val sec = secAndMs[0].toLongOrNull() ?: return null
        val ms = if (secAndMs.size > 1) {
            val msStr = secAndMs[1]
            val parsed = msStr.toLongOrNull() ?: 0L
            if (msStr.length == 2) parsed * 10 else parsed
        } else {
            0L
        }
        return (min * 60 + sec) * 1000 + ms
    }
    return null
}

private fun formatCompactPlaybackMs(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) / 1000L)
    val seconds = totalSeconds % 60
    val minutes = totalSeconds / 60
    return String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
}

private fun formatPlaybackMs(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) / 1000L)
    val seconds = totalSeconds % 60
    val minutes = totalSeconds / 60
    return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
}
