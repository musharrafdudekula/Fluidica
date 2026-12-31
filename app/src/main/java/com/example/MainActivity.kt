package com.example

import android.Manifest
import android.content.ContentUris
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import com.example.ui.ArtistDetailScreen
import com.example.ui.LinkDownloaderTab
import com.example.ui.AlbumItem
import com.example.ui.FolderItem
import com.example.ui.AlbumDetailOverlay
import com.example.ui.FolderDetailOverlay
import com.example.ui.FluidicaBottomNavBar
import com.example.ui.FluidicaSongActionsBottomSheet
import com.example.ui.FluidicaSongRow
import com.example.ui.HomeTab
import com.example.ui.IdleMiniPlayer
import com.example.ui.LibraryTab
import com.example.ui.NotificationsScreen
import com.example.ui.OnboardingScreen
import com.example.ui.WhatsNewDialog
import com.example.ui.NowPlayingScreen
import com.example.ui.SearchTab
import com.example.ui.theme.FluidicaRadius
import com.example.ui.theme.FluidicaTheme
import com.example.ui.theme.artShadow
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.animateDecay
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import com.example.ui.theme.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.ui.Alignment
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.SettingsTab
import com.example.ui.SleepTimerMenu
import com.example.ui.label
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.animation.animateColorAsState

class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: android.content.Context?) {
        if (Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S && newBase != null) {
            super.attachBaseContext(newBase.createAttributionContext("MusicPlayer"))
        } else {
            super.attachBaseContext(newBase)
        }
    }

    private val viewModel: MusicViewModel by viewModels()

    override fun onResume() {
        super.onResume()
        // The Phone permission can be allowed or removed while the app is in the background
        viewModel.watchForCalls()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val themePreset by viewModel.themePreset.collectAsStateWithLifecycle()
            val customPrimary by viewModel.customPrimary.collectAsStateWithLifecycle()
            val customSecondary by viewModel.customSecondary.collectAsStateWithLifecycle()
            val customBackground by viewModel.customBackground.collectAsStateWithLifecycle()
            val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
            val followSystemTheme by viewModel.followSystemTheme.collectAsStateWithLifecycle()

            val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
            val finalDarkMode = if (followSystemTheme) systemDark else isDarkMode

            // The clock and battery icons follow the app's theme, which can differ from the phone's
            LaunchedEffect(finalDarkMode) {
                val clear = android.graphics.Color.TRANSPARENT
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(clear, clear) { finalDarkMode },
                    navigationBarStyle = SystemBarStyle.auto(LIGHT_BAR, DARK_BAR) { finalDarkMode }
                )
            }

            MyApplicationTheme(
                themePreset = themePreset,
                customPrimary = androidx.compose.ui.graphics.Color(customPrimary),
                customSecondary = androidx.compose.ui.graphics.Color(customSecondary),
                customBackground = androidx.compose.ui.graphics.Color(customBackground),
                isDarkMode = finalDarkMode
            ) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets(0, 0, 0, 0)
                ) { innerPadding ->
                    val welcomeScreen by viewModel.welcomeScreen.collectAsStateWithLifecycle()
                    // The app starts after the first tour, so Android's permission pop-up doesn't cover it
                    if (welcomeScreen != WelcomeScreen.FIRST_RUN) {
                        MusicAppScreen(viewModel = viewModel, modifier = Modifier.padding(innerPadding))
                    }
                    when (welcomeScreen) {
                        WelcomeScreen.FIRST_RUN, WelcomeScreen.TOUR -> OnboardingScreen(
                            isReplay = welcomeScreen == WelcomeScreen.TOUR,
                            onFinish = { viewModel.closeWelcomeScreen() }
                        )
                        WelcomeScreen.WHATS_NEW -> WhatsNewDialog(
                            notes = viewModel.releaseNotesToShow,
                            onDismiss = { viewModel.closeWelcomeScreen() }
                        )
                        WelcomeScreen.NONE -> {}
                    }
                }
            }
        }
    }
}

// Android's own colours behind the three navigation buttons, on phones that don't use gestures
private const val LIGHT_BAR = 0xE6FFFFFF.toInt()
private const val DARK_BAR = 0x801B1B1B.toInt()

