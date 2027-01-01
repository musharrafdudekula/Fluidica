package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.GlassmorphicAlbumArt
import com.example.SongEntity
import com.example.ui.theme.isSystemInDarkTheme
import kotlinx.coroutines.launch

// Reusable Full-Screen Glassmorphic Experience Layout Component
@Composable
fun ImmersiveGlassScreen(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val solidBgColor = MaterialTheme.colorScheme.background
    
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            // Header Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.04f),
                            shape = CircleShape
                        )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                )
            }
            
            // Core screen content
            content()
        }
    }
}

// Dialog / Full Overlay for Album Detail
@Composable
fun AlbumDetailOverlay(
    album: AlbumItem,
    activeSongId: Long? = null,
    isPlaying: Boolean = false,
    onDismiss: () -> Unit,
    onPlaySong: (SongEntity) -> Unit,
    onPlayAll: () -> Unit,
    onFavoriteToggle: (Long) -> Unit = {},
    onMoreClick: (SongEntity) -> Unit = {}
) {
    ImmersiveGlassScreen(
        title = "Album Details",
        onDismiss = onDismiss
    ) {
        // Hero Album Box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                GlassmorphicAlbumArt(
                    albumId = album.albumId,
                    isDemo = album.isDemo,
                    isPlaying = false,
                    modifier = Modifier
                        .size(160.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .shadow(12.dp, RoundedCornerShape(12.dp))
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = album.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = album.artist,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(16.dp))
                
                // Play All Button
                val scope = rememberCoroutineScope()
                var isPlayAllLoading by remember { mutableStateOf(false) }

                Button(
                    onClick = {
                        if (!isPlayAllLoading) {
                            isPlayAllLoading = true
                            scope.launch {
                                kotlinx.coroutines.delay(400)
                                onPlayAll()
                                isPlayAllLoading = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(100.dp),
                    modifier = Modifier.shadow(6.dp, RoundedCornerShape(100.dp))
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
                        if (isPlayAllLoading) "LOADING..." else "PLAY ALBUM",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Tracks",
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            flingBehavior = com.example.rememberLiquidFlingBehavior()
        ) {
            items(album.songs, key = { "album_song_${it.id}" }) { song ->
                val isRowActive = activeSongId == song.id
                FluidicaSongRow(
                    song = song,
                    isActive = isRowActive,
                    isPlaying = isRowActive && isPlaying,
                    onClick = { onPlaySong(song) },
                    onFavoriteClick = { onFavoriteToggle(song.id) },
                    onMoreClick = { onMoreClick(song) },
                    horizontalPadding = 0.dp
                )
            }
        }
    }
}

// Dialog / Full Overlay for Folder Detail
@Composable
fun FolderDetailOverlay(
    folder: FolderItem,
    activeSongId: Long? = null,
    isPlaying: Boolean = false,
    onDismiss: () -> Unit,
    onPlaySong: (SongEntity) -> Unit,
    onPlayAll: () -> Unit,
    onFavoriteToggle: (Long) -> Unit = {},
    onMoreClick: (SongEntity) -> Unit = {}
) {
    ImmersiveGlassScreen(
        title = "Folder Details",
        onDismiss = onDismiss
    ) {
        // Hero Folder Box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .background(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Folder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(56.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = folder.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${folder.songs.size} ${if (folder.songs.size == 1) "song" else "songs"}" +
                        if (folder.location != folder.name) " · ${folder.location}" else "",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                
                // Play All Button
                val scope = rememberCoroutineScope()
                var isPlayAllLoading by remember { mutableStateOf(false) }

                Button(
                    onClick = {
                        if (!isPlayAllLoading) {
                            isPlayAllLoading = true
                            scope.launch {
                                kotlinx.coroutines.delay(400)
                                onPlayAll()
                                isPlayAllLoading = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(100.dp),
                    modifier = Modifier.shadow(6.dp, RoundedCornerShape(100.dp))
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
                        if (isPlayAllLoading) "LOADING..." else "PLAY ALL TRACKS",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Tracks",
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            flingBehavior = com.example.rememberLiquidFlingBehavior()
        ) {
            items(folder.songs, key = { "folder_song_${it.id}" }) { song ->
                val isRowActive = activeSongId == song.id
                FluidicaSongRow(
                    song = song,
                    isActive = isRowActive,
                    isPlaying = isRowActive && isPlaying,
                    onClick = { onPlaySong(song) },
                    onFavoriteClick = { onFavoriteToggle(song.id) },
                    onMoreClick = { onMoreClick(song) },
                    horizontalPadding = 0.dp
                )
            }
        }
    }
}

data class ArtistItem(
    val name: String,
    val songs: List<SongEntity>
)

data class AlbumItem(
    val title: String,
    val artist: String,
    val albumId: Long,
    val isDemo: Boolean,
    val songs: List<SongEntity>
)

data class FolderItem(
    val path: String,
    val songs: List<SongEntity>
) {
    /** The path as people know it, such as "Internal storage/Music". */
    val location: String
        get() = path
            .replaceFirst(Regex("^/storage/emulated/\\d+"), "Internal storage")
            .replaceFirst(Regex("^/storage/[^/]+"), "SD card")

    val name: String get() = location.substringAfterLast('/')
}

const val IMPORTED_FOLDER = "Imported songs"

/** Groups songs by the folder they are in. Songs imported from links share one group. */
fun groupSongsByFolder(songs: List<SongEntity>): List<FolderItem> =
    songs.filter { !it.isDemo && !it.filePath.isNullOrBlank() }
        .groupBy { song ->
            if (song.dataUri.startsWith("content://")) song.filePath!!.substringBeforeLast('/') else IMPORTED_FOLDER
        }
        .map { (path, folderSongs) -> FolderItem(path, folderSongs) }
        .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
