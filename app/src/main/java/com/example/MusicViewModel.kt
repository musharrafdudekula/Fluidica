package com.example

import android.app.Application
import android.os.Vibrator
import android.os.VibrationEffect
import android.os.Build
import android.content.Context
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AppNotification(
    val id: String = java.util.UUID.randomUUID().toString(),
    val message: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val isUnread: Boolean = true
)

sealed class LyricsState {
    object Idle : LyricsState()
    object Loading : LyricsState()
    data class Success(val lyrics: String) : LyricsState()
    data class Error(val message: String) : LyricsState()
}

enum class MusicTab {
    HOME,
    SEARCH,
    LIBRARY,
    NOW_PLAYING,
    SETTINGS,
    NOTIFICATIONS,
    DOWNLOADER
}

enum class HapticStrength {
    LIGHT,
    MEDIUM,
    HEAVY,
    SUCCESS,
    ERROR,
    SELECTION
}

enum class SongSortOrder(val label: String) {
    DATE_ADDED("Date added"),
    NAME("Name (A–Z)"),
    ARTIST("Artist"),
    PLAY_COUNT("Times played")
}

class MusicViewModel(application: Application) : AndroidViewModel(application) {
    private val hapticContext = application

    private val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vibratorManager = hapticContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? android.os.VibratorManager
        vibratorManager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        hapticContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val _hapticEvents = MutableSharedFlow<HapticStrength>(extraBufferCapacity = 64)
    val hapticEvents = _hapticEvents.asSharedFlow()