@Composable
fun MusicAppScreen(viewModel: MusicViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    var previousTab by remember { mutableStateOf(MusicTab.HOME) }
    val selectedArtistForDetail by viewModel.selectedArtistForDetail.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val allSongs by viewModel.songs.collectAsStateWithLifecycle()
    val songs by viewModel.filteredSongs.collectAsStateWithLifecycle()
    val favorites by viewModel.favoriteSongs.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val scanMessage by viewModel.scanMessage.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val isShuffleEnabled by viewModel.isShuffleEnabled.collectAsStateWithLifecycle()
    val currentPosition by viewModel.currentPosition.collectAsStateWithLifecycle()
    val duration by viewModel.duration.collectAsStateWithLifecycle()
    
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current

    var isHeaderCollapsed by remember { mutableStateOf(false) }
    var showSortDialog by remember { mutableStateOf(false) }
    var showBottomSheet by remember { mutableStateOf(false) }
    var songForBottomSheet by remember { mutableStateOf<SongEntity?>(null) }
    var showQueueSheetGlobal by remember { mutableStateOf(false) }
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()

    var showCreatePlaylistDialogGlobal by remember { mutableStateOf(false) }
    var newPlaylistNameGlobal by remember { mutableStateOf("") }
    var showAddToPlaylistDialogGlobal by remember { mutableStateOf(false) }
    var songToAddToPlaylistGlobal by remember { mutableStateOf<SongEntity?>(null) }
    var showEditSongInfoDialogGlobal by remember { mutableStateOf(false) }
    var songToEditGlobal by remember { mutableStateOf<SongEntity?>(null) }
    var selectedCategoryGlobal by rememberSaveable { mutableStateOf("All") }
    var selectedAlbumForDetailGlobal by remember { mutableStateOf<AlbumItem?>(null) }
    var selectedFolderForDetailGlobal by remember { mutableStateOf<FolderItem?>(null) }

    LaunchedEffect(selectedTab) {
        if (selectedTab == MusicTab.HOME || selectedTab == MusicTab.SEARCH || selectedTab == MusicTab.LIBRARY) {
            previousTab = selectedTab
        }
        if (selectedTab == MusicTab.HOME || selectedTab == MusicTab.SEARCH) {
            viewModel.selectArtistForDetail(null)
            selectedAlbumForDetailGlobal = null
            selectedFolderForDetailGlobal = null
        }
    }

    val sortedAllSongs = remember(allSongs, sortOrder) {
        when (sortOrder) {
            SongSortOrder.DATE_ADDED -> allSongs.sortedByDescending { it.id }
            SongSortOrder.NAME -> allSongs.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
            SongSortOrder.ARTIST -> allSongs.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.artist })
            SongSortOrder.PLAY_COUNT -> {
                val playCountsPrefs = context.getSharedPreferences("music_play_counts", android.content.Context.MODE_PRIVATE)
                val allPrefs = playCountsPrefs.all
                allSongs.sortedByDescending {
                    (allPrefs[it.id.toString()] as? Int) ?: 0
                }
            }
        }
    }

    val sortedAllFavorites = remember(sortedAllSongs) {
        sortedAllSongs.filter { it.isFavorite }
    }

    val sortedSongs = remember(songs, sortOrder) {
        when (sortOrder) {
            SongSortOrder.DATE_ADDED -> songs.sortedByDescending { it.id }
            SongSortOrder.NAME -> songs.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
            SongSortOrder.ARTIST -> songs.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.artist })
            SongSortOrder.PLAY_COUNT -> {
                val playCountsPrefs = context.getSharedPreferences("music_play_counts", android.content.Context.MODE_PRIVATE)
                val allPrefs = playCountsPrefs.all
                songs.sortedByDescending { 
                    (allPrefs[it.id.toString()] as? Int) ?: 0
                }
            }
        }
    }

    val sortedFavorites = remember(favorites, sortOrder) {
        when (sortOrder) {
            SongSortOrder.DATE_ADDED -> favorites.sortedByDescending { it.id }
            SongSortOrder.NAME -> favorites.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
            SongSortOrder.ARTIST -> favorites.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.artist })
            SongSortOrder.PLAY_COUNT -> {
                val playCountsPrefs = context.getSharedPreferences("music_play_counts", android.content.Context.MODE_PRIVATE)
                val allPrefs = playCountsPrefs.all
                favorites.sortedByDescending { 
                    (allPrefs[it.id.toString()] as? Int) ?: 0
                }
            }
        }
    }

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(
                available: androidx.compose.ui.geometry.Offset,
                source: NestedScrollSource
            ): androidx.compose.ui.geometry.Offset {
                val delta = available.y
                if (delta < -15) {
                    isHeaderCollapsed = true
                } else if (delta > 15) {
                    isHeaderCollapsed = false
                }
                return androidx.compose.ui.geometry.Offset.Zero
            }
        }
    }

    // Determine active song (sticky across Loading transitions and live database-backed)
    var stickySong by remember { mutableStateOf<SongEntity?>(null) }
    LaunchedEffect(playbackState) {
        when (playbackState) {
            is PlaybackState.Playing -> stickySong = (playbackState as PlaybackState.Playing).song
            is PlaybackState.Paused -> stickySong = (playbackState as PlaybackState.Paused).song
            is PlaybackState.Idle -> stickySong = null
            else -> {}
        }
    }
    val activeSong = remember(stickySong, allSongs) {
        stickySong?.let { active ->
            allSongs.find { it.id == active.id } ?: active
        }
    }

    // Permission launcher for scanning local music
    val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(Manifest.permission.READ_MEDIA_AUDIO)
    } else {
        arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results.values.all { it }
        if (granted) {
            viewModel.scanFiles()
        } else {
            Toast.makeText(context, "Storage permission is required to scan local music files.", Toast.LENGTH_LONG).show()
        }
    }

    val requestPermissionAndScan = {
        val hasPermission = permissions.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
        if (hasPermission) {
            viewModel.scanFiles()
        } else {
            permissionLauncher.launch(permissions)
        }
    }

    LaunchedEffect(Unit) {
        val hasPermission = permissions.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
        if (hasPermission) {
            viewModel.scanFiles(isUserInitiated = false)
        } else {
            permissionLauncher.launch(permissions)
        }
        // Restore last played track via ViewModel
        viewModel.loadLastPlayedTrack()
    }

    // True after one refusal. False before the first ask, and again once Android blocks its pop-up
    fun canExplainPhonePermission() =
        (context as? ComponentActivity)?.shouldShowRequestPermissionRationale(Manifest.permission.READ_PHONE_STATE) == true

    // Pausing for a silent or vibrating phone needs the Phone permission, so explain it first
    var showPhonePermissionDialog by remember { mutableStateOf(false) }
    var openAppSettingsIfBlocked by remember { mutableStateOf(false) }
    val phonePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        // After two refusals Android no longer shows its pop-up, so only the phone's settings can allow it
        if (!granted && openAppSettingsIfBlocked && !canExplainPhonePermission()) {
            context.startActivity(
                Intent(
                    android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null)
                )
            )
        } else if (!granted) {
            Toast.makeText(context, "Fluidica needs the Phone permission to pause for silent calls.", Toast.LENGTH_LONG).show()
        }
        openAppSettingsIfBlocked = false
    }
    LaunchedEffect(playbackState is PlaybackState.Playing) {
        if (playbackState is PlaybackState.Playing && viewModel.shouldExplainPhonePermission()) {
            showPhonePermissionDialog = true
        }
    }
    if (showPhonePermissionDialog) {
        AlertDialog(
            onDismissRequest = { showPhonePermissionDialog = false },
            title = { Text("Pause when your phone rings?") },
            text = {
                Text(
                    "Android will ask to let Fluidica \"make and manage phone calls\". " +
                        "Fluidica only checks whether your phone is ringing. It never makes calls or sees numbers."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPhonePermissionDialog = false
                        phonePermissionLauncher.launch(Manifest.permission.READ_PHONE_STATE)
                    }
                ) { Text("Continue") }
            },
            dismissButton = {
                TextButton(onClick = { showPhonePermissionDialog = false }) { Text("Not now") }
            }
        )
    }

    CompositionLocalProvider(LocalContext provides context) {
        LiquidGlassBackground {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    ) {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    }
            ) {
                // 1. Main Navigation and Tab Content Column
                val activeContentTab = when (selectedTab) {
                    MusicTab.HOME, MusicTab.SEARCH, MusicTab.LIBRARY, MusicTab.SETTINGS -> selectedTab
                    else -> previousTab
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(nestedScrollConnection)
                ) {
                    // Main Content Area with dynamic crossfades across Home / Search / Library / Settings
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        Crossfade(targetState = activeContentTab, label = "TabCrossfade") { tab ->
                            val isPlaybackPlaying = playbackState is PlaybackState.Playing
                            when (tab) {
                                MusicTab.HOME -> HomeTab(
                                    viewModel = viewModel,
                                    songs = sortedAllSongs,
                                    favoriteSongs = sortedAllFavorites,
                                    activeSong = activeSong,
                                    isPlaybackPlaying = isPlaybackPlaying,
                                    onMoreClick = { song ->
                                        songForBottomSheet = song
                                        showBottomSheet = true
                                    },
                                    onScanClick = { requestPermissionAndScan() },
                                    modifier = Modifier.nestedScroll(nestedScrollConnection)
                                )
                                MusicTab.SEARCH -> SearchTab(
                                    viewModel = viewModel,
                                    allSongs = sortedAllSongs,
                                    filteredSongs = sortedSongs,
                                    activeSong = activeSong,
                                    isPlaybackPlaying = isPlaybackPlaying,
                                    onMoreClick = { song ->
                                        songForBottomSheet = song
                                        showBottomSheet = true
                                    },
                                    modifier = Modifier.nestedScroll(nestedScrollConnection)
                                )
                                MusicTab.LIBRARY -> LibraryTab(
                                    viewModel = viewModel,
                                    songs = sortedAllSongs,
                                    favoriteSongs = sortedAllFavorites,
                                    activeSong = activeSong,
                                    isPlaybackPlaying = isPlaybackPlaying,
                                    onAlbumSelected = { album ->
                                        selectedAlbumForDetailGlobal = album
                                    },
                                    onMoreClick = { song ->
                                        songForBottomSheet = song
                                        showBottomSheet = true
                                    },
                                    onScanClick = { requestPermissionAndScan() },
                                    modifier = Modifier.nestedScroll(nestedScrollConnection)
                                )
                                MusicTab.SETTINGS -> {
                                    BackHandler {
                                        viewModel.goBackFromSettings()
                                    }
                                    SettingsTab(
                                        viewModel = viewModel,
                                        onScanClick = { requestPermissionAndScan() },
                                        onRequestPhonePermission = {
                                            openAppSettingsIfBlocked = !canExplainPhonePermission()
                                            phonePermissionLauncher.launch(Manifest.permission.READ_PHONE_STATE)
                                        },
                                        modifier = Modifier.nestedScroll(nestedScrollConnection)
                                    )
                                }
                                else -> HomeTab(
                                    viewModel = viewModel,
                                    songs = sortedAllSongs,
                                    favoriteSongs = sortedAllFavorites,
                                    activeSong = activeSong,
                                    isPlaybackPlaying = isPlaybackPlaying,
                                    onMoreClick = { song ->
                                        songForBottomSheet = song
                                        showBottomSheet = true
                                    },
                                    onScanClick = { requestPermissionAndScan() },
                                    modifier = Modifier.nestedScroll(nestedScrollConnection)
                                )
                            }
                        }
                    }

                    // Settings is a page of its own, so the player and the tabs slide away there
                    AnimatedVisibility(
                        visible = activeContentTab != MusicTab.SETTINGS,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column {
                            // 2. Persistent Mini-Player directly above the 3-tab Bottom Navigation
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                if (activeSong != null) {
                                    MiniGlassPlayer(
                                        song = activeSong,
                                        isPlaying = playbackState is PlaybackState.Playing,
                                        positionMs = currentPosition,
                                        durationMs = duration,
                                        onPlayPauseToggle = { viewModel.togglePlayPause() },
                                        onSkipNext = { viewModel.playNext() },
                                        onSkipPrevious = { viewModel.playPrevious() },
                                        onShuffleToggle = { viewModel.toggleShuffle() },
                                        isShuffleEnabled = isShuffleEnabled,
                                        onFavoriteToggle = { viewModel.toggleFavorite(activeSong.id) },
                                        onClick = { viewModel.selectTab(MusicTab.NOW_PLAYING) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("mini_player_card")
                                    )
                                } else {
                                    IdleMiniPlayer(
                                        hasSongs = sortedAllSongs.isNotEmpty(),
                                        onPlayFirstClick = {
                                            sortedAllSongs.firstOrNull()?.let { firstSong ->
                                                viewModel.playSong(firstSong, sortedAllSongs, "PLAYING FROM LIBRARY")
                                            }
                                        },
                                        onExpandClick = { viewModel.selectTab(MusicTab.NOW_PLAYING) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            // 3. Three-tab Bottom Navigation (Home, Search, Library)
                            FluidicaBottomNavBar(
                                selectedTab = if (activeContentTab == MusicTab.SETTINGS) previousTab else activeContentTab,
                                onTabSelected = { viewModel.selectTab(it) }
                            )
                        }
                    }
                }

                // 4. Immersive Full Screen Player Overlay (covering 100% of the screen)
                AnimatedVisibility(
                    visible = selectedTab == MusicTab.NOW_PLAYING,
                    enter = slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
                    ) + fadeIn(),
                    exit = slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
                    ) + fadeOut()
                ) {
                    BackHandler {
                        viewModel.dismissNowPlaying()
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Transparent)
                    ) {
                        NowPlayingScreen(
                            viewModel = viewModel,
                            activeSong = activeSong,
                            playbackState = playbackState,
                            onMoreClick = { song ->
                                songForBottomSheet = song
                                showBottomSheet = true
                            },
                            onGoToQueue = {
                                showQueueSheetGlobal = true
                            }
                        )
                    }
                }

                // 4. Immersive Artist Detail Screen Overlay
                AnimatedVisibility(
                    visible = selectedArtistForDetail != null,
                    enter = slideInVertically(
                        initialOffsetY = { it / 3 },
                        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow)
                    ) + fadeIn(),
                    exit = slideOutVertically(
                        targetOffsetY = { it / 3 },
                        animationSpec = spring(stiffness = Spring.StiffnessLow)
                    ) + fadeOut()
                ) {
                    selectedArtistForDetail?.let { artistName ->
                        BackHandler {
                            viewModel.selectArtistForDetail(null)
                        }
                        ArtistDetailScreen(
                            artistName = artistName,
                            viewModel = viewModel,
                            onBackClick = { viewModel.selectArtistForDetail(null) },
                            onMoreClick = { song ->
                                songForBottomSheet = song
                                showBottomSheet = true
                            }
                        )
                    }
                }

                // Immersive Album Detail Screen Overlay
                AnimatedVisibility(
                    visible = selectedAlbumForDetailGlobal != null,
                    enter = slideInVertically(
                        initialOffsetY = { it / 3 },
                        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow)
                    ) + fadeIn(),
                    exit = slideOutVertically(
                        targetOffsetY = { it / 3 },
                        animationSpec = spring(stiffness = Spring.StiffnessLow)
                    ) + fadeOut()
                ) {
                    selectedAlbumForDetailGlobal?.let { album ->
                        val liveAlbum = remember(album, sortedAllSongs) {
                            val syncedSongs = album.songs.map { s ->
                                sortedAllSongs.find { it.id == s.id } ?: s
                            }
                            album.copy(songs = syncedSongs)
                        }
                        BackHandler {
                            selectedAlbumForDetailGlobal = null
                        }
                        AlbumDetailOverlay(
                            album = liveAlbum,
                            activeSongId = activeSong?.id,
                            isPlaying = playbackState is PlaybackState.Playing,
                            onDismiss = { selectedAlbumForDetailGlobal = null },
                            onPlaySong = { song -> viewModel.playSong(song, liveAlbum.songs, "PLAYING FROM ALBUM: ${liveAlbum.title}") },
                            onPlayAll = {
                                liveAlbum.songs.firstOrNull()?.let { firstSong ->
                                    viewModel.playSong(firstSong, liveAlbum.songs, "PLAYING FROM ALBUM: ${liveAlbum.title}")
                                }
                            },
                            onFavoriteToggle = { viewModel.toggleFavorite(it) },
                            onMoreClick = { song ->
                                songForBottomSheet = song
                                showBottomSheet = true
                            }
                        )
                    }
                }

                // Immersive Folder Detail Screen Overlay
                AnimatedVisibility(
                    visible = selectedFolderForDetailGlobal != null,
                    enter = slideInVertically(
                        initialOffsetY = { it / 3 },
                        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow)
                    ) + fadeIn(),
                    exit = slideOutVertically(
                        targetOffsetY = { it / 3 },
                        animationSpec = spring(stiffness = Spring.StiffnessLow)
                    ) + fadeOut()
                ) {
                    selectedFolderForDetailGlobal?.let { folder ->
                        val liveFolder = remember(folder, sortedAllSongs) {
                            val syncedSongs = folder.songs.map { s ->
                                sortedAllSongs.find { it.id == s.id } ?: s
                            }
                            folder.copy(songs = syncedSongs)
                        }
                        BackHandler {
                            selectedFolderForDetailGlobal = null
                        }
                        FolderDetailOverlay(
                            folder = liveFolder,
                            activeSongId = activeSong?.id,
                            isPlaying = playbackState is PlaybackState.Playing,
                            onDismiss = { selectedFolderForDetailGlobal = null },
                            onPlaySong = { song -> viewModel.playSong(song, liveFolder.songs, "PLAYING FROM FOLDER: ${liveFolder.path.substringAfterLast('/', liveFolder.path)}") },
                            onPlayAll = {
                                liveFolder.songs.firstOrNull()?.let { firstSong ->
                                    viewModel.playSong(firstSong, liveFolder.songs, "PLAYING FROM FOLDER: ${liveFolder.path.substringAfterLast('/', liveFolder.path)}")
                                }
                            },
                            onFavoriteToggle = { viewModel.toggleFavorite(it) },
                            onMoreClick = { song ->
                                songForBottomSheet = song
                                showBottomSheet = true
                            }
                        )
                    }
                }


                // 6. Immersive Full Screen Notifications Push
                AnimatedVisibility(
                    visible = selectedTab == MusicTab.NOTIFICATIONS,
                    enter = slideInHorizontally(
                        initialOffsetX = { it },
                        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
                    ) + fadeIn(),
                    exit = slideOutHorizontally(
                        targetOffsetX = { it },
                        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
                    ) + fadeOut()
                ) {
                    BackHandler {
                        viewModel.goBackFromSettings()
                    }
                    NotificationsScreen(
                        notifications = notifications,
                        scanMessage = scanMessage,
                        onClearAll = { viewModel.clearNotifications() },
                        onBackClick = { viewModel.goBackFromSettings() }
                    )
                }

                // 7. Immersive Full Screen Link Downloader Push
                AnimatedVisibility(
                    visible = selectedTab == MusicTab.DOWNLOADER,
                    enter = slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
                    ) + fadeIn(),
                    exit = slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
                    ) + fadeOut()
                ) {
                    BackHandler {
                        viewModel.goBackFromSettings()
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        LinkDownloaderTab(viewModel = viewModel)
                    }
                }

                // Song Actions Bottom Sheet Overlay (Stage 7 unified glassmorphic sheet)
                if (showBottomSheet && songForBottomSheet != null) {
                    FluidicaSongActionsBottomSheet(
                        song = songForBottomSheet!!,
                        viewModel = viewModel,
                        onDismiss = {
                            showBottomSheet = false
                            songForBottomSheet = null
                        },
                        onNavigateToArtist = { artistName ->
                            selectedAlbumForDetailGlobal = null
                            selectedFolderForDetailGlobal = null
                            viewModel.selectArtistForDetail(artistName)
                        },
                        onNavigateToAlbum = { albumName ->
                            val albumSongs = sortedAllSongs.filter { it.album.equals(albumName, ignoreCase = true) }
                            val firstSong = albumSongs.firstOrNull()
                            if (albumSongs.isNotEmpty() && firstSong != null) {
                                viewModel.selectArtistForDetail(null)
                                selectedFolderForDetailGlobal = null
                                selectedAlbumForDetailGlobal = AlbumItem(
                                    title = albumName,
                                    artist = firstSong.artist,
                                    albumId = firstSong.albumId,
                                    isDemo = firstSong.isDemo,
                                    songs = albumSongs
                                )
                            } else {
                                Toast.makeText(context, "Album tracks not found", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onShowAddToPlaylist = { song ->
                            songToAddToPlaylistGlobal = song
                            showAddToPlaylistDialogGlobal = true
                        }
                    )
                }

                // Global Queue Bottom Sheet Overlay
                if (showQueueSheetGlobal) {
                    PlayerQueueBottomSheet(
                        viewModel = viewModel,
                        onDismiss = {
                            showQueueSheetGlobal = false
                        }
                    )
                }

                // Global Edit Song Info Dialog
                if (showEditSongInfoDialogGlobal && songToEditGlobal != null) {
                    EditSongInfoDialog(
                        song = songToEditGlobal!!,
                        onDismiss = {
                            showEditSongInfoDialogGlobal = false
                            songToEditGlobal = null
                        },
                        onConfirm = { updatedSong ->
                            viewModel.updateSong(updatedSong)
                            showEditSongInfoDialogGlobal = false
                            songToEditGlobal = null
                        }
                    )
                }

                // Global Sort Dialog (Feature 8)
                if (showSortDialog) {
                    SongSortDialog(
                        activeSort = sortOrder,
                        onDismiss = { showSortDialog = false },
                        onSortSelect = { newOrder ->
                            viewModel.updateSortOrder(newOrder)
                            showSortDialog = false
                        }
                    )
                }

                // Global Add to Playlist Dialog
                if (showAddToPlaylistDialogGlobal && songToAddToPlaylistGlobal != null) {
                    val customPlaylists by viewModel.customPlaylists.collectAsStateWithLifecycle()
                    AlertDialog(
                        onDismissRequest = {
                            showAddToPlaylistDialogGlobal = false
                            songToAddToPlaylistGlobal = null
                        },
                        title = {
                            Text(
                                text = "Add to Playlist",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        },
                        text = {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 300.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), shape = RoundedCornerShape(12.dp))
                                        .clickable {
                                            showCreatePlaylistDialogGlobal = true
                                        }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Create",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Create New Playlist",
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))

                                if (customPlaylists.isEmpty()) {
                                    Text(
                                        text = "No custom playlists yet. Use the option above to create one!",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 12.dp)
                                    )
                                } else {
                                    customPlaylists.forEach { (playlistName, songIds) ->
                                        val isAlreadyIn = songIds.contains(songToAddToPlaylistGlobal?.id)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    if (isAlreadyIn) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
                                                    else Color.Transparent
                                                )
                                                .clickable {
                                                    if (isAlreadyIn) {
                                                        viewModel.removeSongFromPlaylist(playlistName, songToAddToPlaylistGlobal!!.id)
                                                    } else {
                                                        viewModel.addSongToPlaylist(playlistName, songToAddToPlaylistGlobal!!.id)
                                                    }
                                                    showAddToPlaylistDialogGlobal = false
                                                    songToAddToPlaylistGlobal = null
                                                }
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = playlistName,
                                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                                            )
                                            if (isAlreadyIn) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Added",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Default.Add,
                                                    contentDescription = "Add",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    showAddToPlaylistDialogGlobal = false
                                    songToAddToPlaylistGlobal = null
                                }
                            ) {
                                Text("Close")
                            }
                        },
                        modifier = Modifier.clip(RoundedCornerShape(20.dp))
                    )
                }

                // Global Create Playlist Dialog
                if (showCreatePlaylistDialogGlobal) {
                    AlertDialog(
                        onDismissRequest = {
                            showCreatePlaylistDialogGlobal = false
                            newPlaylistNameGlobal = ""
                        },
                        title = {
                            Text(
                                text = "Create Playlist",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        },
                        text = {
                            OutlinedTextField(
                                value = newPlaylistNameGlobal,
                                onValueChange = { newPlaylistNameGlobal = it },
                                label = { Text("Playlist Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    if (newPlaylistNameGlobal.isNotBlank()) {
                                        viewModel.createPlaylist(newPlaylistNameGlobal.trim())
                                        if (songToAddToPlaylistGlobal != null) {
                                            viewModel.addSongToPlaylist(newPlaylistNameGlobal.trim(), songToAddToPlaylistGlobal!!.id)
                                        }
                                    }
                                    showCreatePlaylistDialogGlobal = false
                                    newPlaylistNameGlobal = ""
                                    showAddToPlaylistDialogGlobal = false
                                    songToAddToPlaylistGlobal = null
                                }
                            ) {
                                Text("Create")
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    showCreatePlaylistDialogGlobal = false
                                    newPlaylistNameGlobal = ""
                                }
                            ) {
                                Text("Cancel")
                            }
                        },
                        modifier = Modifier.clip(RoundedCornerShape(20.dp))
                    )
                }

                // Header Notification Bar for Scan Messages (Overlay)
                LaunchedEffect(scanMessage) {
                    val message = scanMessage
                    if (message != null && 
                        !message.contains("failed", ignoreCase = true) &&
                        !message.contains("error", ignoreCase = true) &&
                        !message.contains("Scanning local storage", ignoreCase = true)) {
                        kotlinx.coroutines.delay(3500)
                        viewModel.dismissScanMessage()
                    }
                }

                AnimatedVisibility(
                    visible = scanMessage != null,
                    enter = fadeIn() + slideInVertically(initialOffsetY = { -it }),
                    exit = fadeOut() + slideOutVertically(targetOffsetY = { -it }),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(start = 16.dp, end = 16.dp, top = WindowInsets.systemBars.asPaddingValues().calculateTopPadding() + 8.dp)
                ) {
                    GlassmorphicCard(
                        cornerRadius = 16.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f).padding(start = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MusicNote,
                                    contentDescription = "Library Notification",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = scanMessage ?: "",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                )
                            }
                            IconButton(
                                onClick = { viewModel.dismissScanMessage() },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Dismiss Scan Message",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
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
fun SongGlassItem(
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
    FluidicaSongRow(
        song = song,
        isActive = isActive,
        isPlaying = isPlaying,
        isEditMode = isEditMode,
        isSelected = isSelected,
        onSelectClick = onSelectClick,
        onClick = onClick,
        onFavoriteClick = onFavoriteClick,
        onMoreClick = onMoreClick,
        modifier = modifier,
        horizontalPadding = horizontalPadding
    )
}

@Composable
fun MiniGlassPlayer(
    song: SongEntity,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onPlayPauseToggle: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onShuffleToggle: () -> Unit,
    isShuffleEnabled: Boolean,
    onFavoriteToggle: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val cardShape = RoundedCornerShape(FluidicaRadius.Base)
    val tintedContainer = MaterialTheme.colorScheme.primary
        .copy(alpha = if (isDark) 0.24f else 0.14f)
        .compositeOver(FluidicaTheme.colors.card)
    var dragDeltaX by remember(song.id) { mutableStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .artShadow(shape = cardShape)
            .clip(cardShape)
            .background(color = tintedContainer, shape = cardShape)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.26f else 0.22f),
                shape = cardShape
            )
            .pointerInput(song.id) {
                detectHorizontalDragGestures(
                    onDragStart = { dragDeltaX = 0f },
                    onDragEnd = {
                        if (dragDeltaX < -90f) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSkipNext()
                        } else if (dragDeltaX > 90f) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSkipPrevious()
                        }
                        dragDeltaX = 0f
                    },
                    onDragCancel = { dragDeltaX = 0f },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        dragDeltaX += dragAmount
                    }
                )
            }
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassmorphicAlbumArt(
                    albumId = song.albumId,
                    isDemo = song.isDemo,
                    isPlaying = isPlaying,
                    cornerRadius = 8.dp,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(8.dp))
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = song.artist,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onFavoriteToggle()
                    },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = if (song.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorite Mini",
                        tint = if (song.isFavorite) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(21.dp)
                    )
                }

                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onPlayPauseToggle()
                    },
                    modifier = Modifier.size(46.dp)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Play Mini",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            val progress = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
            )
        }
    }
}

