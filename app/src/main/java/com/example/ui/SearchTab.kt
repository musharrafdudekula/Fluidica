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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.GlassmorphicAlbumArt
import com.example.MusicTab
import com.example.MusicViewModel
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
import java.util.Locale

private data class GenreCategory(
    val name: String,
    val songs: List<SongEntity>,
    val colorIndex: Int
)

private val genreCardColors = listOf(
    Color(0xFF9F477E), // Berry Plum
    Color(0xFF00818F), // Deep Teal
    Color(0xFF3E65BA), // Cobalt Blue
    Color(0xFFBA512B), // Terracotta
    Color(0xFFB84958), // Crimson Rose
    Color(0xFF14894A), // Emerald Green
    Color(0xFFB56A00), // Burnt Amber
    Color(0xFF008C83)  // Oceanic Cyan
)

private val URL_REGEX = Regex(
    pattern = "^(https?://|www\\.).+|^([a-zA-Z0-9-]+\\.)+(com|org|net|io|co|fm|tv|be|ly|me)(/.*)?$",
    option = RegexOption.IGNORE_CASE
)

private val AUDIO_EXT_REGEX = Regex(
    pattern = ".*\\.(mp3|m4a|wav|opus|flac|aac|ogg)(\\?.*)?$",
    option = RegexOption.IGNORE_CASE
)

private fun isImportableUrl(input: String): Boolean {
    val trimmed = input.trim()
    if (trimmed.isEmpty() || trimmed.contains(' ')) return false
    return URL_REGEX.matches(trimmed) ||
        AUDIO_EXT_REGEX.matches(trimmed) ||
        trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("https://", ignoreCase = true)
}

