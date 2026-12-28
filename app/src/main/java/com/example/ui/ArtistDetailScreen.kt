package com.example.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MusicViewModel
import com.example.SongEntity
import com.example.GlassmorphicAlbumArt
import android.content.ContentUris
import android.net.Uri
import androidx.compose.animation.core.*
import androidx.compose.ui.draw.blur
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.draw.drawBehind
import kotlinx.coroutines.launch

@Composable
fun ArtistDetailScreen(
    artistName: String,
    viewModel: MusicViewModel,
    onBackClick: () -> Unit,
    onMoreClick: (SongEntity) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val songs by viewModel.songs.collectAsStateWithLifecycle()
    val activeSong by viewModel.playbackState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current

    // Filter songs and albums of this specific artist
    val artistSongs = remember(songs, artistName) {
        songs.filter { it.artist.equals(artistName, ignoreCase = true) }
    }
    val artistAlbums = remember(artistSongs) {
        artistSongs.map { it.album }.distinct()
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val solidBgColor = MaterialTheme.colorScheme.background
    val context = androidx.compose.ui.platform.LocalContext.current

    var artistImageUrl by remember(artistName) { mutableStateOf<String?>(null) }
    LaunchedEffect(artistName) {
        artistImageUrl = try {
            com.example.OnlineMetadataService.fetchArtistImageUrl(context, artistName)
        } catch (e: Exception) {
            null
        }
    }

    // Base atmospheric solid background to block underlying tabs + glassmorphic gradient
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(solidBgColor)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.15f else 0.25f),
                        Color.Transparent
                    )
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
            // Hero section with dynamic gradient card and proper status bar padding
            item {
                val primarySong = artistSongs.firstOrNull()
                val localArtFile = if (primarySong != null) java.io.File(LocalContext.current.filesDir, "downloads/art_${primarySong.albumId}.jpg") else null
                val artUri = if (localArtFile != null && localArtFile.exists()) {
                    Uri.fromFile(localArtFile)
                } else if (primarySong != null && primarySong.albumId > 0 && !primarySong.isDemo) {
                    ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), primarySong.albumId)
                } else {
                    null
                }
                
                val themeColors = remember(artistName) { getArtistThemeColors(artistName) }
                val accentColor = themeColors.firstOrNull() ?: MaterialTheme.colorScheme.primary
                
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(310.dp)
                        .clipToBounds()
                ) {
                    // Layer 1: High-Performance GPU-drawn Ambient Mesh Gradient
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawBehind {
                                val width = this.size.width
                                val height = this.size.height
                                
                                // Draw primary ambient glow (Soft, natural falloff via radial gradient instead of blur filter)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            accentColor.copy(alpha = if (isDark) 0.35f else 0.12f),
                                            Color.Transparent
                                        ),
                                        center = androidx.compose.ui.geometry.Offset(width * 0.25f, height * 0.35f),
                                        radius = width * 0.85f
                                    ),
                                    radius = width * 0.85f
                                )
                                
                                // Draw secondary ambient glow
                                val secondaryColor = if (themeColors.size > 1) themeColors[1] else accentColor
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            secondaryColor.copy(alpha = if (isDark) 0.3f else 0.1f),
                                            Color.Transparent
                                        ),
                                        center = androidx.compose.ui.geometry.Offset(width * 0.75f, height * 0.65f),
                                        radius = width * 0.75f
                                    ),
                                    radius = width * 0.75f
                                )
                            }
                    ) {
                        // Optional static artwork layer with GPU-accelerated gradient blending (No blur filter)
                        if (artUri != null) {
                            AsyncImage(
                                model = ImageRequest.Builder(LocalContext.current)
                                    .data(artUri)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { 
                                        alpha = 0.2f // Blend softly into the ambient mesh background
                                    }
                            )
                        }
                    }

                    // Layer 2: Glassmorphic vertical overlay to fade background beautifully
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        solidBgColor.copy(alpha = 0.15f),
                                        solidBgColor.copy(alpha = 0.6f),
                                        solidBgColor
                                    )
                                )
                            )
                    )
                    
                    // Subtle glassmorphic horizontal light reflection line at bottom
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.0f),
                                        Color.White.copy(alpha = if (isDark) 0.15f else 0.35f),
                                        Color.White.copy(alpha = 0.0f)
                                    )
                                )
                            )
                    )

                    // Foreground layout containing details
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .padding(top = 48.dp)
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Circular Artist Emblem (High Polish Glow with dynamic dynamic stroke matching the primary theme color)
                            Box(
                                modifier = Modifier
                                    .size(80.dp)
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(
                                                accentColor.copy(alpha = 0.4f),
                                                accentColor.copy(alpha = 0.1f)
                                            )
                                        ),
                                        shape = CircleShape
                                    )
                                    .border(2.5.dp, accentColor, shape = CircleShape)
                                    .shadow(8.dp, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!artistImageUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = artistImageUrl,
                                        contentDescription = artistName,
                                        modifier = Modifier
                                            .size(80.dp)
                                            .clip(CircleShape),
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = if (isDark) Color.White else accentColor,
                                        modifier = Modifier.size(42.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(18.dp))
                            Column {
                                Text(
                                    text = "ARTIST",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 2.sp,
                                        color = if (isDark) accentColor else MaterialTheme.colorScheme.primary
                                    )
                                )
                                Text(
                                    text = artistName,
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        letterSpacing = (-0.5).sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${artistSongs.size} ${if (artistSongs.size == 1) "track" else "tracks"}  •  ${artistAlbums.size} ${if (artistAlbums.size == 1) "album" else "albums"}",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(22.dp))

                        // Play All Button with dynamic theme color glow
                        val scope = rememberCoroutineScope()
                        var isPlayAllLoading by remember { mutableStateOf(false) }

                        Button(
                            onClick = {
                                if (artistSongs.isNotEmpty() && !isPlayAllLoading) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    isPlayAllLoading = true
                                    scope.launch {
                                        kotlinx.coroutines.delay(400)
                                        viewModel.playSong(artistSongs.first(), artistSongs)
                                        isPlayAllLoading = false
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(100.dp),
                            modifier = Modifier
                                .align(Alignment.Start)
                                .shadow(8.dp, RoundedCornerShape(100.dp))
                        ) {
                            if (isPlayAllLoading) {
                                com.example.ConsistentLoadingSpinner(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f)
                                )
                            } else {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (isPlayAllLoading) "LOADING..." else "PLAY ALL",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }
                }
            }

            // Albums Carousel Section
            if (artistAlbums.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Albums in Library",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        ),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(artistAlbums) { albumName ->
                            val albumSongs = artistSongs.filter { it.album == albumName }
                            val firstSong = albumSongs.firstOrNull()
                            
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isDark) Color.White.copy(alpha = 0.04f)
                                    else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .width(150.dp)
                                    .clickable {
                                        if (albumSongs.isNotEmpty()) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            viewModel.playSong(albumSongs.first(), albumSongs)
                                        }
                                    }
                                    .border(
                                        1.dp,
                                        if (isDark) Color.White.copy(alpha = 0.06f)
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.15f),
                                        shape = RoundedCornerShape(16.dp)
                                    )
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    GlassmorphicAlbumArt(
                                        albumId = firstSong?.albumId ?: 0L,
                                        isDemo = firstSong?.isDemo ?: false,
                                        isPlaying = false,
                                        modifier = Modifier
                                            .size(110.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = albumName,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        text = "${albumSongs.size} ${if (albumSongs.size == 1) "track" else "tracks"}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Tracks list header
            item {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Tracks",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    ),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
                )
            }

            // Render Tracks using shared FluidicaSongRow
            items(artistSongs) { song ->
                val isActive = activeSong?.let {
                    when (it) {
                        is com.example.PlaybackState.Playing -> it.song.id == song.id
                        is com.example.PlaybackState.Paused -> it.song.id == song.id
                        else -> false
                    }
                } ?: false
                val isPlaying = activeSong is com.example.PlaybackState.Playing && isActive

                FluidicaSongRow(
                    song = song,
                    isActive = isActive,
                    isPlaying = isPlaying,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.playSong(song, artistSongs)
                    },
                    onFavoriteClick = {
                        viewModel.toggleFavorite(song.id)
                    },
                    onMoreClick = {
                        onMoreClick(song)
                    }
                )
            }
        }

        // Floating Back Button with StatusBarsPadding to prevent any overlap
        IconButton(
            onClick = onBackClick,
            modifier = Modifier
                .statusBarsPadding()
                .padding(16.dp)
                .size(44.dp)
                .background(
                    if (isDark) Color.White.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    shape = CircleShape
                )
                .border(
                    1.dp,
                    if (isDark) Color.White.copy(alpha = 0.15f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                    shape = CircleShape
                )
                .align(Alignment.TopStart)
        ) {
            Icon(
                imageVector = Icons.Default.ArrowBack,
                contentDescription = "Back",
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

private val beautifulVibrantColors = listOf(
    Color(0xFF8E2DE2), // Purple/Violet
    Color(0xFF4A00E0), 
    Color(0xFF00C6FF), // Cyan/Blue
    Color(0xFF0072FF),
    Color(0xFFF12711), // Red/Orange
    Color(0xFFF5AF19),
    Color(0xFF11998E), // Green/Teal
    Color(0xFF38EF7D),
    Color(0xFFFF416C), // Pink/Crimson
    Color(0xFFFF4B2B),
    Color(0xFFE91E63), // Rose
    Color(0xFF9C27B0), // Grape
    Color(0xFF009688), // Teal
    Color(0xFF4CAF50), // Meadow Green
    Color(0xFF00BCD4), // Cool Teal
    Color(0xFF3F51B5)  // Royal Blue
)

private fun getArtistThemeColors(artistName: String): List<Color> {
    val cleanName = artistName.lowercase().trim()
    if (cleanName == "bensound") {
        return listOf(Color(0xFFF5AF19), Color(0xFFFF5722), Color(0xFFE91E63))
    }
    if (cleanName == "creative minds") {
        return listOf(Color(0xFF00C6FF), Color(0xFF00E676), Color(0xFF11998E))
    }
    if (cleanName == "retro beats") {
        return listOf(Color(0xFF8E2DE2), Color(0xFFFF416C), Color(0xFF9C27B0))
    }
    if (cleanName == "soundhelix collection") {
        return listOf(Color(0xFF3F51B5), Color(0xFF0072FF), Color(0xFF8E2DE2))
    }

    val hash = Math.abs(artistName.hashCode())
    val idx1 = hash % beautifulVibrantColors.size
    val idx2 = (hash + 3) % beautifulVibrantColors.size
    val idx3 = (hash + 7) % beautifulVibrantColors.size
    return listOf(
        beautifulVibrantColors[idx1],
        beautifulVibrantColors[idx2],
        beautifulVibrantColors[idx3]
    )
}

