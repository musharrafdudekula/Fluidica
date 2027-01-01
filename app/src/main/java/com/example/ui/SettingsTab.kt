package com.example.ui

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Slideshow
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.GrooveGame
import com.example.HapticStrength
import com.example.MusicTab
import com.example.MusicViewModel
import com.example.rememberLiquidFlingBehavior
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DarkPrimary
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.FluidicaFullShape
import com.example.ui.theme.FluidicaRadius
import com.example.ui.theme.FluidicaTheme
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LightPrimary
import com.example.ui.theme.MintAccent
import com.example.ui.theme.RoseAccent
import com.example.ui.theme.isSystemInDarkTheme

private enum class SettingsPage(val title: String) {
    MAIN("Settings"),
    CROSSFADE("Crossfade"),
    EQUALIZER("Equalizer")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsTab(
    viewModel: MusicViewModel,
    onScanClick: () -> Unit = { viewModel.scanFiles() },
    onBackUpPlaylists: () -> Unit = {},
    onRestorePlaylists: () -> Unit = {},
    onOpenGroove: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val themePreset by viewModel.themePreset.collectAsStateWithLifecycle()
    val customPrimary by viewModel.customPrimary.collectAsStateWithLifecycle()
    val customSecondary by viewModel.customSecondary.collectAsStateWithLifecycle()
    val customBackground by viewModel.customBackground.collectAsStateWithLifecycle()
    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val followSystemTheme by viewModel.followSystemTheme.collectAsStateWithLifecycle()

    val eqEnabled by viewModel.equalizerEnabled.collectAsStateWithLifecycle()
    val eqPreset by viewModel.equalizerPreset.collectAsStateWithLifecycle()
    val eqAvailable by viewModel.equalizerAvailable.collectAsStateWithLifecycle()
    val isFade by viewModel.isFadeEnabled.collectAsStateWithLifecycle()
    val crossfadeDuration by viewModel.crossfadeDuration.collectAsStateWithLifecycle()
    val isSmartShuffleEnabled by viewModel.isSmartShuffleEnabled.collectAsStateWithLifecycle()
    val isNormalizationEnabled by viewModel.volumeNormalizationEnabled.collectAsStateWithLifecycle()
    val isDynamicThemeEnabled by viewModel.dynamicThemeEnabled.collectAsStateWithLifecycle()

    val songs by viewModel.songs.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val hasUnreadNotifications by viewModel.hasUnreadNotifications.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()
    val primaryColor = MaterialTheme.colorScheme.primary
    val isMaterialYouSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val materialYouPreviewColor = if (isMaterialYouSupported) {
        if (isDark) dynamicDarkColorScheme(context).primary else dynamicLightColorScheme(context).primary
    } else {
        primaryColor
    }

    val customPlaylists by viewModel.customPlaylists.collectAsStateWithLifecycle()
    val localTrackCount = remember(songs) { songs.count { !it.isDemo } }

    // Starts on the main page each time Settings is opened
    var page by remember { mutableStateOf(SettingsPage.MAIN) }
    val mainListState = rememberLazyListState()
    BackHandler(enabled = page != SettingsPage.MAIN) { page = SettingsPage.MAIN }

    var showClearStorageDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showRequestFeatureSheet by remember { mutableStateOf(false) }

    var inputPrimary by remember(customPrimary) {
        mutableStateOf(String.format("#%06X", (0xFFFFFF and customPrimary)))
    }
    var inputSecondary by remember(customSecondary) {
        mutableStateOf(String.format("#%06X", (0xFFFFFF and customSecondary)))
    }
    var inputBackground by remember(customBackground) {
        mutableStateOf(String.format("#%06X", (0xFFFFFF and customBackground)))
    }

    var showCustomCreator by remember { mutableStateOf(themePreset == "Custom Design") }
    LaunchedEffect(themePreset) {
        if (themePreset == "Custom Design") {
            showCustomCreator = true
        }
    }

    // Dialog: Clear Imported Tracks Cache
    if (showClearStorageDialog) {
        AlertDialog(
            onDismissRequest = { showClearStorageDialog = false },
            title = {
                Text(
                    text = "Clear cached library?",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    text = "Removes scanned local and imported entries from Fluidica's database. The demo tracks come back, and audio files on your phone are untouched.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearScannedSongs()
                        showClearStorageDialog = false
                    },
                    shape = FluidicaFullShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text("Clear", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearStorageDialog = false }) {
                    Text("Cancel")
                }
            },
            shape = RoundedCornerShape(FluidicaRadius.Base)
        )
    }