private fun normalizeGenreLabel(rawGenre: String?): String {
    val cleaned = rawGenre?.trim()?.takeIf { it.isNotBlank() } ?: return "General"
    return cleaned.replaceFirstChar { ch ->
        if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchTab(
    viewModel: MusicViewModel,
    allSongs: List<SongEntity>,
    filteredSongs: List<SongEntity>,
    activeSong: SongEntity?,
    isPlaybackPlaying: Boolean = false,
    onMoreClick: (SongEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isDark = isSystemInDarkTheme()

    var selectedGenre by remember { mutableStateOf<GenreCategory?>(null) }

    // Build real genre categories from the actual genre tags on songs
    val genreCategories = remember(allSongs) {
        allSongs
            .groupBy { normalizeGenreLabel(it.genre) }
            .entries
            .sortedWith(
                compareByDescending<Map.Entry<String, List<SongEntity>>> { it.key != "General" }
                    .thenByDescending { it.value.size }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.key }
            )
            .mapIndexed { index, (genreName, songsInGenre) ->
                GenreCategory(
                    name = genreName,
                    songs = songsInGenre,
                    colorIndex = index
                )
            }
    }

    // Live-filter songs including genre match on top of ViewModel's title/artist/album filter
    val matchedSongs = remember(searchQuery, allSongs, filteredSongs) {
        val trimmed = searchQuery.trim()
        if (trimmed.isEmpty()) {
            emptyList()
        } else {
            val extraByGenre = allSongs.filter { song ->
                song.genre?.contains(trimmed, ignoreCase = true) == true
            }
            (filteredSongs + extraByGenre).distinctBy { it.id }
        }
    }

    val matchedArtists = remember(searchQuery, allSongs) {
        val trimmed = searchQuery.trim()
        if (trimmed.isEmpty()) {
            emptyList()
        } else {
            allSongs
                .groupBy { it.artist }
                .entries
                .filter { (artist, _) -> artist.contains(trimmed, ignoreCase = true) }
                .sortedByDescending { it.value.size }
                .map { ArtistItem(name = it.key, songs = it.value) }
                .take(10)
        }
    }

    val queryLooksLikeUrl = remember(searchQuery) { isImportableUrl(searchQuery) }

    val routeUrlToDownloader: (String) -> Unit = { rawUrl ->
        val trimmedUrl = rawUrl.trim()
        focusManager.clearFocus()
        keyboardController?.hide()
        viewModel.updateSearchQuery("")
        viewModel.openDownloaderWithUrl(trimmedUrl)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        flingBehavior = rememberLiquidFlingBehavior()
    ) {
        // 1. Title left, Settings right
        item(key = "search_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Search",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("search_screen_title")
                )
                SettingsHeaderButton(onClick = { viewModel.selectTab(MusicTab.SETTINGS) })
            }
        }

        // 2. Prominent rounded search bar (foreground-colored / inverted background matching mockup)
        item(key = "search_input_field") {
            val fieldShape = RoundedCornerShape(14.dp)
            val fieldBackground = MaterialTheme.colorScheme.onBackground
            val invertedTextColor = MaterialTheme.colorScheme.background

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .artShadow(shape = fieldShape)
                    .clip(fieldShape)
                    .background(fieldBackground)
                    .sizeIn(minHeight = 52.dp)
                    .padding(start = 16.dp, end = 6.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = invertedTextColor,
                        modifier = Modifier.size(22.dp)
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Songs, artists, or paste a link",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    color = invertedTextColor.copy(alpha = 0.65f),
                                    fontWeight = FontWeight.Medium
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { newValue ->
                                val isPasteAction = newValue.length - searchQuery.length > 6
                                if (isPasteAction && isImportableUrl(newValue)) {
                                    routeUrlToDownloader(newValue)
                                } else {
                                    viewModel.updateSearchQuery(newValue)
                                }
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = invertedTextColor,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    if (isImportableUrl(searchQuery)) {
                                        routeUrlToDownloader(searchQuery)
                                    } else {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                    }
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_input_field")
                        )
                    }

                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { viewModel.updateSearchQuery("") },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("search_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear search",
                                tint = invertedTextColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Direct-link audio importer prompt when user enters a URL manually
        if (queryLooksLikeUrl) {
            item(key = "search_url_import_card") {
                val cardShape = RoundedCornerShape(FluidicaRadius.Base)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .artShadow(shape = cardShape)
                        .clip(cardShape)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    FluidicaTheme.colors.card
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                            shape = cardShape
                        )
                        .clickable { routeUrlToDownloader(searchQuery) }
                        .padding(14.dp)
                        .testTag("search_url_import_card"),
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
                            imageVector = Icons.Default.Link,
                            contentDescription = "Direct Audio Link",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Open in Direct-Link Importer",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Text(
                            text = searchQuery.trim(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Icon(
                        imageVector = Icons.Default.CloudDownload,
                        contentDescription = "Import Link",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // 4. Content below field: either "Browse all" 2-col genre grid + Link downloader banner OR live search results
        if (searchQuery.isBlank()) {
            item(key = "browse_all_header") {
                Text(
                    text = "Browse all",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    ),
                    modifier = Modifier
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 10.dp)
                        .testTag("search_browse_all_header")
                )
            }

            if (genreCategories.isEmpty()) {
                item(key = "browse_empty_state") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .clip(RoundedCornerShape(FluidicaRadius.Base))
                            .background(FluidicaTheme.colors.card)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "No genres found yet",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                            Text(
                                text = "Scan local music or paste a link above to build your library.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = genreCategories.chunked(2),
                    key = { _, row -> "genre_row_${row.joinToString("_") { it.name }}" }
                ) { _, rowGenres ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowGenres.forEach { category ->
                            GenreBrowseCard(
                                category = category,
                                onClick = { selectedGenre = category },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowGenres.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // Link downloader promo banner matching bottom of Search mockup
            item(key = "search_link_downloader_card") {
                val bannerShape = RoundedCornerShape(16.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .clip(bannerShape)
                        .background(FluidicaTheme.colors.card)
                        .border(
                            width = if (isDark) 0.75.dp else 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.45f else 0.75f),
                            shape = bannerShape
                        )
                        .clickable { viewModel.selectTab(MusicTab.DOWNLOADER) }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("search_link_downloader_card"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Download,
                        contentDescription = "Link downloader",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Link downloader",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Text(
                            text = "Paste any audio link to save it offline",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        } else {
            // Live-filtered Artists shelf
            if (matchedArtists.isNotEmpty()) {
                item(key = "search_artists_header") {
                    Text(
                        text = "Artists",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        ),
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp)
                    )
                }

                item(key = "search_artists_row") {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(matchedArtists, key = { "search_artist_${it.name}" }) { artist ->
                            SearchArtistChip(
                                artist = artist,
                                onClick = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    viewModel.selectArtistForDetail(artist.name)
                                }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            // Live-filtered Songs list
            item(key = "search_songs_header") {
                Text(
                    text = if (matchedSongs.isEmpty()) "Songs" else "Songs (${matchedSongs.size})",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    ),
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 4.dp)
                )
            }

            if (matchedSongs.isEmpty() && !queryLooksLikeUrl) {
                item(key = "search_no_results") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp)
                            .clip(RoundedCornerShape(FluidicaRadius.Base))
                            .background(MaterialTheme.colorScheme.secondary)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "No matching tracks",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                            Text(
                                text = "Try another song, artist, album, or paste a link to import audio.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(
                    items = matchedSongs,
                    key = { "search_song_${it.id}" }
                ) { song ->
                    val isRowActive = activeSong?.id == song.id
                    SongGlassItem(
                        song = song,
                        isActive = isRowActive,
                        isPlaying = isRowActive && isPlaybackPlaying,
                        onClick = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            viewModel.playSong(song, matchedSongs, "PLAYING FROM SEARCH")
                        },
                        onFavoriteClick = { viewModel.toggleFavorite(song.id) },
                        onMoreClick = { onMoreClick(song) }
                    )
                }
            }
        }
    }

    // Genre Drill-Down Modal Sheet
    selectedGenre?.let { genre ->
        ModalBottomSheet(
            onDismissRequest = { selectedGenre = null },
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
                            text = genre.name,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Text(
                            text = "${genre.songs.size} ${if (genre.songs.size == 1) "track" else "tracks"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (genre.songs.isNotEmpty()) {
                        Button(
                            onClick = {
                                viewModel.playSong(
                                    genre.songs.first(),
                                    genre.songs,
                                    "PLAYING ${genre.name.uppercase(Locale.getDefault())}"
                                )
                                selectedGenre = null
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
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Play all",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(genre.songs, key = { "genre_song_${it.id}" }) { song ->
                        val isRowActive = activeSong?.id == song.id
                        SongGlassItem(
                            song = song,
                            isActive = isRowActive,
                            isPlaying = isRowActive && isPlaybackPlaying,
                            onClick = {
                                viewModel.playSong(
                                    song,
                                    genre.songs,
                                    "PLAYING ${genre.name.uppercase(Locale.getDefault())}"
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

@Composable
private fun GenreBrowseCard(
    category: GenreCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val cardShape = RoundedCornerShape(14.dp)

    val baseColor = genreCardColors[category.colorIndex % genreCardColors.size]
    val (orbBright, orbMid, orbDark) = remember(category.colorIndex) {
        fluidicaPlaceholderPalette((category.colorIndex + 2).toLong())
    }
    val representativeSong = category.songs.firstOrNull()

    Box(
        modifier = modifier
            .scale(if (isPressed) 0.97f else 1f)
            .aspectRatio(1.58f)
            .clip(cardShape)
            .background(baseColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag("genre_card_${category.name.lowercase(Locale.getDefault())}")
    ) {
        // Tilted mini artwork badge anchored at bottom-right matching Search mockup
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 8.dp, y = 10.dp)
                .size(64.dp)
                .rotate(20f)
                .artShadow(shape = RoundedCornerShape(14.dp), elevation = 10.dp)
                .clip(RoundedCornerShape(14.dp))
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
            if (representativeSong != null && !representativeSong.isDemo && representativeSong.albumId > 0L) {
                GlassmorphicAlbumArt(
                    albumId = representativeSong.albumId,
                    isDemo = false,
                    isPlaying = false,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        // Bold Genre Title on left matching mockup
        Text(
            text = category.name,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(0.68f)
                .padding(start = 14.dp, bottom = 10.dp)
        )
    }
}

@Composable
private fun SearchArtistChip(
    artist: ArtistItem,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(FluidicaFullShape)
            .background(MaterialTheme.colorScheme.secondary)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = artist.name,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            ),
            maxLines = 1
        )
        Text(
            text = "${artist.songs.size}",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        )
    }
}