@Composable
fun LiquidGlassProgressBar(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    var dragProgress by remember { mutableStateOf<Float?>(null) }
    val currentProgress = dragProgress ?: progress

    val activeColor = MaterialTheme.colorScheme.onBackground
    val inactiveColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.22f)
    val thumbGlowColor = MaterialTheme.colorScheme.primary

    var isDragging by remember { mutableStateOf(false) }
    val thumbScale by animateFloatAsState(
        targetValue = if (isDragging) 1.35f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "thumb_scale"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        val frac = (offset.x / size.width).coerceIn(0f, 1f)
                        dragProgress = frac
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val newProgress = ((dragProgress ?: progress) + (dragAmount.x / size.width)).coerceIn(0f, 1f)
                        dragProgress = newProgress
                    },
                    onDragEnd = {
                        isDragging = false
                        dragProgress?.let {
                            onSeek((it * durationMs).toLong())
                        }
                        dragProgress = null
                    },
                    onDragCancel = {
                        isDragging = false
                        dragProgress = null
                    }
                )
            }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width).coerceIn(0f, 1f)
                    onSeek((frac * durationMs).toLong())
                }
            }
    ) {
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()

        Canvas(modifier = Modifier.fillMaxSize()) {
            val trackHeight = 4.dp.toPx()
            val trackY = (height - trackHeight) / 2f
            val cornerRadius = androidx.compose.ui.geometry.CornerRadius(trackHeight / 2f, trackHeight / 2f)

            drawRoundRect(
                color = inactiveColor,
                topLeft = androidx.compose.ui.geometry.Offset(0f, trackY),
                size = androidx.compose.ui.geometry.Size(width, trackHeight),
                cornerRadius = cornerRadius
            )

            val fillWidth = (width * currentProgress).coerceIn(0f, width)
            if (fillWidth > 0f) {
                drawRoundRect(
                    color = activeColor,
                    topLeft = androidx.compose.ui.geometry.Offset(0f, trackY),
                    size = androidx.compose.ui.geometry.Size(fillWidth, trackHeight),
                    cornerRadius = cornerRadius
                )
            }

            val thumbRadius = 6.dp.toPx() * thumbScale
            val thumbX = fillWidth.coerceIn(thumbRadius, (width - thumbRadius).coerceAtLeast(thumbRadius))
            val centerY = height / 2f

            if (isDragging) {
                drawCircle(
                    color = thumbGlowColor.copy(alpha = 0.28f),
                    center = androidx.compose.ui.geometry.Offset(thumbX, centerY),
                    radius = thumbRadius * 1.9f
                )
            }

            drawCircle(
                color = activeColor,
                center = androidx.compose.ui.geometry.Offset(thumbX, centerY),
                radius = thumbRadius
            )
        }
    }
}