    fun triggerHaptic(strength: HapticStrength) {
        _hapticEvents.tryEmit(strength)
        try {
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val effect = when (strength) {
                        HapticStrength.LIGHT -> VibrationEffect.createOneShot(10, VibrationEffect.DEFAULT_AMPLITUDE)
                        HapticStrength.MEDIUM -> VibrationEffect.createOneShot(28, VibrationEffect.DEFAULT_AMPLITUDE)
                        HapticStrength.HEAVY -> VibrationEffect.createOneShot(45, VibrationEffect.DEFAULT_AMPLITUDE)
                        HapticStrength.SUCCESS -> VibrationEffect.createWaveform(longArrayOf(0, 30, 80, 40), intArrayOf(0, 180, 0, 220), -1)
                        HapticStrength.ERROR -> VibrationEffect.createWaveform(longArrayOf(0, 40, 60, 40, 60, 40), intArrayOf(0, 255, 0, 255, 0, 255), -1)
                        HapticStrength.SELECTION -> VibrationEffect.createOneShot(6, 120)
                    }
                    vibrator.vibrate(effect)
                } else {
                    @Suppress("DEPRECATION")
                    when (strength) {
                        HapticStrength.LIGHT -> vibrator.vibrate(10)
                        HapticStrength.MEDIUM -> vibrator.vibrate(28)
                        HapticStrength.HEAVY -> vibrator.vibrate(45)
                        HapticStrength.SUCCESS -> vibrator.vibrate(longArrayOf(0, 30, 80, 40), -1)
                        HapticStrength.ERROR -> vibrator.vibrate(longArrayOf(0, 40, 60, 40, 60, 40), -1)
                        HapticStrength.SELECTION -> vibrator.vibrate(6)
                    }
                }
            }
        } catch (e: Exception) {
            // Suppress error if vibrator fails/is unavailable
        }
    }

    private val database: AppDatabase by lazy {
        Room.databaseBuilder(
            application,
            AppDatabase::class.java,
            "liquid_music_db"
        ).addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3, AppDatabase.MIGRATION_3_4)
         .fallbackToDestructiveMigration().build()
    }

    private val repository: MusicRepository by lazy {
        MusicRepository(application, database.songDao())
    }

    private val audioPlayerManager: AudioPlayerManager by lazy {
        AudioPlayerManager(application)
    }

    private val queueStore = QueueStore(application)
    private val songFileEditor = SongFileEditor(application)

    private val welcomeStore = WelcomeStore(application)
    private val _welcomeScreen = MutableStateFlow(
        WelcomeStore.screenAtLaunch(welcomeStore.lastSeenVersion, BuildConfig.VERSION_CODE)
    )
    val welcomeScreen: StateFlow<WelcomeScreen> = _welcomeScreen.asStateFlow()

    /** Only the changes the user has not seen yet, or everything when opened from Settings. */
    var releaseNotesToShow: List<ReleaseNote> = ReleaseNotes.since(welcomeStore.lastSeenVersion)
        private set

    fun showTour() {
        _welcomeScreen.value = WelcomeScreen.TOUR
    }

    fun showWhatsNew() {
        releaseNotesToShow = ReleaseNotes.all
        _welcomeScreen.value = WelcomeScreen.WHATS_NEW
    }

    fun closeWelcomeScreen() {
        welcomeStore.markSeen(BuildConfig.VERSION_CODE)
        _welcomeScreen.value = WelcomeScreen.NONE
    }

    // Used by the headset, lock screen and notification
    private val playbackControls = object : PlaybackControls {
        override fun play() = audioPlayerManager.playOrResume()
        override fun pause() = audioPlayerManager.pause()
        override fun next() = audioPlayerManager.playNext()
        override fun previous() = audioPlayerManager.playPrevious()
        override fun seekTo(positionMs: Long) = this@MusicViewModel.seekTo(positionMs)
        override fun toggleFavorite() {
            val songId = when (val state = playbackState.value) {
                is PlaybackState.Playing -> state.song.id
                is PlaybackState.Paused -> state.song.id
                else -> return
            }
            this@MusicViewModel.toggleFavorite(songId)
        }
    }

    private val playbackSession: PlaybackSession by lazy {
        PlaybackSession(application, playbackControls)
    }

    // State flows from audio player
    val playbackState: StateFlow<PlaybackState> = audioPlayerManager.playbackState
    val currentPosition: StateFlow<Long> = audioPlayerManager.currentPosition
    val duration: StateFlow<Long> = audioPlayerManager.duration
    val queue: StateFlow<List<SongEntity>> = audioPlayerManager.queue
    val currentIndex: StateFlow<Int> = audioPlayerManager.currentIndex
    val isShuffleEnabled: StateFlow<Boolean> = audioPlayerManager.isShuffleEnabled
    val isSmartShuffleEnabled: StateFlow<Boolean> = audioPlayerManager.isSmartShuffleEnabled
    val repeatMode: StateFlow<RepeatMode> = audioPlayerManager.repeatMode
    val sleepTimer: StateFlow<SleepTimer?> = audioPlayerManager.sleepTimer

    val equalizerEnabled: StateFlow<Boolean> = audioPlayerManager.equalizerEnabled
    val equalizerPreset: StateFlow<String> = audioPlayerManager.equalizerPreset
    val equalizerBands: StateFlow<List<Int>> = audioPlayerManager.equalizerBands
    val equalizerAvailable: StateFlow<Boolean> = audioPlayerManager.equalizerAvailable
    val equalizerMinLevel: StateFlow<Int> = audioPlayerManager.equalizerMinLevel
    val equalizerMaxLevel: StateFlow<Int> = audioPlayerManager.equalizerMaxLevel

    // Custom Saved Presets
    private val _customPresets = MutableStateFlow<Map<String, List<Int>>>(emptyMap())
    val customPresets: StateFlow<Map<String, List<Int>>> = _customPresets.asStateFlow()

    private fun loadCustomPresets() {
        val namesSet = prefs.getStringSet("custom_eq_preset_names", emptySet()) ?: emptySet()
        val presetsMap = mutableMapOf<String, List<Int>>()
        namesSet.forEach { name ->
            val bandsStr = prefs.getString("custom_eq_preset_bands_$name", "") ?: ""
            if (bandsStr.isNotBlank()) {
                val bands = bandsStr.split(",").mapNotNull { it.toIntOrNull() }
                if (bands.size == 5) {
                    presetsMap[name] = bands
                }
            }
        }
        _customPresets.value = presetsMap
    }

    fun saveCustomPreset(name: String) {
        if (name.isBlank()) return
        val currentBands = equalizerBands.value
        val namesSet = prefs.getStringSet("custom_eq_preset_names", emptySet()) ?: emptySet()
        val newNames = namesSet.toMutableSet()
        newNames.add(name)
        
        prefs.edit()
            .putStringSet("custom_eq_preset_names", newNames)
            .putString("custom_eq_preset_bands_$name", currentBands.joinToString(","))
            .apply()
        
        loadCustomPresets()
        setEqualizerPreset(name)
    }

    fun deleteCustomPreset(name: String) {
        val namesSet = prefs.getStringSet("custom_eq_preset_names", emptySet()) ?: emptySet()
        val newNames = namesSet.toMutableSet()
        if (newNames.remove(name)) {
            prefs.edit()
                .putStringSet("custom_eq_preset_names", newNames)
                .remove("custom_eq_preset_bands_$name")
                .apply()
            
            loadCustomPresets()
            if (equalizerPreset.value == name) {
                setEqualizerPreset("Flat")
            }
        }
    }

    // High level virtual adjustments (Bass, Mid, Treble) mapping to the 5 hardware bands
    val bassLevel: StateFlow<Int> = audioPlayerManager.equalizerBands
        .map { list -> list.getOrNull(0) ?: 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val midLevel: StateFlow<Int> = audioPlayerManager.equalizerBands
        .map { list -> list.getOrNull(2) ?: 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val trebleLevel: StateFlow<Int> = audioPlayerManager.equalizerBands
        .map { list -> list.getOrNull(4) ?: 0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun setBassLevel(level: Int) {
        val min = equalizerMinLevel.value
        val max = equalizerMaxLevel.value
        val coerced = level.coerceIn(min, max)
        audioPlayerManager.setEqualizerBand(0, coerced)
        audioPlayerManager.setEqualizerBand(1, coerced)
    }

    fun setMidLevel(level: Int) {
        val min = equalizerMinLevel.value
        val max = equalizerMaxLevel.value
        val coerced = level.coerceIn(min, max)
        audioPlayerManager.setEqualizerBand(2, coerced)
    }

    fun setTrebleLevel(level: Int) {
        val min = equalizerMinLevel.value
        val max = equalizerMaxLevel.value
        val coerced = level.coerceIn(min, max)
        audioPlayerManager.setEqualizerBand(3, coerced)
        audioPlayerManager.setEqualizerBand(4, coerced)
    }
    val isFadeEnabled: StateFlow<Boolean> = audioPlayerManager.isFadeEnabled
    val crossfadeDuration: StateFlow<Int> = audioPlayerManager.crossfadeDuration

    private val beatReader = BeatReader(application)
    private var beatsJob: kotlinx.coroutines.Job? = null
    private var beatsSong: String? = null

    /** The beats of the song on the Now Playing screen. */
    var beats = BeatMap()
        private set

    /** Finds the song's beats in the background. Does nothing if they were already read. */
    fun loadBeats(song: SongEntity) {
        if (beatsSong == song.dataUri) return
        beatsSong = song.dataUri
        beatsJob?.cancel()
        val map = BeatMap()
        beats = map
        beatsJob = viewModelScope.launch { beatReader.read(song, currentPosition.value, map) }
    }

    fun setCrossfadeDuration(seconds: Int) {
        audioPlayerManager.setCrossfadeDuration(seconds)
    }

    val recentlyPlayedIds: StateFlow<List<Long>> = audioPlayerManager.recentlyPlayedIds

    // UI Navigation/Display State
    private val _selectedTab = MutableStateFlow(MusicTab.HOME)
    val selectedTab: StateFlow<MusicTab> = _selectedTab.asStateFlow()
    private var previousNonPlayerTab: MusicTab = MusicTab.HOME

    private val _playbackSource = MutableStateFlow("PLAYING FROM LIBRARY")
    val playbackSource: StateFlow<String> = _playbackSource.asStateFlow()

    private val prefs = application.getSharedPreferences("music_settings", android.content.Context.MODE_PRIVATE)

    private val _sortOrder = MutableStateFlow(
        SongSortOrder.valueOf(prefs.getString("song_sort_order", SongSortOrder.DATE_ADDED.name) ?: SongSortOrder.DATE_ADDED.name)
    )
    val sortOrder: StateFlow<SongSortOrder> = _sortOrder.asStateFlow()

    fun updateSortOrder(order: SongSortOrder) {
        _sortOrder.value = order
        prefs.edit().putString("song_sort_order", order.name).apply()
    }

    private val _themePreset = MutableStateFlow(prefs.getString("theme_preset", "Fluidica Teal") ?: "Fluidica Teal")
    val themePreset: StateFlow<String> = _themePreset.asStateFlow()

    private val _customPrimary = MutableStateFlow(prefs.getInt("custom_primary", 0xFF009891.toInt()))
    val customPrimary: StateFlow<Int> = _customPrimary.asStateFlow()

    private val _customSecondary = MutableStateFlow(prefs.getInt("custom_secondary", 0xFF00E3D1.toInt()))
    val customSecondary: StateFlow<Int> = _customSecondary.asStateFlow()

    private val _customBackground = MutableStateFlow(prefs.getInt("custom_background", 0xFF060A0D.toInt()))
    val customBackground: StateFlow<Int> = _customBackground.asStateFlow()

    private val _isDarkMode = MutableStateFlow(prefs.getBoolean("is_dark_mode", true))
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _followSystemTheme = MutableStateFlow(prefs.getBoolean("follow_system_theme", true))
    val followSystemTheme: StateFlow<Boolean> = _followSystemTheme.asStateFlow()

    private val _dynamicThemeEnabled = MutableStateFlow(prefs.getBoolean("dynamic_theme_enabled", true))
    val dynamicThemeEnabled: StateFlow<Boolean> = _dynamicThemeEnabled.asStateFlow()

    fun setDynamicThemeEnabled(enabled: Boolean) {
        _dynamicThemeEnabled.value = enabled
        prefs.edit().putBoolean("dynamic_theme_enabled", enabled).apply()
        if (enabled) {
            val state = playbackState.value
            if (state is PlaybackState.Playing) {
                updateThemeFromArtwork(state.song)
            } else if (state is PlaybackState.Paused) {
                updateThemeFromArtwork(state.song)
            }
        }
    }

    private var lastExtractedSongId: Long? = null

    fun updateThemeFromArtwork(song: SongEntity) {
        if (!_dynamicThemeEnabled.value) return
        if (lastExtractedSongId == song.id) return
        lastExtractedSongId = song.id
        
        AlbumColorExtractor.extractColors(getApplication<android.app.Application>(), song) { primary, secondary ->
            _customPrimary.value = primary
            _customSecondary.value = secondary
            val backgroundHSV = FloatArray(3)
            android.graphics.Color.colorToHSV(primary, backgroundHSV)
            backgroundHSV[1] = 0.20f
            backgroundHSV[2] = 0.08f
            val customBg = android.graphics.Color.HSVToColor(backgroundHSV)
            _customBackground.value = customBg
        }
    }

    fun setThemePreset(preset: String) {
        _themePreset.value = preset
        prefs.edit().putString("theme_preset", preset).apply()
    }

    fun setCustomPrimary(color: Int) {
        _customPrimary.value = color
        prefs.edit().putInt("custom_primary", color).apply()
    }

    fun setCustomSecondary(color: Int) {
        _customSecondary.value = color
        prefs.edit().putInt("custom_secondary", color).apply()
    }

    fun setCustomBackground(color: Int) {
        _customBackground.value = color
        prefs.edit().putInt("custom_background", color).apply()
    }

    fun setIsDarkMode(darkMode: Boolean) {
        _isDarkMode.value = darkMode
        _followSystemTheme.value = false
        prefs.edit()
            .putBoolean("is_dark_mode", darkMode)
            .putBoolean("follow_system_theme", false)
            .apply()
    }

    fun setFollowSystemTheme(follow: Boolean) {
        _followSystemTheme.value = follow
        prefs.edit().putBoolean("follow_system_theme", follow).apply()
    }

    private val profileManager: SoundProfileManager by lazy {
        SoundProfileManager(
            context = application,
            player = audioPlayerManager,
            currentLook = { ProfileLook(_followSystemTheme.value, _isDarkMode.value, _themePreset.value) },
            applyLook = { look ->
                setIsDarkMode(look.isDark)
                setFollowSystemTheme(look.followsPhone)
                setThemePreset(look.preset)
            },
            onSwitchedByDevice = { _scanMessage.value = "${it.name} profile is on" }
        )
    }
    val soundProfiles: StateFlow<SoundProfiles> get() = profileManager.profiles
    val connectedDevices: StateFlow<Set<String>> get() = profileManager.connectedDevices

    fun soundProfilesNow(): SoundProfiles = profileManager.withCurrentChoices()

    fun changeSoundProfiles(transform: (SoundProfiles) -> SoundProfiles) = profileManager.change(transform)

    fun switchSoundProfile(id: String) {
        triggerHaptic(HapticStrength.LIGHT)
        profileManager.change { it.switchTo(id) }
    }

    /** Starts as a copy of how the app sounds now, and turns it on. */
    fun addSoundProfile(name: String) {
        val id = java.util.UUID.randomUUID().toString()
        profileManager.change { profiles ->
            val current = profiles.active
            profiles.add(
                current.copy(
                    id = id,
                    name = name,
                    look = if (current.id == SoundProfiles.NORMAL) null else current.look,
                    sleepMinutes = null,
                    devices = emptyList()
                )
            ).switchTo(id)
        }
    }

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _scanMessage = MutableStateFlow<String?>(null)
    val scanMessage: StateFlow<String?> = _scanMessage.asStateFlow()

    private val _notifications = MutableStateFlow<List<AppNotification>>(emptyList())
    val notifications: StateFlow<List<AppNotification>> = _notifications.asStateFlow()

    val hasUnreadNotifications: StateFlow<Boolean> = _notifications
        .map { list -> list.any { it.isUnread } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private fun addAppNotification(message: String) {
        val entry = AppNotification(message = message)
        _notifications.value = (listOf(entry) + _notifications.value).take(30)
    }

    fun markAllNotificationsRead() {
        if (_notifications.value.any { it.isUnread }) {
            _notifications.value = _notifications.value.map { it.copy(isUnread = false) }
        }
    }

    fun clearNotifications() {
        _notifications.value = emptyList()
    }

    private val _lyricsState = MutableStateFlow<LyricsState>(LyricsState.Idle)
    val lyricsState: StateFlow<LyricsState> = _lyricsState.asStateFlow()

    private val linkDownloader by lazy { LinkDownloader(getApplication()) }

    private val _downloadState = MutableStateFlow<DownloadState>(DownloadState.Idle)
    val downloadState: StateFlow<DownloadState> = _downloadState.asStateFlow()

    private val _pendingLinkUrl = MutableStateFlow<String?>(null)
    val pendingLinkUrl: StateFlow<String?> = _pendingLinkUrl.asStateFlow()

    fun openDownloaderWithUrl(url: String) {
        val trimmed = url.trim()
        if (trimmed.isBlank()) return
        _pendingLinkUrl.value = trimmed
        fetchLinkMetadata(trimmed)
        selectTab(MusicTab.DOWNLOADER)
    }

    fun clearPendingLinkUrl() {
        _pendingLinkUrl.value = null
    }

    fun fetchLinkMetadata(url: String) {
        if (url.isBlank()) return
        viewModelScope.launch {
            _downloadState.value = DownloadState.FetchingMetadata
            _downloadState.value = linkDownloader.fetchMetadata(url)
        }
    }

    fun resetDownloadState() {
        _downloadState.value = DownloadState.Idle
    }

    private val _downloadQueue = MutableStateFlow<List<DownloadTask>>(emptyList())
    val downloadQueue: StateFlow<List<DownloadTask>> = _downloadQueue.asStateFlow()

    fun addToDownloadQueue(
        url: String,
        title: String,
        artist: String,
        album: String,
        genre: String,
        thumbnailUrl: String? = null
    ) {
        val taskId = java.util.UUID.randomUUID().toString()
        val newTask = DownloadTask(
            id = taskId,
            url = url,
            title = title.ifBlank { "Analyzing Track..." },
            artist = artist.ifBlank { "Web" },
            album = album.ifBlank { "Downloads" },
            genre = genre.ifBlank { "Downloads" },
            state = DownloadState.RequestingLink,
            progress = 0f,
            statusText = "Queued"
        )
        _downloadQueue.value = _downloadQueue.value + newTask
        
        viewModelScope.launch {
            try {
                val finalState = linkDownloader.downloadAudioWithTask(
                    taskId = taskId,
                    url = url,
                    title = title,
                    artist = artist,
                    album = album,
                    genre = genre,
                    thumbnailUrl = thumbnailUrl,
                    onProgress = { progress, statusText ->
                        updateTaskProgress(taskId, DownloadState.Downloading(progress, statusText), progress, statusText)
                    }
                )
                
                updateTaskState(taskId, finalState)
                
                if (finalState is DownloadState.Success) {
                    repository.insertSongs(listOf(finalState.song))
                    val msg = "Successfully added \"${finalState.songTitle}\" to library!"
                    _scanMessage.value = msg
                    addAppNotification(msg)
                } else if (finalState is DownloadState.Error) {
                    val msg = "Download failed: ${finalState.message}"
                    _scanMessage.value = msg
                    addAppNotification(msg)
                }
            } catch (e: Exception) {
                updateTaskState(taskId, DownloadState.Error(e.localizedMessage ?: "Unknown error"))
            }
        }
    }

    private fun updateTaskProgress(taskId: String, state: DownloadState, progress: Float, statusText: String) {
        _downloadQueue.value = _downloadQueue.value.map { task ->
            if (task.id == taskId) {
                task.copy(state = state, progress = progress, statusText = statusText)
            } else {
                task
            }
        }
    }

    private fun updateTaskState(taskId: String, state: DownloadState) {
        if (state is DownloadState.Success) {
            triggerHaptic(HapticStrength.SUCCESS)
        } else if (state is DownloadState.Error) {
            triggerHaptic(HapticStrength.ERROR)
        }
        _downloadQueue.value = _downloadQueue.value.map { task ->
            if (task.id == taskId) {
                val progress = when (state) {
                    is DownloadState.Success -> 1f
                    is DownloadState.Downloading -> state.progress
                    else -> 0f
                }
                val statusText = when (state) {
                    is DownloadState.Success -> "Completed"
                    is DownloadState.Error -> state.message
                    is DownloadState.Downloading -> state.statusText
                    is DownloadState.RequestingLink -> "Connecting…"
                    else -> "Pending"
                }
                task.copy(state = state, progress = progress, statusText = statusText)
            } else {
                task
            }
        }
    }

    fun removeTaskFromQueue(taskId: String) {
        _downloadQueue.value = _downloadQueue.value.filter { it.id != taskId }
    }

    fun clearCompletedDownloads() {
        _downloadQueue.value = _downloadQueue.value.filter { it.state !is DownloadState.Success }
    }

    fun downloadLinkAudio(
        url: String,
        title: String,
        artist: String,
        album: String,
        genre: String
    ) {
        val fetchedThumbnailUrl = when (val state = _downloadState.value) {
            is DownloadState.MetadataFetched -> state.thumbnailUrl
            else -> null
        }
        addToDownloadQueue(
            url = url,
            title = title,
            artist = artist,
            album = album,
            genre = genre,
            thumbnailUrl = fetchedThumbnailUrl
        )
    }

    private val _customPlaylists = MutableStateFlow<Map<String, List<Long>>>(emptyMap())
    val customPlaylists: StateFlow<Map<String, List<Long>>> = _customPlaylists.asStateFlow()

    private val _isEditMode = MutableStateFlow(false)
    val isEditMode: StateFlow<Boolean> = _isEditMode.asStateFlow()
    
    private val _selectedSongs = MutableStateFlow<Set<Long>>(emptySet())
    val selectedSongs: StateFlow<Set<Long>> = _selectedSongs.asStateFlow()
    
    fun toggleSongSelection(songId: Long) {
        val current = _selectedSongs.value.toMutableSet()
        if (current.contains(songId)) {
            current.remove(songId)
        } else {
            current.add(songId)
        }
        _selectedSongs.value = current
    }
    
    fun toggleEditMode() {
        _isEditMode.value = !_isEditMode.value
        if (!_isEditMode.value) {
            _selectedSongs.value = emptySet()
        }
    }

    private val _isFoldersHidden = MutableStateFlow(false)
    val isFoldersHidden: StateFlow<Boolean> = _isFoldersHidden.asStateFlow()
    
    fun toggleFoldersHidden() {
        _isFoldersHidden.value = !_isFoldersHidden.value
    }

    // Combined and Filtered Songs Lists
    val songs: StateFlow<List<SongEntity>> = repository.allSongsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val filteredSongs: StateFlow<List<SongEntity>> = combine(songs, _searchQuery) { songList, query ->
        if (query.isBlank()) {
            songList
        } else {
            songList.filter {
                it.title.contains(query, ignoreCase = true) ||
                        it.artist.contains(query, ignoreCase = true) ||
                        it.album.contains(query, ignoreCase = true)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteSongs: StateFlow<List<SongEntity>> = combine(songs, _searchQuery) { songList, query ->
        val favorites = songList.filter { it.isFavorite }
        if (query.isBlank()) {
            favorites
        } else {
            favorites.filter {
                it.title.contains(query, ignoreCase = true) ||
                        it.artist.contains(query, ignoreCase = true) ||
                        it.album.contains(query, ignoreCase = true)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyPlayedSongs: StateFlow<List<SongEntity>> = combine(songs, recentlyPlayedIds) { songList, ids ->
        val songMap = songList.associateBy { it.id }
        ids.mapNotNull { id -> songMap[id] }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedArtistForDetail = MutableStateFlow<String?>(null)
    val selectedArtistForDetail: StateFlow<String?> = _selectedArtistForDetail.asStateFlow()

    fun selectArtistForDetail(artist: String?) {
        _selectedArtistForDetail.value = artist
    }

    init {
        loadCustomPlaylists()
        loadCustomPresets()
        MusicService.controls = playbackControls
        MusicService.sessionToken = playbackSession.token
        viewModelScope.launch { publishPlayback() }
        profileManager.start()

        // Initialize the built-in demo songs so the app is immediately usable
        viewModelScope.launch {
            repository.initializeDemoSongs()
            restoreQueue()
            viewModelScope.launch { keepQueueSaved() }
            viewModelScope.launch { keepPositionSaved() }
            // Observe the playback state to auto-sync the playlist for the audio player
            songs.collect { songList ->
                // Fill the queue if it is empty, or if nothing in it can be seen in the library any more
                val activeState = playbackState.value
                val libraryIds = songList.mapTo(HashSet()) { it.id }
                val isQueueStale = activeState is PlaybackState.Idle &&
                    audioPlayerManager.queue.value.none { it.id in libraryIds }
                if (songList.isNotEmpty() && (audioPlayerManager.queue.value.isEmpty() || isQueueStale)) {
                    val currentSongId = when (activeState) {
                        is PlaybackState.Playing -> activeState.song.id
                        is PlaybackState.Paused -> activeState.song.id
                        else -> null
                    }
                    val index = if (currentSongId != null) songList.indexOfFirst { it.id == currentSongId } else 0
                    audioPlayerManager.setPlaylist(songList, if (index != -1) index else 0)
                }
            }
        }

        // Listen for song changes in player to load cached lyrics & extract dynamic artwork theme colors
        viewModelScope.launch {
            playbackState.collect { state ->
                when (state) {
                    is PlaybackState.Playing -> {
                        loadLyrics(state.song)
                        updateThemeFromArtwork(state.song)
                    }
                    is PlaybackState.Paused -> {
                        loadLyrics(state.song)
                        updateThemeFromArtwork(state.song)
                    }
                    else -> {
                        _lyricsState.value = LyricsState.Idle
                    }
                }
            }
        }
    }

    /** Keeps the lock screen, headset and notification in step with the player. */
    private suspend fun publishPlayback() {
        var hasPlayed = false
        combine(
            playbackState,
            duration,
            repository.allSongsFlow.onStart { emit(emptyList()) }
        ) { state, durationMs, allSongs ->
            val playing = state is PlaybackState.Playing
            val active = when (state) {
                is PlaybackState.Playing -> state.song
                is PlaybackState.Paused -> state.song
                else -> null
            }
            // The library copy has the latest title and favorite
            val song = active?.let { playingSong -> allSongs.firstOrNull { it.id == playingSong.id } ?: playingSong }
            val nowPlaying = song?.let {
                NowPlaying(it.id, it.title, it.artist, it.album, it.albumId, durationMs, playing, it.isFavorite)
            }
            Pair(state is PlaybackState.Loading, nowPlaying)
        }.distinctUntilChanged().collectLatest { (isLoading, nowPlaying) ->
            when {
                isLoading -> {}
                nowPlaying == null -> {
                    playbackSession.stop()
                    MusicService.stop(getApplication())
                }
                else -> {
                    val artwork = withContext(Dispatchers.IO) { AlbumArtLoader.load(getApplication(), nowPlaying.albumId) }
                    playbackSession.update(nowPlaying, artwork, currentPosition.value)
                    // The song restored at launch gets no notification until it is played
                    hasPlayed = hasPlayed || nowPlaying.isPlaying
                    if (hasPlayed) MusicService.show(getApplication(), nowPlaying, artwork)
                }
            }
        }
    }

    private suspend fun restoreQueue() {
        val library = repository.allSongsFlow.first()
        val restored = queueStore.load()?.restoreFrom(library)
        if (restored != null) {
            _playbackSource.value = restored.source
            audioPlayerManager.restoreQueue(restored)
            return
        }
        // No saved queue yet, as after updating from an older version
        val lastId = recentlyPlayedIds.value.firstOrNull() ?: return
        library.find { it.id == lastId }?.let { audioPlayerManager.setInitialSong(it) }
    }

    private suspend fun keepQueueSaved() {
        combine<Any, Unit>(
            queue, currentIndex, isShuffleEnabled, repeatMode, playbackSource, recentlyPlayedIds
        ) { }.collectLatest {
            // The queue and index change one after the other, so wait until both are in
            delay(300)
            if (recentlyPlayedIds.value.isEmpty()) return@collectLatest
            queueStore.save(
                SavedQueue(
                    songIds = queue.value.map { it.id },
                    unshuffledIds = audioPlayerManager.unshuffledQueue.map { it.id },
                    index = currentIndex.value,
                    positionMs = currentPosition.value,
                    isShuffled = isShuffleEnabled.value,
                    repeatMode = repeatMode.value,
                    source = playbackSource.value
                )
            )
        }
    }

    private suspend fun keepPositionSaved() {
        playbackState.collectLatest { state ->
            if (state is PlaybackState.Paused) queueStore.savePosition(currentPosition.value)
            while (state is PlaybackState.Playing) {
                delay(5000)
                queueStore.savePosition(currentPosition.value)
            }
        }
    }

    private fun loadCustomPlaylists() {
        val namesSet = prefs.getStringSet("custom_playlist_names", emptySet()) ?: emptySet()
        val map = mutableMapOf<String, List<Long>>()
        for (name in namesSet) {
            val idsStr = prefs.getString("playlist_ids_$name", "") ?: ""
            val ids = if (idsStr.isBlank()) {
                emptyList()
            } else {
                idsStr.split(",").mapNotNull { it.toLongOrNull() }
            }
            map[name] = ids
        }
        _customPlaylists.value = map
    }

    fun createPlaylist(name: String) {
        if (name.isBlank()) return
        val currentNames = prefs.getStringSet("custom_playlist_names", emptySet()) ?: emptySet()
        val newNames = currentNames.toMutableSet()
        newNames.add(name)
        prefs.edit().putStringSet("custom_playlist_names", newNames).apply()
        
        val currentMap = _customPlaylists.value.toMutableMap()
        if (!currentMap.containsKey(name)) {
            currentMap[name] = emptyList()
            _customPlaylists.value = currentMap
            prefs.edit().putString("playlist_ids_$name", "").apply()
        }
    }

    /** Returns false if the new name is empty or another playlist already has it. */
    fun renamePlaylist(oldName: String, newName: String): Boolean {
        val name = newName.trim()
        val currentMap = _customPlaylists.value
        val songIds = currentMap[oldName] ?: return false
        if (name == oldName) return true
        if (name.isEmpty() || currentMap.keys.any { it != oldName && it.equals(name, ignoreCase = true) }) return false

        val newMap = currentMap - oldName + (name to songIds)
        prefs.edit()
            .putStringSet("custom_playlist_names", newMap.keys.toSet())
            .putString("playlist_ids_$name", songIds.joinToString(","))
            .remove("playlist_ids_$oldName")
            .apply()
        _customPlaylists.value = newMap
        return true
    }

    /** Deletes the playlist only. Its songs stay in the library. */
    fun deletePlaylist(name: String) {
        val newMap = _customPlaylists.value - name
        prefs.edit()
            .putStringSet("custom_playlist_names", newMap.keys.toSet())
            .remove("playlist_ids_$name")
            .apply()
        _customPlaylists.value = newMap
    }

    fun addSongToPlaylist(playlistName: String, songId: Long) {
        val currentMap = _customPlaylists.value.toMutableMap()
        val currentList = currentMap[playlistName]?.toMutableList() ?: mutableListOf()
        if (!currentList.contains(songId)) {
            currentList.add(songId)
            currentMap[playlistName] = currentList
            _customPlaylists.value = currentMap
            prefs.edit().putString("playlist_ids_$playlistName", currentList.joinToString(",")).apply()
        }
    }

    fun removeSongFromPlaylist(playlistName: String, songId: Long) {
        val currentMap = _customPlaylists.value.toMutableMap()
        val currentList = currentMap[playlistName]?.toMutableList() ?: return
        if (currentList.remove(songId)) {
            currentMap[playlistName] = currentList
            _customPlaylists.value = currentMap
            prefs.edit().putString("playlist_ids_$playlistName", currentList.joinToString(",")).apply()
        }
    }

    fun backUpPlaylists(uri: Uri) {
        viewModelScope.launch {
            val message = try {
                val json = PlaylistBackup.write(_customPlaylists.value, repository.allSongsFlow.first())
                withContext(Dispatchers.IO) {
                    val output = getApplication<Application>().contentResolver.openOutputStream(uri, "wt")
                        ?: throw java.io.IOException("No access to the file")
                    output.use { it.write(json.toByteArray()) }
                }
                "Playlists backed up."
            } catch (e: Exception) {
                Log.e("MusicViewModel", "Backup failed", e)
                "Couldn't save the backup. Try another folder."
            }
            Toast.makeText(getApplication(), message, Toast.LENGTH_LONG).show()
        }
    }

    /** Adds to what is already here. Nothing is removed from existing playlists. */
    fun restorePlaylists(uri: Uri) {
        viewModelScope.launch {
            val message = try {
                val text = withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
                }
                val backup = text?.let { PlaylistBackup.read(it) }
                if (backup == null) {
                    "This isn't a Fluidica backup file."
                } else {
                    val found = PlaylistBackup.match(backup, repository.allSongsFlow.first())
                    addPlaylists(found.playlists)
                    repository.likeSongs(found.likedIds)
                    found.summary()
                }
            } catch (e: Exception) {
                Log.e("MusicViewModel", "Restore failed", e)
                "Couldn't open the backup file."
            }
            Toast.makeText(getApplication(), message, Toast.LENGTH_LONG).show()
        }
    }

    private fun addPlaylists(restored: Map<String, List<Long>>) {
        val merged = PlaylistBackup.merge(_customPlaylists.value, restored)
        val editor = prefs.edit().putStringSet("custom_playlist_names", merged.keys.toSet())
        merged.forEach { (name, songIds) -> editor.putString("playlist_ids_$name", songIds.joinToString(",")) }
        editor.apply()
        _customPlaylists.value = merged
    }

    fun selectTab(tab: MusicTab) {
        if (_selectedTab.value != tab) {
            triggerHaptic(HapticStrength.LIGHT)
        }
        if (tab == MusicTab.HOME || tab == MusicTab.SEARCH || tab == MusicTab.LIBRARY) {
            previousNonPlayerTab = tab
        }
        if (tab == MusicTab.NOTIFICATIONS) {
            markAllNotificationsRead()
        }
        _selectedTab.value = tab
    }

    fun goBackFromSettings() {
        triggerHaptic(HapticStrength.LIGHT)
        if (previousNonPlayerTab != MusicTab.HOME && previousNonPlayerTab != MusicTab.SEARCH && previousNonPlayerTab != MusicTab.LIBRARY) {
            previousNonPlayerTab = MusicTab.HOME
        }
        _selectedTab.value = previousNonPlayerTab
    }

    fun minimizePlayer() {
        dismissNowPlaying()
    }

    fun dismissNowPlaying() {
        triggerHaptic(HapticStrength.LIGHT)
        if (previousNonPlayerTab != MusicTab.HOME && previousNonPlayerTab != MusicTab.SEARCH && previousNonPlayerTab != MusicTab.LIBRARY) {
            previousNonPlayerTab = MusicTab.HOME
        }
        _selectedTab.value = previousNonPlayerTab
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun scanFiles(isUserInitiated: Boolean = true) {
        viewModelScope.launch {
            _isScanning.value = true
            val previousLocalCount = repository.countScannedSongs()
            if (isUserInitiated) {
                _scanMessage.value = "Scanning local storage for audio files..."
            }
            try {
                val scannedCount = repository.scanLocalAudioFiles()
                if (scannedCount > 0) {
                    val msg = "Successfully scanned and imported $scannedCount song(s)!"
                    if (isUserInitiated || scannedCount != previousLocalCount) {
                        _scanMessage.value = msg
                        addAppNotification(msg)
                    }
                } else if (isUserInitiated) {
                    val msg = "Scan complete. No local audio files found on device."
                    _scanMessage.value = msg
                    addAppNotification(msg)
                }
            } catch (e: Exception) {
                val msg = "Scan failed: ${e.localizedMessage ?: "Unknown error"}"
                _scanMessage.value = msg
                addAppNotification(msg)
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun dismissScanMessage() {
        _scanMessage.value = null
    }

    fun insertScannedSongs(songs: List<SongEntity>) {
        viewModelScope.launch {
            repository.insertSongs(songs)
            if (songs.isNotEmpty()) {
                val msg = "Imported ${songs.size} song(s) from device scan."
                _scanMessage.value = msg
                addAppNotification(msg)
            }
        }
    }

    fun playSong(song: SongEntity, contextList: List<SongEntity>, source: String = "PLAYING FROM LIBRARY") {
        triggerHaptic(HapticStrength.LIGHT)
        _playbackSource.value = source
        viewModelScope.launch {
            val idx = contextList.indexOfFirst { it.id == song.id }
            audioPlayerManager.setPlaylist(contextList, if (idx != -1) idx else 0)
            audioPlayerManager.play(song)
            _selectedTab.value = MusicTab.NOW_PLAYING
        }
    }

    fun playQueueSongAtIndex(index: Int) {
        triggerHaptic(HapticStrength.LIGHT)
        viewModelScope.launch {
            audioPlayerManager.playQueueIndex(index)
            _selectedTab.value = MusicTab.NOW_PLAYING
        }
    }

    fun togglePlayPause() {
        triggerHaptic(HapticStrength.MEDIUM)
        audioPlayerManager.togglePlayPause()
    }

    fun pause() {
        audioPlayerManager.pause()
    }

    fun playNext() {
        triggerHaptic(HapticStrength.LIGHT)
        audioPlayerManager.playNext()
    }

    fun playPrevious() {
        triggerHaptic(HapticStrength.LIGHT)
        audioPlayerManager.playPrevious()
    }

    fun seekTo(positionMs: Long) {
        audioPlayerManager.seekTo(positionMs)
        playbackSession.updatePosition(currentPosition.value)
    }

    fun toggleShuffle() {
        triggerHaptic(HapticStrength.MEDIUM)
        audioPlayerManager.toggleShuffle()
    }

    fun setSmartShuffleEnabled(enabled: Boolean) {
        audioPlayerManager.setSmartShuffleEnabled(enabled)
    }

    fun toggleRepeatMode() {
        triggerHaptic(HapticStrength.MEDIUM)
        audioPlayerManager.toggleRepeatMode()
    }

    /** Finishes and says how it went, even if the form is closed meanwhile. */
    fun sendFeatureRequest(idea: String, onResult: (FeatureRequests.Result) -> Unit) {
        viewModelScope.launch {
            val result = FeatureRequests.send(idea)
            val message = when (result) {
                FeatureRequests.Result.SENT -> "Request sent. Thank you!"
                FeatureRequests.Result.TOO_MANY -> "Too many requests today. Please try again tomorrow."
                FeatureRequests.Result.FAILED -> "Couldn't send your request. Check your internet and try again."
            }
            Toast.makeText(getApplication(), message, Toast.LENGTH_LONG).show()
            onResult(result)
        }
    }

    fun setSleepTimer(timer: SleepTimer?) {
        audioPlayerManager.setSleepTimer(timer)
    }

    fun addToQueue(song: SongEntity) {
        audioPlayerManager.addToQueue(song)
    }

    fun insertPlayNext(song: SongEntity) {
        audioPlayerManager.insertPlayNext(song)
    }

    fun removeFromQueue(index: Int) {
        audioPlayerManager.removeFromQueue(index)
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        audioPlayerManager.moveQueueItem(fromIndex, toIndex)
    }

    fun toggleFavorite(songId: Long) {
        triggerHaptic(HapticStrength.MEDIUM)
        viewModelScope.launch {
            repository.toggleFavorite(songId)
            // Re-sync lyrics and favorites if displaying active song
            val state = playbackState.value
            val activeSong = when (state) {
                is PlaybackState.Playing -> state.song
                is PlaybackState.Paused -> state.song
                else -> null
            }
            if (activeSong != null && activeSong.id == songId) {
                // Refresh lyrics state from database (which includes the favorite flag change, etc.)
                val refreshed = repository.getSongById(songId)
                if (refreshed != null) {
                    loadLyrics(refreshed)
                }
            }
        }
    }

    private class PendingTagEdit(val song: SongEntity, val tags: SongTags, val changes: Map<String, String>)

    // Kept while Android asks the user whether Fluidica may change the file
    private var pendingTagEdit: PendingTagEdit? = null
    private val _fileAccessRequest = MutableStateFlow<FileAccess?>(null)
    val fileAccessRequest: StateFlow<FileAccess?> = _fileAccessRequest.asStateFlow()

    fun onFileAccessRequestShown() {
        _fileAccessRequest.value = null
    }

    fun onFileAccessResult(isGranted: Boolean) {
        val edit = pendingTagEdit ?: return
        pendingTagEdit = null
        viewModelScope.launch {
            if (isGranted) {
                writeTags(edit, canAsk = false)
            } else {
                saveInLibrary(edit, isInFile = false)
                showMessage("Saved in Fluidica only. The file wasn't changed.")
            }
        }
    }

    /** Null if the song has no file whose details can be edited. */
    suspend fun readFileTags(song: SongEntity): SongTags? = songFileEditor.read(song)

    /** Saves the details to the audio file and to the library. */
    fun saveSongTags(song: SongEntity, fileTags: SongTags?, tags: SongTags) {
        viewModelScope.launch {
            val changes = fileTags?.let { SongTags.changes(it, song, tags) }.orEmpty()
            val edit = PendingTagEdit(song, tags, changes)
            if (changes.isEmpty()) {
                saveInLibrary(edit, isInFile = fileTags != null && tags == fileTags)
            } else {
                writeTags(edit, canAsk = true)
            }
        }
    }

    private suspend fun writeTags(edit: PendingTagEdit, canAsk: Boolean) {
        var wasPlaying = false
        val result = songFileEditor.write(edit.song, edit.changes) {
            wasPlaying = audioPlayerManager.releaseFile(edit.song.id)
        }
        when (result) {
            is SongFileEditor.Result.NeedsAccess -> if (canAsk) {
                pendingTagEdit = edit
                _fileAccessRequest.value = result.access
            } else {
                saveInLibrary(edit, isInFile = false)
                showMessage("Saved in Fluidica only. Android didn't allow changing the file.")
            }
            SongFileEditor.Result.Saved -> {
                saveInLibrary(edit, isInFile = false)
                showMessage("Saved to the song's file.")
            }
            SongFileEditor.Result.Failed -> {
                saveInLibrary(edit, isInFile = false)
                showMessage("Saved in Fluidica only. This file couldn't be changed.")
            }
        }
        if (wasPlaying) audioPlayerManager.resume()
        // Once Android shows the same details, scans can read them from the file again
        if (result == SongFileEditor.Result.Saved && songFileEditor.isIndexed(edit.song, edit.tags)) {
            saveInLibrary(edit, isInFile = true)
        }
    }

    private suspend fun saveInLibrary(edit: PendingTagEdit, isInFile: Boolean) {
        val current = repository.getSongById(edit.song.id) ?: return
        val updated = current.copy(
            title = edit.tags.title.trim().ifEmpty { current.title },
            artist = edit.tags.artist.trim().ifEmpty { current.artist },
            album = edit.tags.album.trim().ifEmpty { current.album },
            genre = edit.tags.genre.trim().ifEmpty { current.genre }
        )
        val saved = updated.copy(isEdited = !isInFile && (current.isEdited || updated != current))
        if (saved == current) return
        repository.updateSong(saved)
        audioPlayerManager.updateSongDetails(saved)
    }

    private fun showMessage(message: String) {
        Toast.makeText(getApplication(), message, Toast.LENGTH_LONG).show()
    }

    private fun loadLyrics(song: SongEntity) {
        if (!song.lyrics.isNullOrBlank()) {
            _lyricsState.value = LyricsState.Success(song.lyrics)
        } else {
            _lyricsState.value = LyricsState.Idle
        }
    }

    fun fetchLyricsOnline() {
        val state = playbackState.value
        val activeSong = when (state) {
            is PlaybackState.Playing -> state.song
            is PlaybackState.Paused -> state.song
            else -> null
        } ?: return

        viewModelScope.launch {
            _lyricsState.value = LyricsState.Loading
            try {
                val lyrics = repository.fetchAndSaveLyrics(activeSong.id)
                _lyricsState.value = LyricsState.Success(lyrics)
            } catch (e: Exception) {
                _lyricsState.value = LyricsState.Error("Failed to fetch lyrics: ${e.localizedMessage}")
            }
        }
    }

    fun clearScannedSongs() {
        viewModelScope.launch {
            repository.clearScannedSongs()
            _scanMessage.value = "Scanned songs cleared. Built-in demo songs are preserved."
        }
    }

    fun setEqualizerEnabled(enabled: Boolean) {
        audioPlayerManager.setEqualizerEnabled(enabled)
    }

    fun setEqualizerBand(bandIndex: Int, levelDb: Int) {
        audioPlayerManager.setEqualizerBand(bandIndex, levelDb)
    }

    fun setEqualizerPreset(presetName: String) {
        val custom = _customPresets.value[presetName]
        if (custom != null) {
            audioPlayerManager.setEqualizerBandsDirect(custom, presetName)
        } else {
            audioPlayerManager.setEqualizerPreset(presetName)
        }
    }

    fun toggleFadeEnabled() {
        audioPlayerManager.toggleFadeEnabled()
    }

    val volumeNormalizationEnabled: StateFlow<Boolean> = audioPlayerManager.volumeNormalizationEnabled

    fun toggleVolumeNormalization() {
        audioPlayerManager.toggleVolumeNormalization()
    }

    override fun onCleared() {
        super.onCleared()
        profileManager.stop()
        MusicService.stop(getApplication())
        MusicService.controls = null
        MusicService.sessionToken = null
        playbackSession.release()
        audioPlayerManager.release()
    }
}