    if (showRequestFeatureSheet) {
        RequestFeatureSheet(
            onSend = viewModel::sendFeatureRequest,
            onDismiss = { showRequestFeatureSheet = false }
        )
    }

    // Dialog: About Fluidica
    if (showAboutDialog) {
        var versionTaps by remember { mutableStateOf(0) }
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = {
                Text(
                    text = "About Fluidica",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Fluidica · Version ${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        // Hidden on purpose: nothing shows that this opens a game
                        modifier = Modifier
                            .pointerInput(Unit) {
                                detectTapGestures {
                                    versionTaps++
                                    viewModel.triggerHaptic(HapticStrength.LIGHT)
                                    if (versionTaps >= GrooveGame.SECRET_TAPS) {
                                        showAboutDialog = false
                                        onOpenGroove()
                                    }
                                }
                            }
                            .testTag("about_version")
                    )
                    Text(
                        text = "Lightweight offline and direct-link music player featuring 5-band hardware EQ, volume normalization, crossfade transitions, synced lyrics, and Material You theming.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("Close", fontWeight = FontWeight.Bold)
                }
            },
            shape = RoundedCornerShape(FluidicaRadius.Base)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        // Subtle radial ambient matching the rest of Fluidica
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = if (isDark) 0.11f else 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.06f),
                    radius = size.width * 0.68f
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Minimal Left-Aligned Header matching mockup (< Settings)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .padding(top = 8.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (page == SettingsPage.MAIN) viewModel.goBackFromSettings() else page = SettingsPage.MAIN
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Go Back",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                Text(
                    text = page.title,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                )
            }