@Composable
fun GlassmorphicCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    borderWidth: Dp = 1.5.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val baseColor = if (isDark) {
        Color(0xFF16161A).copy(alpha = 0.88f)
    } else {
        Color(0xFFF1F5F9).copy(alpha = 0.94f)
    }
    val borderColor = if (isDark) Color.White.copy(alpha = 0.15f) else Color(0xFF334155).copy(alpha = 0.18f)

    val blurEffect = remember {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            android.graphics.RenderEffect.createBlurEffect(
                20f,
                20f,
                android.graphics.Shader.TileMode.CLAMP
            ).asComposeRenderEffect()
        } else {
            null
        }
    }

    Box(
        modifier = modifier
    ) {
        // 1. Blurred background layer
        if (blurEffect != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        renderEffect = blurEffect
                        clip = true
                        shape = RoundedCornerShape(cornerRadius)
                    }
                    .background(baseColor)
            )
        }

        // 2. Crisp overlay layer (shadow + crisp border + crisp background tint)
        Box(
            modifier = Modifier
                .matchParentSize()
                .shadow(
                    elevation = 12.dp,
                    shape = RoundedCornerShape(cornerRadius),
                    ambientColor = Color.Black.copy(alpha = 0.15f),
                    spotColor = Color.Black.copy(alpha = 0.2f)
                )
                .background(
                    color = baseColor,
                    shape = RoundedCornerShape(cornerRadius)
                )
                .border(
                    width = borderWidth,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            borderColor,
                            borderColor.copy(alpha = 0.1f)
                        )
                    ),
                    shape = RoundedCornerShape(cornerRadius)
                )
        )

        // 3. Crisp content layer
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            content()
        }
    }
}

