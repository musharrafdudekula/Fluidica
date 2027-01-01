package com.example.ui

import android.content.Intent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RingVolume
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.GlassmorphicAlbumArt
import com.example.MusicViewModel
import com.example.SongEntity
import com.example.ui.theme.FluidicaFullShape
import com.example.ui.theme.FluidicaRadius
import com.example.ui.theme.FluidicaTheme
import com.example.ui.theme.artShadow
import com.example.ui.theme.isSystemInDarkTheme

/**
 * Animated equalizer bars rendered in the accent color to mark the currently playing track.
 */
@Composable
fun AnimatedEqualizerBars(
    color: Color = MaterialTheme.colorScheme.primary,
    isAnimating: Boolean = true,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "song_row_equalizer")

    val bar1 by infiniteTransition.animateFloat(
        initialValue = 0.30f,
        targetValue = 1.00f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 420, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq_bar_1"
    )
    val bar2 by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 360, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq_bar_2"
    )
    val bar3 by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq_bar_3"
    )

    val heights = if (isAnimating) {
        listOf(bar1, bar2, bar3)
    } else {
        listOf(0.55f, 0.90f, 0.40f)
    }

    Row(
        modifier = modifier.height(14.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        heights.forEach { fraction ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((14f * fraction).dp)
                    .clip(FluidicaFullShape)
                    .background(color)
            )
        }
    }
}