            when (page) {
                SettingsPage.MAIN -> Unit
                SettingsPage.CROSSFADE -> CrossfadeSettings(viewModel)
                SettingsPage.EQUALIZER -> EqualizerSettings(viewModel)
            }
            if (page == SettingsPage.MAIN) LazyColumn(
                state = mainListState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = 20.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                ),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                flingBehavior = rememberLiquidFlingBehavior()
            ) {
                // SECTION 1: PLAYBACK
                item(key = "settings_section_playback") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SettingsGroupLabel("PLAYBACK")

                        SettingsGroupCard {
                            SettingsGroupNavRow(
                                icon = Icons.Outlined.MusicNote,
                                title = "Crossfade",
                                subtitle = if (isFade) "$crossfadeDuration seconds" else "Off",
                                onClick = { page = SettingsPage.CROSSFADE },
                                modifier = Modifier.testTag("settings_crossfade_row")
                            )

                            GroupRowDivider()

                            SettingsGroupNavRow(
                                icon = Icons.Outlined.GraphicEq,
                                title = "Equalizer",
                                subtitle = when {
                                    !eqAvailable -> "Not available on this phone"
                                    eqEnabled -> eqPreset
                                    else -> "Off"
                                },
                                onClick = { page = SettingsPage.EQUALIZER },
                                modifier = Modifier.testTag("settings_equalizer_row")
                            )

                            GroupRowDivider()

                            // Volume normalization
                            SettingsGroupSwitchRow(
                                icon = Icons.AutoMirrored.Outlined.VolumeUp,
                                title = "Volume normalization",
                                subtitle = "Adds a small 3 dB boost to every song",
                                checked = isNormalizationEnabled,
                                onCheckedChange = { viewModel.toggleVolumeNormalization() },
                                switchTestTag = "settings_normalization_switch"
                            )

                            GroupRowDivider()

                            // Weighted shuffle
                            SettingsGroupSwitchRow(
                                icon = Icons.Default.Shuffle,
                                title = "Weighted shuffle",
                                subtitle = "Favor frequently played & genre matches",
                                checked = isSmartShuffleEnabled,
                                onCheckedChange = { viewModel.setSmartShuffleEnabled(it) },
                                switchTestTag = "settings_weighted_shuffle_switch"
                            )
                        }
                    }
                }

                // SECTION 2: DOWNLOADS & STORAGE
                item(key = "settings_section_storage") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SettingsGroupLabel("DOWNLOADS & STORAGE")

                        SettingsGroupCard {
                            // Local Library Scan Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 58.dp)
                                    .clickable(enabled = !isScanning) { onScanClick() }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LibraryMusic,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Local library",
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    )
                                    Text(
                                        text = "$localTrackCount local · ${songs.size} total tracks",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isScanning) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    Text(
                                        text = "Scan library",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    )
                                }
                            }

                            GroupRowDivider()

                            SettingsGroupNavRow(
                                icon = Icons.Outlined.Backup,
                                title = "Back up playlists",
                                subtitle = "Save playlists and liked songs to a file",
                                onClick = {
                                    if (customPlaylists.isEmpty() && songs.none { it.isFavorite }) {
                                        android.widget.Toast.makeText(
                                            context,
                                            "Create a playlist or like a song first.",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        onBackUpPlaylists()
                                    }
                                },
                                modifier = Modifier.testTag("settings_backup_row")
                            )

                            GroupRowDivider()

                            SettingsGroupNavRow(
                                icon = Icons.Outlined.Restore,
                                title = "Restore playlists",
                                subtitle = "Add them back from a backup file",
                                onClick = onRestorePlaylists,
                                modifier = Modifier.testTag("settings_restore_row")
                            )

                            GroupRowDivider()

                            // Storage / Clear cache row matching mockup
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 58.dp)
                                    .clickable(enabled = localTrackCount > 0) { showClearStorageDialog = true }
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                                    .alpha(if (localTrackCount > 0) 1f else 0.55f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Storage,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Storage",
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    )
                                    Text(
                                        text = if (localTrackCount > 0) {
                                            "$localTrackCount scanned & imported tracks"
                                        } else {
                                            "No scanned tracks cached"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "Clear cache",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (localTrackCount > 0) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                )
                            }
                        }
                    }
                }

                // SECTION 3: APPEARANCE (3-card Auto / Light / Dark selector matching mockup)
                item(key = "settings_section_appearance") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SettingsGroupLabel("APPEARANCE")

                        SettingsGroupCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ThemeModeTile(
                                        label = "Auto",
                                        icon = Icons.Outlined.Smartphone,
                                        isSelected = followSystemTheme,
                                        onClick = { viewModel.setFollowSystemTheme(true) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_theme_auto")
                                    )
                                    ThemeModeTile(
                                        label = "Light",
                                        icon = Icons.Outlined.WbSunny,
                                        isSelected = !followSystemTheme && !isDarkMode,
                                        onClick = { viewModel.setIsDarkMode(false) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_theme_light")
                                    )
                                    ThemeModeTile(
                                        label = "Dark",
                                        icon = Icons.Outlined.DarkMode,
                                        isSelected = !followSystemTheme && isDarkMode,
                                        onClick = { viewModel.setIsDarkMode(true) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_theme_dark")
                                    )
                                }

                                val appearanceStatus = when {
                                    followSystemTheme -> "Following your phone's setting · currently ${if (isDark) "dark" else "light"}"
                                    isDarkMode -> "Always using dark appearance"
                                    else -> "Always using light appearance"
                                }

                                Text(
                                    text = appearanceStatus,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // SECTION 4: APP
                item(key = "settings_section_app") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SettingsGroupLabel("APP")

                        SettingsGroupCard {
                            // Notifications
                            SettingsGroupNavRow(
                                icon = Icons.Outlined.NotificationsNone,
                                title = "Notifications",
                                subtitle = if (hasUnreadNotifications) "Unread updates available" else null,
                                showBadgeDot = hasUnreadNotifications,
                                onClick = { viewModel.selectTab(MusicTab.NOTIFICATIONS) },
                                modifier = Modifier.testTag("settings_notifications_row")
                            )

                            GroupRowDivider()

                            // Dynamic colours
                            SettingsGroupSwitchRow(
                                icon = Icons.Outlined.Palette,
                                title = "Dynamic colours",
                                subtitle = "Match player to album art",
                                checked = isDynamicThemeEnabled,
                                onCheckedChange = { viewModel.setDynamicThemeEnabled(it) },
                                switchTestTag = "settings_dynamic_color_switch"
                            )

                            GroupRowDivider()

                            // Accent Theme & Material You Wallpaper Theme
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Wallpaper,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Accent theme",
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        )
                                        Text(
                                            text = if (themePreset == "Material You") {
                                                if (isMaterialYouSupported) {
                                                    "Material You · Matches phone wallpaper"
                                                } else {
                                                    "Requires Android 12+"
                                                }
                                            } else {
                                                themePreset
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                val builtInThemes = remember(isDark) {
                                    listOf(
                                        "Emerald Aurora" to EmeraldAccent,
                                        "Crimson Rose" to RoseAccent,
                                        "Sunset Amber" to AmberAccent,
                                        "Ocean Cyan" to CyanAccent,
                                        "Midnight Neon" to DarkPrimary,
                                        "Nordic Mint" to MintAccent,
                                        "Retro Gold" to GoldAccent
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FluidicaThemeChip(
                                        label = "Fluidica Teal",
                                        swatchColor = if (isDark) DarkPrimary else LightPrimary,
                                        isSelected = themePreset == "Fluidica Teal" && !showCustomCreator,
                                        onClick = {
                                            viewModel.setThemePreset("Fluidica Teal")
                                            showCustomCreator = false
                                        }
                                    )

                                    FluidicaThemeChip(
                                        label = "Material You",
                                        swatchColor = materialYouPreviewColor,
                                        leadingIcon = Icons.Default.Wallpaper,
                                        showSwatch = true,
                                        isSelected = themePreset == "Material You" && !showCustomCreator,
                                        modifier = Modifier.testTag("theme_preset_material_you"),
                                        onClick = {
                                            viewModel.setThemePreset("Material You")
                                            showCustomCreator = false
                                        }
                                    )

                                    builtInThemes.forEach { (preset, swatchColor) ->
                                        FluidicaThemeChip(
                                            label = preset,
                                            swatchColor = swatchColor,
                                            isSelected = themePreset == preset && !showCustomCreator,
                                            onClick = {
                                                viewModel.setThemePreset(preset)
                                                showCustomCreator = false
                                            }
                                        )
                                    }

                                    FluidicaThemeChip(
                                        label = "Custom",
                                        swatchColor = Color(customPrimary),
                                        leadingIcon = Icons.Default.Palette,
                                        isSelected = showCustomCreator,
                                        onClick = {
                                            viewModel.setThemePreset("Custom Design")
                                            showCustomCreator = !showCustomCreator || themePreset != "Custom Design"
                                        }
                                    )
                                }

                                AnimatedVisibility(
                                    visible = showCustomCreator,
                                    enter = expandVertically() + fadeIn(),
                                    exit = shrinkVertically() + fadeOut()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp)
                                            .padding(top = 12.dp)
                                            .clip(RoundedCornerShape(FluidicaRadius.Base))
                                            .background(MaterialTheme.colorScheme.secondary.copy(alpha = if (isDark) 0.65f else 0.55f))
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "Custom Color Builder",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        )

                                        ColorInputRow(
                                            label = "Primary Accent",
                                            value = inputPrimary,
                                            currentColor = Color(customPrimary),
                                            onValueChange = { hex ->
                                                inputPrimary = hex
                                                parseHexColor(hex)?.let { viewModel.setCustomPrimary(it.toArgb()) }
                                            }
                                        )

                                        ColorInputRow(
                                            label = "Secondary Accent",
                                            value = inputSecondary,
                                            currentColor = Color(customSecondary),
                                            onValueChange = { hex ->
                                                inputSecondary = hex
                                                parseHexColor(hex)?.let { viewModel.setCustomSecondary(it.toArgb()) }
                                            }
                                        )

                                        ColorInputRow(
                                            label = "Background Tint",
                                            value = inputBackground,
                                            currentColor = Color(customBackground),
                                            onValueChange = { hex ->
                                                inputBackground = hex
                                                parseHexColor(hex)?.let { viewModel.setCustomBackground(it.toArgb()) }
                                            }
                                        )

                                        val swatches = listOf(
                                            Triple(0xFF009891, 0xFF00E3D1, 0xFF060A0D),
                                            Triple(0xFFF43F5E, 0xFFFDA4AF, 0xFF0F0C0E),
                                            Triple(0xFF10B981, 0xFF6EE7B7, 0xFF060D0B),
                                            Triple(0xFFF59E0B, 0xFFFCD34D, 0xFF0F0E0A),
                                            Triple(0xFF06B6D4, 0xFF67E8F9, 0xFF080C0E)
                                        )

                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            swatches.forEach { (p, s, b) ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(b))
                                                        .border(2.dp, Color(p), CircleShape)
                                                        .clickable {
                                                            viewModel.setCustomPrimary(p.toInt())
                                                            viewModel.setCustomSecondary(s.toInt())
                                                            viewModel.setCustomBackground(b.toInt())
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(14.dp)
                                                            .clip(CircleShape)
                                                            .background(Color(s))
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            GroupRowDivider()

                            // Request a feature
                            SettingsGroupNavRow(
                                icon = Icons.Outlined.Lightbulb,
                                title = "Request a feature",
                                subtitle = "Send your idea to the developer",
                                onClick = { showRequestFeatureSheet = true },
                                modifier = Modifier.testTag("settings_request_feature_row")
                            )

                            GroupRowDivider()

                            // App tour
                            SettingsGroupNavRow(
                                icon = Icons.Outlined.Slideshow,
                                title = "App tour",
                                subtitle = "See how Fluidica works",
                                onClick = { viewModel.showTour() },
                                modifier = Modifier.testTag("settings_tour_row")
                            )

                            GroupRowDivider()

                            // What's new
                            SettingsGroupNavRow(
                                icon = Icons.Outlined.NewReleases,
                                title = "What's new",
                                subtitle = "Changes in version ${BuildConfig.VERSION_NAME}",
                                onClick = { viewModel.showWhatsNew() },
                                modifier = Modifier.testTag("settings_whats_new_row")
                            )

                            GroupRowDivider()

                            // About Fluidica
                            SettingsGroupNavRow(
                                icon = Icons.Outlined.Info,
                                title = "About Fluidica",
                                subtitle = "Version ${BuildConfig.VERSION_NAME}",
                                onClick = { showAboutDialog = true },
                                modifier = Modifier.testTag("settings_about_row")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SettingsGroupLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 11.sp,
            letterSpacing = 1.2.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
internal fun SettingsGroupCard(
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(FluidicaTheme.colors.card)
            .border(
                width = if (isDark) 0.75.dp else 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.45f else 0.75f),
                shape = shape
            ),
        content = content
    )
}

@Composable
internal fun GroupRowDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.padding(horizontal = 16.dp),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    )
}

@Composable
internal fun SettingsGroupSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    switchTestTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .alpha(if (enabled) 1f else 0.55f),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        FluidicaSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = if (switchTestTag != null) Modifier.testTag(switchTestTag) else Modifier
        )
    }
}