fun fluidicaPlaceholderPalette(seed: Long): Triple<Color, Color, Color> {
    val palettes = listOf(
        Triple(Color(0xFF28F0DD), Color(0xFF0A85A8), Color(0xFF04222E)), // Cyan / Teal
        Triple(Color(0xFFB196FF), Color(0xFF5A45C2), Color(0xFF1A1247)), // Violet / Indigo
        Triple(Color(0xFFFFB478), Color(0xFFB55B18), Color(0xFF3E1805)), // Sunset Amber
        Triple(Color(0xFF42F2AA), Color(0xFF0A8A58), Color(0xFF03281A)), // Emerald Mint
        Triple(Color(0xFFFF96C5), Color(0xFF9C3467), Color(0xFF360B20)), // Rose / Magenta
        Triple(Color(0xFFE6C853), Color(0xFF8C6E10), Color(0xFF2B2104)), // Golden Olive
        Triple(Color(0xFF69C5FF), Color(0xFF1766BA), Color(0xFF061E40)), // Sky Blue
        Triple(Color(0xFFDC90FF), Color(0xFF7B33A6), Color(0xFF270C3B))  // Berry Purple
    )
    val index = ((kotlin.math.abs(seed) % palettes.size.toLong()).toInt())
    return palettes[index]
}

