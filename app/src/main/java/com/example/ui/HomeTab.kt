package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.GlassmorphicAlbumArt
import com.example.MusicTab
import com.example.MusicViewModel
import com.example.OnlineMetadataService
import com.example.SongEntity
import com.example.SongGlassItem
import com.example.fluidicaPlaceholderPalette
import com.example.rememberLiquidFlingBehavior
import com.example.ui.theme.FluidicaFullShape
import com.example.ui.theme.FluidicaRadius
import com.example.ui.theme.FluidicaTheme
import com.example.ui.theme.artShadow
import com.example.ui.theme.glowShadow
import com.example.ui.theme.isSystemInDarkTheme
import java.util.Calendar

private enum class HomeFilter(val label: String) {
    ALL("All"),
    MUSIC("Music"),
    DOWNLOADED("Downloaded")
}

private enum class HomeShowAllSheet {
    JUMP_BACK_IN,
    TOP_ARTISTS,
    RECENTLY_PLAYED
}

private data class QuickPlaylistTile(
    val title: String,
    val songs: List<SongEntity>,
    val icon: ImageVector,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeTab(
    viewModel: MusicViewModel,
    songs: List<SongEntity>,
    favoriteSongs: List<SongEntity>,
    activeSong: SongEntity?,
    isPlaybackPlaying: Boolean = false,
    onMoreClick: (SongEntity) -> Unit,
    onScanClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val recentlyPlayed by viewModel.recentlyPlayedSongs.collectAsStateWithLifecycle()
    val customPlaylists by viewModel.customPlaylists.collectAsStateWithLifecycle()
    val hasUnreadNotifications by viewModel.hasUnreadNotifications.collectAsStateWithLifecycle()

    var selectedFilter by rememberSaveable { mutableStateOf(HomeFilter.ALL) }
    var activeShowAllSheet by remember { mutableStateOf<HomeShowAllSheet?>(null) }

    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    val downloadedSongs = remember(songs) {
        songs.filter {
            it.filePath?.contains("downloads", ignoreCase = true) == true ||
                it.album.equals("Downloads", ignoreCase = true)
        }
    }

    val musicOnlySongs = remember(songs) {
        val local = songs.filter {
            it.filePath?.contains("downloads", ignoreCase = true) != true &&
                !it.album.equals("Downloads", ignoreCase = true)
        }
        local.ifEmpty { songs }
    }

    val filteredSongs = remember(selectedFilter, songs, musicOnlySongs, downloadedSongs) {
        when (selectedFilter) {
            HomeFilter.ALL -> songs
            HomeFilter.MUSIC -> musicOnlySongs
            HomeFilter.DOWNLOADED -> downloadedSongs
        }
    }

    val filteredRecent = remember(selectedFilter, recentlyPlayed, filteredSongs) {
        when (selectedFilter) {
            HomeFilter.ALL -> recentlyPlayed.ifEmpty { filteredSongs }
            HomeFilter.MUSIC -> recentlyPlayed.filter { it in filteredSongs }.ifEmpty { filteredSongs }
            HomeFilter.DOWNLOADED -> recentlyPlayed.filter { it in filteredSongs }.ifEmpty { filteredSongs }
        }
    }

    val jumpBackInSongs = remember(filteredRecent, filteredSongs) {
        (filteredRecent + filteredSongs).distinctBy { it.id }.take(12)
    }

    val topArtists = remember(filteredSongs) {
        filteredSongs
            .groupBy { it.artist }
            .map { (name, artistSongs) -> ArtistItem(name = name, songs = artistSongs) }
            .sortedByDescending { it.songs.size }
    }

    val quickTiles = remember(songs, favoriteSongs, recentlyPlayed, downloadedSongs, customPlaylists, selectedFilter) {
        val allTiles = mutableListOf<QuickPlaylistTile>()

        allTiles += QuickPlaylistTile(
            title = "Liked Songs",
            songs = favoriteSongs,
            icon = Icons.Default.Favorite,
            onClick = {
                val list = favoriteSongs.ifEmpty { songs }
                list.firstOrNull()?.let { viewModel.playSong(it, list, "PLAYING FROM LIKED SONGS") }
            }
        )

        allTiles += QuickPlaylistTile(
            title = "Recently Played",
            songs = recentlyPlayed,
            icon = Icons.Default.History,
            onClick = {
                val list = recentlyPlayed.ifEmpty { songs }
                list.firstOrNull()?.let { viewModel.playSong(it, list, "RECENTLY PLAYED") }
            }
        )

        if (selectedFilter == HomeFilter.DOWNLOADED || downloadedSongs.isNotEmpty()) {
            allTiles += QuickPlaylistTile(
                title = "Downloaded",
                songs = downloadedSongs,
                icon = Icons.Default.CloudDownload,
                onClick = {
                    if (downloadedSongs.isNotEmpty()) {
                        viewModel.playSong(downloadedSongs.first(), downloadedSongs, "PLAYING FROM DOWNLOADS")
                    } else {
                        viewModel.selectTab(MusicTab.DOWNLOADER)
                    }
                }
            )
        }

        allTiles += QuickPlaylistTile(
            title = "All Music",
            songs = songs,
            icon = Icons.Default.LibraryMusic,
            onClick = {
                if (songs.isNotEmpty()) {
                    viewModel.playSong(songs.first(), songs, "PLAYING FROM LIBRARY")
                } else {
                    onScanClick()
                }
            }
        )

        customPlaylists.forEach { (playlistName, ids) ->
            val playlistSongs = ids.mapNotNull { id -> songs.find { it.id == id } }
            allTiles += QuickPlaylistTile(
                title = playlistName,
                songs = playlistSongs,
                icon = Icons.Default.QueueMusic,
                onClick = {
                    if (playlistSongs.isNotEmpty()) {
                        viewModel.playSong(playlistSongs.first(), playlistSongs, "PLAYING FROM $playlistName")
                    }
                }
            )
        }

        if (allTiles.size < 6) {
            songs.groupBy { it.album }
                .entries
                .filter { it.key.isNotBlank() && it.key != "Downloads" }
                .take(6 - allTiles.size)
                .forEach { (albumName, albumSongs) ->
                    allTiles += QuickPlaylistTile(
                        title = albumName,
                        songs = albumSongs,
                        icon = Icons.Default.MusicNote,
                        onClick = {
                            albumSongs.firstOrNull()?.let {
                                viewModel.playSong(it, albumSongs, "PLAYING FROM $albumName")
                            }
                        }
                    )
                }
        }

        val filteredByChip = when (selectedFilter) {
            HomeFilter.DOWNLOADED -> allTiles.filter { it.title == "Downloaded" || it.songs.any { s -> s in downloadedSongs } }
            else -> allTiles
        }
        filteredByChip.take(6)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        flingBehavior = rememberLiquidFlingBehavior()
    ) {
        // 1. Header: Time-based greeting left; Notifications bell (primary dot badge) & Settings gear right
        item(key = "home_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_greeting_text")
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { viewModel.selectTab(MusicTab.NOTIFICATIONS) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("notifications_header_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = "Notifications",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(24.dp)
                            )
                            if (hasUnreadNotifications) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 1.dp, y = (-1).dp)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                        .testTag("notifications_unread_dot")
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = { viewModel.selectTab(MusicTab.SETTINGS) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("settings_header_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Settings",
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }

        // 2. Filter Chip Row: All, Music, Downloaded
        item(key = "home_filter_chips") {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(HomeFilter.entries) { filter ->
                    val isSelected = selectedFilter == filter
                    Box(
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 40.dp)
                            .clip(FluidicaFullShape)
                            .background(
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.secondary
                                },
                                shape = FluidicaFullShape
                            )
                            .clickable {
                                selectedFilter = filter
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("home_filter_${filter.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // 3. 2-column grid of quick-access playlist tiles
        if (quickTiles.isNotEmpty()) {
            item(key = "home_quick_grid") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickTiles.chunked(2).forEachIndexed { rowIndex, rowTiles ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowTiles.forEachIndexed { colIndex, tile ->
                                QuickPlaylistTileCard(
                                    tile = tile,
                                    tileIndex = rowIndex * 2 + colIndex,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowTiles.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // 4. Instant Mix Promo Card (non-AI, matching Fluidica gradient promo card layout)
        item(key = "home_instant_mix_card") {
            InstantMixCard(
                hasSongs = filteredSongs.isNotEmpty(),
                onPlayMixClick = {
                    if (filteredSongs.isNotEmpty()) {
                        val shuffled = filteredSongs.shuffled()
                        viewModel.playSong(shuffled.first(), shuffled, "INSTANT MIX")
                    } else {
                        onScanClick()
                    }
                }
            )
        }

        // Empty state for Downloaded filter if no downloaded songs yet
        if (selectedFilter == HomeFilter.DOWNLOADED && downloadedSongs.isEmpty()) {
            item(key = "home_downloaded_empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                        .artShadow(shape = RoundedCornerShape(FluidicaRadius.Base))
                        .clip(RoundedCornerShape(FluidicaRadius.Base))
                        .background(FluidicaTheme.colors.card)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outline,
                            RoundedCornerShape(FluidicaRadius.Base)
                        )
                        .padding(20.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDownload,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "No downloaded tracks yet",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Text(
                            text = "Use the Link Downloader to save songs for offline listening.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = { viewModel.selectTab(MusicTab.DOWNLOADER) },
                            shape = FluidicaFullShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.glowShadow(shape = FluidicaFullShape)
                        ) {
                            Text("Open Downloader", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 5. "Jump back in" horizontal shelf
        if (jumpBackInSongs.isNotEmpty()) {
            item(key = "home_jump_back_in_header") {
                HomeSectionHeader(
                    title = "Jump back in",
                    onShowAllClick = { activeShowAllSheet = HomeShowAllSheet.JUMP_BACK_IN }
                )
            }
            item(key = "home_jump_back_in_row") {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(jumpBackInSongs, key = { "jump_${it.id}" }) { song ->
                        JumpBackInCard(
                            song = song,
                            isActive = activeSong?.id == song.id,
                            onPlayClick = {
                                viewModel.playSong(song, jumpBackInSongs, "JUMP BACK IN")
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        // 6. "Your top artists" horizontal circular shelf (Deezer artist images)
        if (topArtists.isNotEmpty()) {
            item(key = "home_top_artists_header") {
                HomeSectionHeader(
                    title = "Your top artists",
                    onShowAllClick = { activeShowAllSheet = HomeShowAllSheet.TOP_ARTISTS }
                )
            }
            item(key = "home_top_artists_row") {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(topArtists.take(12), key = { "artist_${it.name}" }) { artist ->
                        TopArtistCircleTile(
                            artist = artist,
                            onClick = { viewModel.selectArtistForDetail(artist.name) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        // 7. Vertical "Recently played" list using shared song row (SongGlassItem)
        if (filteredRecent.isNotEmpty()) {
            item(key = "home_recently_played_header") {
                HomeSectionHeader(
                    title = "Recently played",
                    onShowAllClick = { activeShowAllSheet = HomeShowAllSheet.RECENTLY_PLAYED }
                )
            }
            items(
                items = filteredRecent.take(8),
                key = { "recent_${it.id}" }
            ) { song ->
                val isRowActive = activeSong?.id == song.id
                SongGlassItem(
                    song = song,
                    isActive = isRowActive,
                    isPlaying = isRowActive && isPlaybackPlaying,
                    onClick = {
                        viewModel.playSong(song, filteredRecent, "RECENTLY PLAYED")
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
    }

    // "Show all" Bottom Sheet for Jump back in / Your top artists / Recently played
    activeShowAllSheet?.let { sheetType ->
        ModalBottomSheet(
            onDismissRequest = { activeShowAllSheet = null },
            containerColor = FluidicaTheme.colors.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            val sheetTitle = when (sheetType) {
                HomeShowAllSheet.JUMP_BACK_IN -> "Jump back in"
                HomeShowAllSheet.TOP_ARTISTS -> "Your top artists"
                HomeShowAllSheet.RECENTLY_PLAYED -> "Recently played"
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = sheetTitle,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    TextButton(onClick = {
                        activeShowAllSheet = null
                        viewModel.selectTab(MusicTab.LIBRARY)
                    }) {
                        Text(
                            text = "Open Library",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    when (sheetType) {
                        HomeShowAllSheet.JUMP_BACK_IN -> {
                            items(filteredSongs, key = { "sheet_jump_${it.id}" }) { song ->
                                val isRowActive = activeSong?.id == song.id
                                SongGlassItem(
                                    song = song,
                                    isActive = isRowActive,
                                    isPlaying = isRowActive && isPlaybackPlaying,
                                    onClick = {
                                        activeShowAllSheet = null
                                        viewModel.playSong(song, filteredSongs, "JUMP BACK IN")
                                    },
                                    onFavoriteClick = { viewModel.toggleFavorite(song.id) },
                                    onMoreClick = { onMoreClick(song) }
                                )
                            }
                        }
                        HomeShowAllSheet.RECENTLY_PLAYED -> {
                            items(filteredRecent, key = { "sheet_recent_${it.id}" }) { song ->
                                val isRowActive = activeSong?.id == song.id
                                SongGlassItem(
                                    song = song,
                                    isActive = isRowActive,
                                    isPlaying = isRowActive && isPlaybackPlaying,
                                    onClick = {
                                        activeShowAllSheet = null
                                        viewModel.playSong(song, filteredRecent, "RECENTLY PLAYED")
                                    },
                                    onFavoriteClick = { viewModel.toggleFavorite(song.id) },
                                    onMoreClick = { onMoreClick(song) }
                                )
                            }
                        }
                        HomeShowAllSheet.TOP_ARTISTS -> {
                            items(topArtists, key = { "sheet_artist_${it.name}" }) { artist ->
                                TopArtistSheetRow(
                                    artist = artist,
                                    onClick = {
                                        activeShowAllSheet = null
                                        viewModel.selectArtistForDetail(artist.name)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickPlaylistTileCard(
    tile: QuickPlaylistTile,
    tileIndex: Int,
    modifier: Modifier = Modifier
) {
    val tileShape = RoundedCornerShape(10.dp)
    val leadSong = tile.songs.firstOrNull()
    val seedAlbumId = leadSong?.albumId?.takeIf { it > 0L } ?: (tileIndex.toLong() + 1L)

    Row(
        modifier = modifier
            .height(54.dp)
            .clip(tileShape)
            .background(MaterialTheme.colorScheme.secondary)
            .clickable(onClick = tile.onClick)
            .testTag("home_quick_tile_${tile.title.lowercase().replace(" ", "_")}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadSong != null) {
            GlassmorphicAlbumArt(
                albumId = seedAlbumId,
                isDemo = leadSong.isDemo,
                isPlaying = false,
                cornerRadius = 0.dp,
                modifier = Modifier
                    .size(54.dp)
                    .clip(
                        RoundedCornerShape(
                            topStart = 10.dp,
                            bottomStart = 10.dp
                        )
                    )
            )
        } else {
            val (orbBright, orbMid, orbDark) = remember(tileIndex) {
                fluidicaPlaceholderPalette(tileIndex.toLong() + 1L)
            }
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .drawBehind {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(orbBright, orbMid, orbDark),
                                center = Offset(size.width * 0.28f, size.height * 0.25f),
                                radius = size.maxDimension * 1.15f
                            )
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tile.icon,
                    contentDescription = tile.title,
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = tile.title,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp)
        )
    }
}

@Composable
private fun InstantMixCard(
    hasSongs: Boolean,
    onPlayMixClick: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val cardShape = RoundedCornerShape(FluidicaRadius.Base)
    val startGradient = MaterialTheme.colorScheme.primary
        .copy(alpha = if (isDark) 0.20f else 0.14f)
        .compositeOver(FluidicaTheme.colors.card)
    val endGradient = FluidicaTheme.colors.card

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .artShadow(shape = cardShape)
            .clip(cardShape)
            .background(
                brush = Brush.horizontalGradient(
                    colors = listOf(startGradient, endGradient)
                ),
                shape = cardShape
            )
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.28f else 0.22f),
                shape = cardShape
            )
            .clickable(onClick = onPlayMixClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("home_instant_mix_card"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Shuffle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "INSTANT MIX",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                )
            }
            Text(
                text = if (hasSongs) "Shuffle your library. Press play." else "Add music to start listening.",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
            Text(
                text = if (hasSongs) "A fresh mix from your local tracks" else "Scan device storage for songs",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Button(
            onClick = onPlayMixClick,
            shape = FluidicaFullShape,
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .sizeIn(minWidth = 48.dp, minHeight = 42.dp)
                .glowShadow(shape = FluidicaFullShape)
                .testTag("home_instant_mix_button")
        ) {
            Text(
                text = if (hasSongs) "Shuffle" else "Scan",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
private fun HomeSectionHeader(
    title: String,
    onShowAllClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        )

        TextButton(
            onClick = onShowAllClick,
            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
        ) {
            Text(
                text = "Show all",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

@Composable
private fun JumpBackInCard(
    song: SongEntity,
    isActive: Boolean,
    onPlayClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val cardShape = RoundedCornerShape(FluidicaRadius.Base)

    Column(
        modifier = Modifier
            .width(142.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onPlayClick
            )
            .scale(if (isPressed) 0.97f else 1f)
    ) {
        Box(
            modifier = Modifier
                .size(142.dp)
                .artShadow(shape = cardShape)
                .clip(cardShape)
                .then(
                    if (isActive) {
                        Modifier.border(
                            width = 1.5.dp,
                            color = MaterialTheme.colorScheme.primary,
                            shape = cardShape
                        )
                    } else {
                        Modifier
                    }
                )
        ) {
            GlassmorphicAlbumArt(
                albumId = song.albumId.takeIf { it > 0L } ?: song.id,
                isDemo = song.isDemo,
                isPlaying = isActive,
                cornerRadius = FluidicaRadius.Base,
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = song.title,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Text(
            text = song.artist,
            style = MaterialTheme.typography.bodySmall.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TopArtistCircleTile(
    artist: ArtistItem,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    var artistImageUrl by remember(artist.name) { mutableStateOf<String?>(null) }
    val (orbBright, orbMid, orbDark) = remember(artist.name) {
        fluidicaPlaceholderPalette(artist.name.hashCode().toLong())
    }

    LaunchedEffect(artist.name) {
        artistImageUrl = OnlineMetadataService.fetchArtistImageUrl(context, artist.name)
    }

    Column(
        modifier = Modifier
            .width(102.dp)
            .clip(RoundedCornerShape(FluidicaRadius.Base))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .artShadow(shape = CircleShape)
                .clip(CircleShape)
                .drawBehind {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(orbBright, orbMid, orbDark),
                            center = Offset(size.width * 0.28f, size.height * 0.25f),
                            radius = size.maxDimension * 1.15f
                        )
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            if (!artistImageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = artistImageUrl,
                    contentDescription = artist.name,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = artist.name,
                    tint = Color.White.copy(alpha = 0.86f),
                    modifier = Modifier.size(38.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = artist.name,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )

        Text(
            text = "Artist",
            style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun TopArtistSheetRow(
    artist: ArtistItem,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    var artistImageUrl by remember(artist.name) { mutableStateOf<String?>(null) }

    LaunchedEffect(artist.name) {
        artistImageUrl = OnlineMetadataService.fetchArtistImageUrl(context, artist.name)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondary),
            contentAlignment = Alignment.Center
        ) {
            if (!artistImageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = artistImageUrl,
                    contentDescription = artist.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = artist.name,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = artist.name,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${artist.songs.size} ${if (artist.songs.size == 1) "track" else "tracks"}",
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}