@Composable
private fun SettingsGroupNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    showBadgeDot: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (showBadgeDot) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ThemeModeTile(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val tileShape = RoundedCornerShape(14.dp)
    val bgColor = if (isSelected) {
        MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.12f else 0.10f)
    } else {
        MaterialTheme.colorScheme.secondary.copy(alpha = if (isDark) 0.72f else 0.85f)
    }
    val borderColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        Color.Transparent
    }
    val contentTint = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = modifier
            .heightIn(min = 84.dp)
            .clip(tileShape)
            .background(bgColor, tileShape)
            .border(
                width = if (isSelected) 1.5.dp else 0.dp,
                color = borderColor,
                shape = tileShape
            )
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentTint,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        )
    }
}

@Composable
private fun FluidicaThemeChip(
    label: String,
    swatchColor: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    showSwatch: Boolean = leadingIcon == null
) {
    val bgColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.secondary
    }
    val contentColor = if (isSelected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = modifier
            .heightIn(min = 36.dp)
            .clip(FluidicaFullShape)
            .background(bgColor, shape = FluidicaFullShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp)
            )
        }
        if (showSwatch) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(swatchColor)
                    .border(
                        width = 1.dp,
                        color = contentColor.copy(alpha = if (isSelected) 0.7f else 0.25f),
                        shape = CircleShape
                    )
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = contentColor
            ),
            maxLines = 1
        )
    }
}