@Composable
fun LiquidGlassBackground(content: @Composable BoxScope.() -> Unit) {
    val backgroundColor = MaterialTheme.colorScheme.background
    val isDark = backgroundColor.luminance() < 0.5f
    val primaryColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            // Subtle ambient top-right atmospheric glow keeping lists crisp and clean
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = if (isDark) 0.10f else 0.08f),
                        Color.Transparent
                    ),
                    center = androidx.compose.ui.geometry.Offset(width * 0.78f, height * 0.06f),
                    radius = width * 0.65f
                )
            )
        }

        content()
    }
}

@Composable
fun GlassmorphicAlbumArt(
    albumId: Long,
    isDemo: Boolean,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    amplitude: Float = 0f,
    cornerRadius: Dp = FluidicaRadius.Base
) {
    if (isPlaying) {
        PlayingGlassmorphicAlbumArt(albumId, isDemo, modifier, amplitude, cornerRadius)
    } else {
        StaticGlassmorphicAlbumArt(albumId, isDemo, modifier, cornerRadius)
    }
}

@Composable
fun PlayingGlassmorphicAlbumArt(
    albumId: Long,
    isDemo: Boolean,
    modifier: Modifier = Modifier,
    amplitude: Float = 0f,
    cornerRadius: Dp = FluidicaRadius.Base
) {
    val context = LocalContext.current
    var artSource by remember(albumId) { mutableStateOf<Any?>(null) }

    LaunchedEffect(albumId) {
        if (albumId > 0) {
            val localArtFile = java.io.File(context.filesDir, "downloads/art_${albumId}.jpg")
            val hasLocalArt = withContext(Dispatchers.IO) { localArtFile.exists() }
            artSource = if (hasLocalArt) {
                localArtFile
            } else {
                ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId)
            }
        } else {
            artSource = null
        }
    }

    val artModel = remember(artSource, context) {
        if (artSource == null) {
            null
        } else {
            ImageRequest.Builder(context)
                .data(artSource)
                .crossfade(true)
                .build()
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "album_rotation_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val currentScale = pulseScale + amplitude * 0.04f
    val glowScale = 1.0f + amplitude * 0.2f
    val glowAlpha = (0.22f + amplitude * 0.6f).coerceAtMost(0.85f)
    val (orbBright, orbMid, orbDark) = remember(albumId) {
        fluidicaPlaceholderPalette(albumId)
    }
    val painter = rememberAsyncImagePainter(model = artModel)
    val hasEmbeddedArt = artModel != null && painter.state is AsyncImagePainter.State.Success
    val shape = RoundedCornerShape(cornerRadius)

    Box(contentAlignment = Alignment.Center, modifier = modifier) {
        if (amplitude > 0.02f) {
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
                        shape = shape
                    )
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = currentScale
                    scaleY = currentScale
                }
                .clip(shape)
                .drawBehind {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(orbBright, orbMid, orbDark),
                            center = androidx.compose.ui.geometry.Offset(size.width * 0.28f, size.height * 0.25f),
                            radius = size.maxDimension * 1.15f
                        )
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            if (!hasEmbeddedArt) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = "Music Placeholder Icon",
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.fillMaxSize(0.45f)
                )
            }

            if (artModel != null) {
                Image(
                    painter = painter,
                    contentDescription = "Album Cover",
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
fun StaticGlassmorphicAlbumArt(
    albumId: Long,
    isDemo: Boolean,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = FluidicaRadius.Base
) {
    val context = LocalContext.current
    var artSource by remember(albumId) { mutableStateOf<Any?>(null) }

    LaunchedEffect(albumId) {
        if (albumId > 0) {
            val localArtFile = java.io.File(context.filesDir, "downloads/art_${albumId}.jpg")
            val hasLocalArt = withContext(Dispatchers.IO) { localArtFile.exists() }
            artSource = if (hasLocalArt) {
                localArtFile
            } else {
                ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId)
            }
        } else {
            artSource = null
        }
    }

    val artModel = remember(artSource, context) {
        if (artSource == null) {
            null
        } else {
            ImageRequest.Builder(context)
                .data(artSource)
                .crossfade(true)
                .build()
        }
    }

    val (orbBright, orbMid, orbDark) = remember(albumId) {
        fluidicaPlaceholderPalette(albumId)
    }
    val painter = rememberAsyncImagePainter(model = artModel)
    val hasEmbeddedArt = artModel != null && painter.state is AsyncImagePainter.State.Success

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(orbBright, orbMid, orbDark),
                        center = androidx.compose.ui.geometry.Offset(size.width * 0.28f, size.height * 0.25f),
                        radius = size.maxDimension * 1.15f
                    )
                )
            },
        contentAlignment = Alignment.Center
    ) {
        if (!hasEmbeddedArt) {
            Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = "Music",
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.fillMaxSize(0.45f)
            )
        }

        if (artModel != null) {
            Image(
                painter = painter,
                contentDescription = "Album Cover",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (hasEmbeddedArt) 1f else 0f)
            )
        }
    }
}