/**
 * Unified Fluidica track row used everywhere a track is listed:
 * - Rounded 8dp art thumbnail
 * - Medium title
 * - Muted "artist · album" subtitle
 * - Favorite heart + 3-dot menu button on the right
 * - Currently playing row: accent-colored animated equalizer bars + accent-tinted background
 *   with explicit light/dark mode contrast branching.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FluidicaSongRow(
    song: SongEntity,
    isActive: Boolean,
    isPlaying: Boolean = isActive,
    isEditMode: Boolean = false,
    isSelected: Boolean = false,
    onSelectClick: () -> Unit = {},
    onClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 16.dp
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val rowShape = RoundedCornerShape(FluidicaRadius.Base)
    val thumbShape = RoundedCornerShape(8.dp)

    val cardBase = FluidicaTheme.colors.card
    val backgroundColor = if (isActive) {
        if (isDark) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f).compositeOver(cardBase)
        } else {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.10f).compositeOver(cardBase)
        }
    } else {
        Color.Transparent
    }

    val borderColor = if (isActive) {
        if (isDark) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
        } else {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.34f)
        }
    } else {
        Color.Transparent
    }

    val titleColor = if (isActive) {
        if (isDark) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    val subtitleColor = if (isActive) {
        if (isDark) {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val subtitleText = remember(song.artist, song.album) {
        when {
            song.artist.isNotBlank() && song.album.isNotBlank() -> "${song.artist} · ${song.album}"
            song.artist.isNotBlank() -> song.artist
            song.album.isNotBlank() -> song.album
            else -> "Unknown Artist"
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = 2.dp)
            .clip(rowShape)
            .background(color = backgroundColor, shape = rowShape)
            .then(
                if (isActive) {
                    Modifier.border(width = 1.dp, color = borderColor, shape = rowShape)
                } else {
                    Modifier
                }
            )
            .combinedClickable(
                onClick = if (isEditMode) onSelectClick else onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onMoreClick()
                }
            )
            .padding(
                start = if (isActive) 10.dp else 4.dp,
                top = 8.dp,
                bottom = 8.dp,
                end = 2.dp
            )
            .testTag("song_row_${song.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isEditMode) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onSelectClick() },
                modifier = Modifier.padding(end = 4.dp)
            )
        }

        // Rounded 8dp art thumbnail
        GlassmorphicAlbumArt(
            albumId = song.albumId,
            isDemo = song.isDemo,
            isPlaying = false,
            cornerRadius = 8.dp,
            modifier = Modifier
                .size(48.dp)
                .clip(thumbShape)
        )

        Spacer(modifier = Modifier.width(12.dp))

        // Title (medium) + "artist · album" subtitle (muted)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isActive) {
                    AnimatedEqualizerBars(
                        color = MaterialTheme.colorScheme.primary,
                        isAnimating = isPlaying,
                        modifier = Modifier.testTag("song_row_equalizer_${song.id}")
                    )
                }
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                        color = titleColor
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = subtitleText,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = subtitleColor
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Right side: favorite heart + 3-dot button
        IconButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onFavoriteClick()
            },
            modifier = Modifier
                .size(48.dp)
                .testTag("song_row_favorite_${song.id}")
        ) {
            Icon(
                imageVector = if (song.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = if (song.isFavorite) "Remove from favorites" else "Add to favorites",
                tint = if (song.isFavorite) {
                    MaterialTheme.colorScheme.primary
                } else {
                    if (isActive && isDark) {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                    }
                },
                modifier = Modifier.size(19.dp)
            )
        }

        IconButton(
            onClick = onMoreClick,
            modifier = Modifier
                .size(48.dp)
                .testTag("song_row_more_${song.id}")
        ) {
            Icon(
                imageVector = Icons.Default.MoreHoriz,
                contentDescription = "More options for ${song.title}",
                tint = if (isActive && isDark) {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.84f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Per-song glassmorphic 3-dot bottom sheet matching Fluidica design tokens:
 * Play Next, Add to Queue, Add to Playlist, Go to Artist, Go to Album,
 * Share, Sleep Timer, and Remove from Queue (only when song is in queue).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FluidicaSongActionsBottomSheet(
    song: SongEntity,
    viewModel: MusicViewModel,
    onDismiss: () -> Unit,
    onNavigateToArtist: (String) -> Unit,
    onNavigateToAlbum: (String) -> Unit,
    onShowAddToPlaylist: (SongEntity) -> Unit,
    onEditInfo: (SongEntity) -> Unit,
    onMakeRingtone: (SongEntity) -> Unit
) {
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val allSongs by viewModel.songs.collectAsStateWithLifecycle()
    val liveSong = remember(song, allSongs) {
        allSongs.find { it.id == song.id } ?: song
    }
    val queue by viewModel.queue.collectAsStateWithLifecycle()
    val queueIndex = remember(queue, liveSong.id) {
        queue.indexOfFirst { it.id == liveSong.id }
    }
    val isInQueue = queueIndex != -1
    val sleepTimer by viewModel.sleepTimer.collectAsStateWithLifecycle()
    var showSleepTimerPicker by remember { mutableStateOf(false) }
    val soundProfiles by viewModel.soundProfiles.collectAsStateWithLifecycle()
    var showProfilePicker by remember { mutableStateOf(false) }

    val glassSurfaceBrush = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.14f else 0.08f)
                .compositeOver(FluidicaTheme.colors.surface.copy(alpha = if (isDark) 0.94f else 0.97f)),
            FluidicaTheme.colors.surface.copy(alpha = if (isDark) 0.97f else 0.98f)
        )
    )
    val sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = sheetShape,
        containerColor = Color.Transparent,
        scrimColor = Color.Black.copy(alpha = if (isDark) 0.58f else 0.36f),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .artShadow(shape = sheetShape)
                .clip(sheetShape)
                .background(brush = glassSurfaceBrush, shape = sheetShape)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.85f else 0.7f),
                    shape = sheetShape
                )
                .navigationBarsPadding()
                .padding(bottom = 18.dp)
                .testTag("song_actions_bottom_sheet")
        ) {
            // Subtle glass pill handle
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 12.dp, bottom = 10.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(FluidicaFullShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
            )

            // Song summary header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassmorphicAlbumArt(
                    albumId = liveSong.albumId,
                    isDemo = liveSong.isDemo,
                    isPlaying = false,
                    cornerRadius = 8.dp,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(8.dp))
                )

                Spacer(modifier = Modifier.width(14.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = liveSong.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val metaText = if (liveSong.album.isNotBlank()) {
                        "${liveSong.artist} · ${liveSong.album}"
                    } else {
                        liveSong.artist
                    }
                    Text(
                        text = metaText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = { viewModel.toggleFavorite(liveSong.id) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("sheet_favorite_button")
                ) {
                    Icon(
                        imageVector = if (liveSong.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = if (liveSong.isFavorite) "Remove from favorites" else "Add to favorites",
                        tint = if (liveSong.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                SongSheetActionRow(
                    icon = Icons.AutoMirrored.Filled.PlaylistPlay,
                    title = "Play Next",
                    onClick = {
                        viewModel.insertPlayNext(liveSong)
                        onDismiss()
                    },
                    testTag = "sheet_action_play_next"
                )

                SongSheetActionRow(
                    icon = Icons.AutoMirrored.Filled.QueueMusic,
                    title = "Add to Queue",
                    onClick = {
                        viewModel.addToQueue(liveSong)
                        onDismiss()
                    },
                    testTag = "sheet_action_add_to_queue"
                )

                SongSheetActionRow(
                    icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                    title = "Add to Playlist",
                    onClick = {
                        onShowAddToPlaylist(liveSong)
                        onDismiss()
                    },
                    testTag = "sheet_action_add_to_playlist"
                )

                SongSheetActionRow(
                    icon = Icons.Default.Person,
                    title = "Go to Artist",
                    onClick = {
                        onNavigateToArtist(liveSong.artist)
                        onDismiss()
                    },
                    testTag = "sheet_action_go_to_artist"
                )

                SongSheetActionRow(
                    icon = Icons.Default.Album,
                    title = "Go to Album",
                    onClick = {
                        onNavigateToAlbum(liveSong.album)
                        onDismiss()
                    },
                    testTag = "sheet_action_go_to_album"
                )

                SongSheetActionRow(
                    icon = Icons.Default.Edit,
                    title = "Edit Song Info",
                    onClick = {
                        onEditInfo(liveSong)
                        onDismiss()
                    },
                    testTag = "sheet_action_edit_info"
                )

                if (!liveSong.isDemo) {
                    SongSheetActionRow(
                        icon = Icons.Default.RingVolume,
                        title = "Make Ringtone",
                        onClick = {
                            onMakeRingtone(liveSong)
                            onDismiss()
                        },
                        testTag = "sheet_action_make_ringtone"
                    )
                }

                SongSheetActionRow(
                    icon = Icons.Default.Share,
                    title = "Share",
                    onClick = {
                        val shareIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Listening to '${liveSong.title}' by ${liveSong.artist} on Fluidica"
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share Track"))
                        onDismiss()
                    },
                    testTag = "sheet_action_share"
                )

                Box {
                    SongSheetActionRow(
                        icon = Icons.Default.Timer,
                        title = sleepTimer?.let { "Sleep Timer (${it.label()})" } ?: "Sleep Timer",
                        tint = if (sleepTimer != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        onClick = { showSleepTimerPicker = true },
                        testTag = "sheet_action_sleep_timer"
                    )
                    SleepTimerMenu(
                        expanded = showSleepTimerPicker,
                        onDismiss = { showSleepTimerPicker = false },
                        onSelect = {
                            viewModel.setSleepTimer(it)
                            onDismiss()
                        }
                    )
                }

                Box {
                    SongSheetActionRow(
                        icon = Icons.Outlined.Tune,
                        title = "Sound Profile (${soundProfiles.active.name})",
                        onClick = { showProfilePicker = true },
                        testTag = "sheet_action_sound_profile"
                    )
                    SoundProfileMenu(
                        expanded = showProfilePicker,
                        profiles = soundProfiles,
                        onDismiss = { showProfilePicker = false },
                        onSelect = {
                            viewModel.switchSoundProfile(it)
                            onDismiss()
                        }
                    )
                }

                if (isInQueue) {
                    SongSheetActionRow(
                        icon = Icons.Default.DeleteOutline,
                        title = "Remove from Queue",
                        tint = MaterialTheme.colorScheme.error,
                        onClick = {
                            viewModel.removeFromQueue(queueIndex)
                            onDismiss()
                        },
                        testTag = "sheet_action_remove_from_queue"
                    )
                }
            }
        }
    }
}

@Composable
private fun SongSheetActionRow(
    icon: ImageVector,
    title: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sizeIn(minHeight = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(FluidicaRadius.Base))
                .background(
                    if (tint == MaterialTheme.colorScheme.error) {
                        MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                    } else {
                        MaterialTheme.colorScheme.secondary
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (tint == MaterialTheme.colorScheme.onSurface) MaterialTheme.colorScheme.primary else tint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = FontWeight.Medium,
                color = tint
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