@Composable
fun ColorInputRow(
    label: String,
    value: String,
    currentColor: Color,
    onValueChange: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
                value = value,
                onValueChange = { input ->
                    if (input.length <= 7 && (input.isEmpty() || input.startsWith("#"))) {
                        onValueChange(input)
                    }
                },
                placeholder = { Text("#009891", style = MaterialTheme.typography.labelSmall) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Done
                ),
                textStyle = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedContainerColor = FluidicaTheme.colors.card,
                    unfocusedContainerColor = FluidicaTheme.colors.card
                ),
                shape = RoundedCornerShape(FluidicaRadius.Base),
                modifier = Modifier.fillMaxWidth(0.88f)
            )
        }

        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(currentColor)
                .border(2.dp, MaterialTheme.colorScheme.outline, CircleShape)
        )
    }
}

private fun parseHexColor(hex: String): Color? {
    val cleanHex = hex.trim().replace("#", "")
    if (cleanHex.length != 6) return null
    return try {
        Color(android.graphics.Color.parseColor("#$cleanHex"))
    } catch (_: Exception) {
        null
    }
}

@Composable
fun FluidicaSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 3.dp,
        animationSpec = spring(dampingRatio = 0.78f),
        label = "fluidicaSwitchOffset"
    )

    val trackColor = if (checked) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.secondary
    }
    val thumbColor = if (checked) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(FluidicaFullShape)
            .clickable(enabled = enabled) { onCheckedChange(!checked) },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(46.dp)
                .height(26.dp)
                .clip(FluidicaFullShape)
                .background(trackColor)
                .border(
                    width = 1.dp,
                    color = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    shape = FluidicaFullShape
                ),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(20.dp)
                    .shadow(elevation = if (checked) 2.dp else 1.dp, shape = CircleShape)
                    .clip(CircleShape)
                    .background(thumbColor)
            )
        }
    }
}
