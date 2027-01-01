package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.example.DownloadState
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
import com.example.ui.theme.glowShadow
import java.util.Locale

private enum class LibraryFilter(val label: String) {
    PLAYLISTS("Playlists"),
    SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    FOLDERS("Folders"),
    DOWNLOADED("Downloaded")
}

private data class LibraryPlaylistEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val typeLabel: String,
    val songs: List<SongEntity>,
    val isPinnedLikes: Boolean = false,
    val isCustomPlaylist: Boolean = false,
    val leadingIcon: ImageVector = Icons.AutoMirrored.Filled.QueueMusic
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryTab(
    viewModel: MusicViewModel,
    songs: List<SongEntity>,
    favoriteSongs: List<SongEntity>,
    activeSong: SongEntity?,
    isPlaybackPlaying: Boolean = false,
    onAlbumSelected: (AlbumItem) -> Unit,
    onFolderSelected: (FolderItem) -> Unit,
    onSortClick: () -> Unit,
    onMoreClick: (SongEntity) -> Unit,
    onScanClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val customPlaylists by viewModel.customPlaylists.collectAsStateWithLifecycle()
    val downloadQueue by viewModel.downloadQueue.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()

    var selectedFilter by rememberSaveable { mutableStateOf(LibraryFilter.PLAYLISTS) }
    var showPlusMenuSheet by remember { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var selectedPlaylistForSheet by remember { mutableStateOf<LibraryPlaylistEntry?>(null) }
    var showAddTracksToPlaylistDialog by remember { mutableStateOf(false) }
    var playlistToRename by remember { mutableStateOf<String?>(null) }
    var playlistToDelete by remember { mutableStateOf<String?>(null) }

    val downloadedSongs = remember(songs) {
        songs.filter {
            it.filePath?.contains("downloads", ignoreCase = true) == true ||
                it.album.equals("Downloads", ignoreCase = true)
        }
    }

    val recentlyAddedSongs = remember(songs) {
        songs.sortedByDescending { it.id }.take(50)
    }

    val activeDownloads = remember(downloadQueue) {
        downloadQueue.filter { it.state !is DownloadState.Success }
    }

    val artists = remember(songs) {
        songs.groupBy { it.artist }
            .map { (name, artistSongs) -> ArtistItem(name = name, songs = artistSongs) }
            .sortedBy { it.name.lowercase(Locale.getDefault()) }
    }

    val folders = remember(songs) { groupSongsByFolder(songs) }

    val albums = remember(songs) {
        songs.groupBy { it.album }
            .map { (title, albumSongs) ->
                val firstSong = albumSongs.firstOrNull()
                AlbumItem(
                    title = title,
                    artist = firstSong?.artist ?: "Unknown Artist",
                    albumId = firstSong?.albumId ?: 0L,
                    isDemo = firstSong?.isDemo ?: false,
                    songs = albumSongs
                )
            }
            .sortedBy { it.title.lowercase(Locale.getDefault()) }
    }

    val playlistEntries = remember(songs, favoriteSongs, downloadedSongs, recentlyAddedSongs, customPlaylists) {
        val entries = mutableListOf<LibraryPlaylistEntry>()

        entries += LibraryPlaylistEntry(
            id = "pinned_liked_songs",
            title = "Liked Songs",
            subtitle = "${favoriteSongs.size} ${if (favoriteSongs.size == 1) "song" else "songs"}",
            typeLabel = "Playlist",
            songs = favoriteSongs,
            isPinnedLikes = true,
            leadingIcon = Icons.Default.Favorite
        )

        entries += LibraryPlaylistEntry(
            id = "pinned_all_songs",
            title = "All Music",
            subtitle = "Playlist · ${songs.size} ${if (songs.size == 1) "song" else "songs"}",
            typeLabel = "Playlist",
            songs = songs,
            leadingIcon = Icons.Default.LibraryMusic
        )

        if (downloadedSongs.isNotEmpty()) {
            entries += LibraryPlaylistEntry(
                id = "pinned_downloads",
                title = "Downloaded",
                subtitle = "Offline · ${downloadedSongs.size} ${if (downloadedSongs.size == 1) "song" else "songs"}",
                typeLabel = "Offline",
                songs = downloadedSongs,
                leadingIcon = Icons.Default.CloudDownload
            )
        }

        if (recentlyAddedSongs.isNotEmpty()) {
            entries += LibraryPlaylistEntry(
                id = "pinned_recently_added",
                title = "Recently Added",
                subtitle = "Auto · ${recentlyAddedSongs.size} ${if (recentlyAddedSongs.size == 1) "song" else "songs"}",
                typeLabel = "Auto",
                songs = recentlyAddedSongs,
                leadingIcon = Icons.Default.History
            )
        }

        customPlaylists.entries
            .sortedBy { it.key.lowercase(Locale.getDefault()) }
            .forEach { (playlistName, songIds) ->
                val playlistSongs = songIds.mapNotNull { id -> songs.find { it.id == id } }
                entries += LibraryPlaylistEntry(
                    id = "custom_$playlistName",
                    title = playlistName,
                    subtitle = "Playlist · ${playlistSongs.size} ${if (playlistSongs.size == 1) "song" else "songs"}",
                    typeLabel = "Playlist",
                    songs = playlistSongs,
                    isCustomPlaylist = true,
                    leadingIcon = Icons.AutoMirrored.Filled.QueueMusic
                )
            }

        entries
    }

    // Keep open playlist sheet synchronized if tracks are added/removed or favorites toggled
    val activeSheetPlaylist = remember(selectedPlaylistForSheet, playlistEntries) {
        selectedPlaylistForSheet?.let { current ->
            playlistEntries.find { it.id == current.id } ?: current
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        flingBehavior = rememberLiquidFlingBehavior()
    ) {
        // 1. Title left; Download, Add and Settings right
        item(key = "library_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Your Library",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("library_header_title")
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { viewModel.selectTab(MusicTab.DOWNLOADER) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("library_downloader_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = "Link downloader",
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    IconButton(
                        onClick = { showPlusMenuSheet = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("library_add_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "New playlist or import",
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    SettingsHeaderButton(onClick = { viewModel.selectTab(MusicTab.SETTINGS) })
                }
            }
        }

        // 2. Filter Chip Row: Playlists, Songs, Albums, Artists, Downloaded
        item(key = "library_filter_chips") {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(LibraryFilter.entries) { filter ->
                    val isSelected = selectedFilter == filter
                    Box(
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 38.dp)
                            .clip(FluidicaFullShape)
                            .background(
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.secondary
                                },
                                shape = FluidicaFullShape
                            )
                            .clickable { selectedFilter = filter }
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                            .testTag("library_filter_${filter.name.lowercase(Locale.getDefault())}"),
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
            Spacer(modifier = Modifier.height(6.dp))
        }

        // 3. Vertical list switching contents by selectedFilter
        when (selectedFilter) {
            LibraryFilter.PLAYLISTS -> {
                itemsIndexed(
                    items = playlistEntries,
                    key = { _, item -> item.id }
                ) { index, entry ->
                    LibraryPlaylistRow(
                        entry = entry,
                        colorSeedIndex = index,
                        onClick = { selectedPlaylistForSheet = entry }
                    )
                }
            }

            LibraryFilter.SONGS -> {
                if (songs.isEmpty()) {
                    item(key = "library_songs_empty") {
                        LibraryEmptyStateCard(
                            icon = Icons.Default.MusicNote,
                            title = "No tracks yet",
                            subtitle = "Scan your phone's storage or paste an audio link to start listening.",
                            actionLabel = "Scan Audio",
                            onActionClick = onScanClick
                        )
                    }
                } else {
                    item(key = "library_songs_sort") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${songs.size} ${if (songs.size == 1) "song" else "songs"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = onSortClick,
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .testTag("library_sort_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Sort,
                                    contentDescription = "Sort by",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(sortOrder.label, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    items(
                        items = songs,
                        key = { "lib_song_${it.id}" }
                    ) { song ->
                        val isRowActive = activeSong?.id == song.id
                        SongGlassItem(
                            song = song,
                            isActive = isRowActive,
                            isPlaying = isRowActive && isPlaybackPlaying,
                            onClick = {
                                viewModel.playSong(song, songs, "PLAYING FROM LIBRARY")
                            },
                            onFavoriteClick = { viewModel.toggleFavorite(song.id) },
                            onMoreClick = { onMoreClick(song) }
                        )
                    }
                }
            }

            LibraryFilter.ARTISTS -> {
                if (artists.isEmpty()) {
                    item(key = "library_artists_empty") {
                        LibraryEmptyStateCard(
                            icon = Icons.Default.Person,
                            title = "No artists yet",
                            subtitle = "Scan local music or import a track to see your artists here.",
                            actionLabel = "Scan Audio",
                            onActionClick = onScanClick
                        )
                    }
                } else {
                    items(
                        items = artists,
                        key = { "lib_artist_${it.name}" }
                    ) { artist ->
                        LibraryArtistRow(
                            artist = artist,
                            onClick = { viewModel.selectArtistForDetail(artist.name) }
                        )
                    }
                }
            }

            LibraryFilter.FOLDERS -> {
                if (folders.isEmpty()) {
                    item(key = "library_folders_empty") {
                        LibraryEmptyStateCard(
                            icon = Icons.Default.Folder,
                            title = "No folders yet",
                            subtitle = "Scan your phone to see your music by folder.",
                            actionLabel = "Scan Audio",
                            onActionClick = onScanClick
                        )
                    }
                } else {
                    items(
                        items = folders,
                        key = { "lib_folder_${it.path}" }
                    ) { folder ->
                        LibraryFolderRow(folder = folder, onClick = { onFolderSelected(folder) })
                    }
                }
            }

            LibraryFilter.ALBUMS -> {
                if (albums.isEmpty()) {
                    item(key = "library_albums_empty") {
                        LibraryEmptyStateCard(
                            icon = Icons.Default.Album,
                            title = "No albums yet",
                            subtitle = "Scan local music or import tracks to organize albums here.",
                            actionLabel = "Scan Audio",
                            onActionClick = onScanClick
                        )
                    }
                } else {
                    itemsIndexed(
                        items = albums,
                        key = { _, it -> "lib_album_${it.title}_${it.artist}" }
                    ) { index, album ->
                        LibraryAlbumRow(
                            album = album,
                            colorSeedIndex = index,
                            onClick = { onAlbumSelected(album) }
                        )
                    }
                }
            }

            LibraryFilter.DOWNLOADED -> {
                if (activeDownloads.isNotEmpty()) {
                    items(
                        items = activeDownloads,
                        key = { "lib_active_dl_${it.id}" }
                    ) { task ->
                        LibraryDownloadTaskRow(
                            title = task.title,
                            statusText = task.statusText,
                            progress = task.progress,
                            onClick = { viewModel.selectTab(MusicTab.DOWNLOADER) }
                        )
                    }
                }

                if (downloadedSongs.isEmpty() && activeDownloads.isEmpty()) {
                    item(key = "library_downloaded_empty") {
                        LibraryEmptyStateCard(
                            icon = Icons.Default.CloudDownload,
                            title = "No downloaded tracks yet",
                            subtitle = "Import audio directly from a link to keep tracks available offline.",
                            actionLabel = "Import from Link",
                            onActionClick = { viewModel.selectTab(MusicTab.DOWNLOADER) }
                        )
                    }
                } else {
                    items(
                        items = downloadedSongs,
                        key = { "lib_downloaded_${it.id}" }
                    ) { song ->
                        val isRowActive = activeSong?.id == song.id
                        SongGlassItem(
                            song = song,
                            isActive = isRowActive,
                            isPlaying = isRowActive && isPlaybackPlaying,
                            onClick = {
                                viewModel.playSong(song, downloadedSongs, "PLAYING FROM DOWNLOADS")
                            },
                            onFavoriteClick = { viewModel.toggleFavorite(song.id) },
                            onMoreClick = { onMoreClick(song) }
                        )
                    }
                }
            }
        }
    }

    // "+" Button Action Sheet (New Playlist / Import / Scan)
    if (showPlusMenuSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPlusMenuSheet = false },
            containerColor = FluidicaTheme.colors.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Add to Your Library",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                LibraryPlusActionRow(
                    icon = Icons.Default.PlaylistAdd,
                    title = "Create Playlist",
                    subtitle = "Build a custom mix from tracks in your library",
                    onClick = {
                        showPlusMenuSheet = false
                        showCreatePlaylistDialog = true
                    },
                    testTag = "library_plus_create_playlist"
                )

                LibraryPlusActionRow(
                    icon = Icons.Default.Link,
                    title = "Import Audio from Link",
                    subtitle = "Paste a direct track or media URL into the downloader",
                    onClick = {
                        showPlusMenuSheet = false
                        viewModel.selectTab(MusicTab.DOWNLOADER)
                    },
                    testTag = "library_plus_import_link"
                )

                LibraryPlusActionRow(
                    icon = Icons.Default.LibraryMusic,
                    title = "Scan Local Audio",
                    subtitle = "Refresh device storage for newly added songs",
                    onClick = {
                        showPlusMenuSheet = false
                        onScanClick()
                    },
                    testTag = "library_plus_scan_audio"
                )

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    // Create Playlist Dialog
    if (showCreatePlaylistDialog) {
        AlertDialog(
            onDismissRequest = {
                showCreatePlaylistDialog = false
                newPlaylistName = ""
            },
            title = {
                Text(
                    text = "New Playlist",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    label = { Text("Playlist name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_playlist_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = newPlaylistName.trim()
                        if (trimmed.isNotEmpty()) {
                            viewModel.createPlaylist(trimmed)
                            selectedFilter = LibraryFilter.PLAYLISTS
                        }
                        showCreatePlaylistDialog = false
                        newPlaylistName = ""
                    },
                    shape = FluidicaFullShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("create_playlist_confirm_button")
                ) {
                    Text("Create", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCreatePlaylistDialog = false
                        newPlaylistName = ""
                    }
                ) {
                    Text("Cancel")
                }
            },
            shape = RoundedCornerShape(FluidicaRadius.Base)
        )
    }

    // Playlist Detail Modal Sheet
    activeSheetPlaylist?.let { playlist ->
        ModalBottomSheet(
            onDismissRequest = { selectedPlaylistForSheet = null },
            containerColor = FluidicaTheme.colors.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = playlist.title,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = playlist.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (playlist.isCustomPlaylist) {
                            OutlinedButton(
                                onClick = { showAddTracksToPlaylistDialog = true },
                                shape = FluidicaFullShape,
                                modifier = Modifier.sizeIn(minHeight = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add songs",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add", fontWeight = FontWeight.SemiBold)
                            }
                        }

                        if (playlist.songs.isNotEmpty()) {
                            Button(
                                onClick = {
                                    viewModel.playSong(
                                        playlist.songs.first(),
                                        playlist.songs,
                                        "PLAYING ${playlist.title.uppercase(Locale.getDefault())}"
                                    )
                                    selectedPlaylistForSheet = null
                                },
                                shape = FluidicaFullShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .sizeIn(minHeight = 48.dp)
                                    .glowShadow(shape = FluidicaFullShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Play", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (playlist.isCustomPlaylist) {
                    Row(modifier = Modifier.padding(horizontal = 4.dp)) {
                        TextButton(
                            onClick = { playlistToRename = playlist.title },
                            modifier = Modifier.testTag("playlist_rename_button")
                        ) {
                            Text("Rename")
                        }
                        TextButton(
                            onClick = { playlistToDelete = playlist.title },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier.testTag("playlist_delete_button")
                        ) {
                            Text("Delete")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                if (playlist.songs.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (playlist.isPinnedLikes) {
                                "Tap the heart on any song to save it to Liked Songs."
                            } else {
                                "No tracks in this playlist yet."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) {
                        items(playlist.songs, key = { "pl_${playlist.id}_${it.id}" }) { song ->
                            val isRowActive = activeSong?.id == song.id
                            SongGlassItem(
                                song = song,
                                isActive = isRowActive,
                                isPlaying = isRowActive && isPlaybackPlaying,
                                onClick = {
                                    viewModel.playSong(
                                        song,
                                        playlist.songs,
                                        "PLAYING ${playlist.title.uppercase(Locale.getDefault())}"
                                    )
                                },
                                onFavoriteClick = { viewModel.toggleFavorite(song.id) },
                                onMoreClick = { onMoreClick(song) }
                            )
                        }
                    }
                }
            }
        }
    }

    playlistToRename?.let { oldName ->
        var name by remember(oldName) { mutableStateOf(oldName) }
        var nameTaken by remember(oldName) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { playlistToRename = null },
            title = {
                Text(
                    text = "Rename Playlist",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameTaken = false
                    },
                    label = { Text("Playlist name") },
                    singleLine = true,
                    isError = nameTaken,
                    supportingText = if (nameTaken) {
                        { Text("You already have a playlist with this name.") }
                    } else {
                        null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rename_playlist_name_input")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (viewModel.renamePlaylist(oldName, name)) {
                            val newName = name.trim()
                            selectedPlaylistForSheet = selectedPlaylistForSheet?.copy(
                                id = "custom_$newName",
                                title = newName
                            )
                            playlistToRename = null
                        } else {
                            nameTaken = true
                        }
                    },
                    enabled = name.isNotBlank()
                ) {
                    Text("Rename", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { playlistToRename = null }) {
                    Text("Cancel")
                }
            },
            shape = RoundedCornerShape(FluidicaRadius.Base)
        )
    }

    playlistToDelete?.let { name ->
        AlertDialog(
            onDismissRequest = { playlistToDelete = null },
            title = {
                Text(
                    text = "Delete \"$name\"?",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = { Text("The songs stay in your library.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        playlistToDelete = null
                        selectedPlaylistForSheet = null
                        viewModel.deletePlaylist(name)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { playlistToDelete = null }) {
                    Text("Cancel")
                }
            },
            shape = RoundedCornerShape(FluidicaRadius.Base)
        )
    }

    // Add / Remove Songs picker dialog for a custom playlist
    if (showAddTracksToPlaylistDialog && activeSheetPlaylist?.isCustomPlaylist == true) {
        val playlistName = activeSheetPlaylist.title
        val currentIds = customPlaylists[playlistName]?.toSet() ?: emptySet()

        AlertDialog(
            onDismissRequest = { showAddTracksToPlaylistDialog = false },
            title = {
                Text(
                    text = "Manage \"$playlistName\"",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(songs, key = { "pick_${it.id}" }) { song ->
                        val isInPlaylist = song.id in currentIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(FluidicaRadius.Base))
                                .background(
                                    if (isInPlaylist) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.secondary
                                    }
                                )
                                .clickable {
                                    if (isInPlaylist) {
                                        viewModel.removeSongFromPlaylist(playlistName, song.id)
                                    } else {
                                        viewModel.addSongToPlaylist(playlistName, song.id)
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = song.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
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
                            Icon(
                                imageVector = if (isInPlaylist) Icons.Default.Check else Icons.Default.Add,
                                contentDescription = if (isInPlaylist) "Remove" else "Add",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddTracksToPlaylistDialog = false }) {
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            },
            shape = RoundedCornerShape(FluidicaRadius.Base)
        )
    }
}

@Composable
private fun LibraryPlaylistRow(
    entry: LibraryPlaylistEntry,
    colorSeedIndex: Int,
    onClick: () -> Unit
) {
    val thumbShape = RoundedCornerShape(12.dp)
    val leadSong = entry.songs.firstOrNull()
    val (orbBright, orbMid, orbDark) = remember(colorSeedIndex, entry.id) {
        fluidicaPlaceholderPalette(colorSeedIndex.toLong())
    }

    LibraryBorderlessRowShell(
        onClick = onClick,
        thumbnail = {
            if (leadSong != null && !leadSong.isDemo && leadSong.albumId > 0L) {
                GlassmorphicAlbumArt(
                    albumId = leadSong.albumId,
                    isDemo = false,
                    isPlaying = false,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(thumbShape)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(thumbShape)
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
                        imageVector = if (entry.isPinnedLikes) Icons.Default.MusicNote else Icons.Default.MusicNote,
                        contentDescription = entry.title,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        },
        title = entry.title,
        subtitle = entry.subtitle,
        testTag = "library_playlist_${entry.id}"
    )
}

@Composable
private fun LibraryArtistRow(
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

    LibraryBorderlessRowShell(
        onClick = onClick,
        thumbnail = {
            Box(
                modifier = Modifier
                    .size(56.dp)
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
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        },
        title = artist.name,
        subtitle = "Artist · ${artist.songs.size} ${if (artist.songs.size == 1) "track" else "tracks"}",
        testTag = "library_artist_${artist.name.lowercase(Locale.getDefault())}"
    )
}

@Composable
private fun LibraryFolderRow(
    folder: FolderItem,
    onClick: () -> Unit
) {
    val count = "${folder.songs.size} ${if (folder.songs.size == 1) "song" else "songs"}"
    LibraryBorderlessRowShell(
        onClick = onClick,
        thumbnail = {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Folder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
            }
        },
        title = folder.name,
        subtitle = if (folder.location == folder.name) count else "$count · ${folder.location}",
        testTag = "library_folder_${folder.name.lowercase(Locale.getDefault())}"
    )
}

@Composable
private fun LibraryAlbumRow(
    album: AlbumItem,
    colorSeedIndex: Int,
    onClick: () -> Unit
) {
    val thumbShape = RoundedCornerShape(12.dp)
    val effectiveAlbumId = if (album.isDemo) colorSeedIndex.toLong() else album.albumId

    LibraryBorderlessRowShell(
        onClick = onClick,
        thumbnail = {
            GlassmorphicAlbumArt(
                albumId = effectiveAlbumId,
                isDemo = album.isDemo,
                isPlaying = false,
                modifier = Modifier
                    .size(56.dp)
                    .clip(thumbShape)
            )
        },
        title = album.title,
        subtitle = "Album · ${album.artist}",
        testTag = "library_album_${album.title.lowercase(Locale.getDefault())}"
    )
}

@Composable
private fun LibraryDownloadTaskRow(
    title: String,
    statusText: String,
    progress: Float,
    onClick: () -> Unit
) {
    val cardShape = RoundedCornerShape(FluidicaRadius.Base)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CloudDownload,
                    contentDescription = "Downloading",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Downloading • $statusText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(FluidicaFullShape),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.secondary
        )
    }
}

@Composable
private fun LibraryBorderlessRowShell(
    onClick: () -> Unit,
    thumbnail: @Composable () -> Unit,
    title: String,
    subtitle: String,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 7.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        thumbnail()

        Spacer(modifier = Modifier.width(14.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LibraryPlusActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    val rowShape = RoundedCornerShape(FluidicaRadius.Base)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sizeIn(minHeight = 56.dp)
            .clip(rowShape)
            .background(MaterialTheme.colorScheme.secondary)
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LibraryEmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String,
    onActionClick: () -> Unit
) {
    val cardShape = RoundedCornerShape(FluidicaRadius.Base)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp)
            .clip(cardShape)
            .background(FluidicaTheme.colors.card)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            Button(
                onClick = onActionClick,
                shape = FluidicaFullShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .sizeIn(minHeight = 48.dp)
                    .glowShadow(shape = FluidicaFullShape)
            ) {
                Text(actionLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}