@Composable
fun ConsistentLoadingSpinner(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = color.copy(alpha = 0.2f),
    strokeWidth: Dp = 3.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "spinner_rotation")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    Canvas(modifier = modifier) {
        val strokeWidthPx = strokeWidth.toPx()
        drawArc(
            color = trackColor,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeWidthPx)
        )
        drawArc(
            color = color,
            startAngle = rotation,
            sweepAngle = 100f,
            useCenter = false,
            style = androidx.compose.ui.graphics.drawscope.Stroke(
                width = strokeWidthPx,
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
        )
    }
}

@Composable
fun CircularProgressIndicatorSpinner(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "spinner_rotation")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    Canvas(modifier = modifier) {
        val strokeWidth = 3.dp.toPx()
        drawArc(
            color = Color.White.copy(alpha = 0.2f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeWidth)
        )
        drawArc(
            color = Color.White,
            startAngle = rotation,
            sweepAngle = 100f,
            useCenter = false,
            style = androidx.compose.ui.graphics.drawscope.Stroke(
                width = strokeWidth,
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
        )
    }
}

@Composable
fun rememberLiquidFlingBehavior(): FlingBehavior {
    val decay = androidx.compose.animation.core.exponentialDecay<Float>(
        frictionMultiplier = 0.75f,
        absVelocityThreshold = 0.1f
    )
    return remember(decay) {
        object : FlingBehavior {
            override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
                var remainingVelocity = initialVelocity
                if (java.lang.Math.abs(initialVelocity) > 1f) {
                    var lastValue = 0f
                    androidx.compose.animation.core.AnimationState(
                        initialValue = 0f,
                        initialVelocity = initialVelocity
                    ).animateDecay(decay) {
                        val delta = value - lastValue
                        val consumed = scrollBy(delta)
                        lastValue = value
                        remainingVelocity = velocity
                        if (java.lang.Math.abs(delta - consumed) > 0.5f) {
                            cancelAnimation()
                        }
                    }
                }
                return remainingVelocity
            }
        }
    }
}

fun shareTrack(context: android.content.Context, song: SongEntity) {
    try {
        val sendIntent = android.content.Intent().apply {
            action = android.content.Intent.ACTION_SEND
            putExtra(android.content.Intent.EXTRA_TEXT, "Listening to '${song.title}' by ${song.artist} on Fluidica!")
            type = "text/plain"
        }
        val shareIntent = android.content.Intent.createChooser(sendIntent, "Share Track")
        context.startActivity(shareIntent)
    } catch (e: Exception) {
        e.printStackTrace()
    }
}

@Composable
fun DevicePickerBottomSheet(
    onDismiss: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = false, onClick = {})
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.85f else 0.7f),
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                    ),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = FluidicaTheme.colors.surface.copy(alpha = 0.98f)
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(bottom = 24.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(vertical = 12.dp)
                            .width(36.dp)
                            .height(4.dp)
                            .background(
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(100)
                            )
                    )

                    Text(
                        text = "Connect to a device",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(vertical = 8.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Devices,
                            contentDescription = "Active Device",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "This phone",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )
                            Text(
                                text = "High-Fidelity Audio Output",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No other devices found on this network",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                            .clip(RoundedCornerShape(FluidicaRadius.Base))
                            .background(MaterialTheme.colorScheme.secondary)
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(FluidicaRadius.Base)
                            )
                            .clickable { }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bluetooth,
                            contentDescription = "Bluetooth",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Find Bluetooth devices",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PlayerQueueBottomSheet(
    viewModel: MusicViewModel,
    onDismiss: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val queue by viewModel.queue.collectAsStateWithLifecycle()
    val currentIndex by viewModel.currentIndex.collectAsStateWithLifecycle()
    val sleepTimer by viewModel.sleepTimer.collectAsStateWithLifecycle()
    val isShuffleEnabled by viewModel.isShuffleEnabled.collectAsStateWithLifecycle()
    val allSongs by viewModel.songs.collectAsStateWithLifecycle()

    val currentSong = if (currentIndex in queue.indices) {
        val raw = queue[currentIndex]
        allSongs.find { it.id == raw.id } ?: raw
    } else {
        null
    }
    val upcomingSongs = remember(queue, currentIndex, allSongs) {
        if (currentIndex in queue.indices) {
            queue.subList(currentIndex + 1, queue.size).map { raw ->
                allSongs.find { it.id == raw.id } ?: raw
            }
        } else {
            emptyList()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.85f)
                    .clickable(enabled = false, onClick = {})
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.85f else 0.7f),
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                    ),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = FluidicaTheme.colors.surface.copy(alpha = 0.98f)
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .padding(bottom = 16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(vertical = 12.dp)
                            .width(36.dp)
                            .height(4.dp)
                            .background(
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(100)
                            )
                    )

                    Text(
                        text = "Play Queue",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(bottom = 12.dp)
                    )

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 20.dp)
                    ) {
                        item {
                            Text(
                                text = "Now Playing",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }

                        if (currentSong != null) {
                            item {
                                FluidicaSongRow(
                                    song = currentSong,
                                    isActive = true,
                                    isPlaying = viewModel.playbackState.collectAsStateWithLifecycle().value is PlaybackState.Playing,
                                    onClick = {},
                                    onFavoriteClick = { viewModel.toggleFavorite(currentSong.id) },
                                    onMoreClick = {},
                                    horizontalPadding = 0.dp
                                )
                            }
                        }

                        item {
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = if (isShuffleEnabled) "Shuffling from:" else "Next In Queue",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }

                        if (upcomingSongs.isEmpty()) {
                            item {
                                Text(
                                    text = "No upcoming tracks in queue",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 16.dp)
                                )
                            }
                        } else {
                            itemsIndexed(upcomingSongs) { relIndex, song ->
                                val actualIndex = currentIndex + 1 + relIndex
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    GlassmorphicAlbumArt(
                                        albumId = song.albumId,
                                        isDemo = song.isDemo,
                                        isPlaying = false,
                                        cornerRadius = 8.dp,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = song.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${song.artist} · ${song.album}",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (relIndex > 0) {
                                            IconButton(
                                                onClick = {
                                                    viewModel.moveQueueItem(actualIndex, actualIndex - 1)
                                                },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ArrowUpward,
                                                    contentDescription = "Move Up",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        if (relIndex < upcomingSongs.lastIndex) {
                                            IconButton(
                                                onClick = {
                                                    viewModel.moveQueueItem(actualIndex, actualIndex + 1)
                                                },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ArrowDownward,
                                                    contentDescription = "Move Down",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                viewModel.removeFromQueue(actualIndex)
                                            },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Remove from Queue",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Button(
                            onClick = { viewModel.toggleShuffle() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isShuffleEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                contentColor = if (isShuffleEnabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            ),
                            shape = RoundedCornerShape(FluidicaRadius.Base),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Shuffle,
                                    contentDescription = "Shuffle",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isShuffleEnabled) "Shuffle On" else "Shuffle Off",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }

                        var showTimerSubMenu by remember { mutableStateOf(false) }
                        Button(
                            onClick = { showTimerSubMenu = !showTimerSubMenu },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (sleepTimer != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                contentColor = if (sleepTimer != null) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            ),
                            shape = RoundedCornerShape(FluidicaRadius.Base),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Timer,
                                    contentDescription = "Timer",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = sleepTimer?.label() ?: "Sleep Timer",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }

                        SleepTimerMenu(
                            expanded = showTimerSubMenu,
                            onDismiss = { showTimerSubMenu = false },
                            onSelect = { viewModel.setSleepTimer(it) },
                            modifier = Modifier.background(FluidicaTheme.colors.surface)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EditSongInfoDialog(
    song: SongEntity,
    onDismiss: () -> Unit,
    onConfirm: (SongEntity) -> Unit
) {
    var title by remember { mutableStateOf(song.title) }
    var artist by remember { mutableStateOf(song.artist) }
    var album by remember { mutableStateOf(song.album) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Edit Song Info",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = artist,
                    onValueChange = { artist = it },
                    label = { Text("Artist") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = album,
                    onValueChange = { album = it },
                    label = { Text("Album") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(song.copy(title = title, artist = artist, album = album))
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        modifier = Modifier.clip(RoundedCornerShape(20.dp))
    )
}

@Composable
fun SongSortDialog(
    activeSort: SongSortOrder,
    onDismiss: () -> Unit,
    onSortSelect: (SongSortOrder) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Sort Songs By",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SongSortOption(
                    title = "Date Added",
                    isSelected = activeSort == SongSortOrder.DATE_ADDED,
                    onClick = {
                        onSortSelect(SongSortOrder.DATE_ADDED)
                    }
                )
                SongSortOption(
                    title = "Name (A–Z)",
                    isSelected = activeSort == SongSortOrder.NAME,
                    onClick = {
                        onSortSelect(SongSortOrder.NAME)
                    }
                )
                SongSortOption(
                    title = "Artist",
                    isSelected = activeSort == SongSortOrder.ARTIST,
                    onClick = {
                        onSortSelect(SongSortOrder.ARTIST)
                    }
                )
                SongSortOption(
                    title = "Times Played",
                    isSelected = activeSort == SongSortOrder.PLAY_COUNT,
                    onClick = {
                        onSortSelect(SongSortOrder.PLAY_COUNT)
                    }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
        modifier = Modifier.clip(RoundedCornerShape(20.dp))
    )
}

@Composable
fun SongSortOption(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        )
        if (isSelected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Selected",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

