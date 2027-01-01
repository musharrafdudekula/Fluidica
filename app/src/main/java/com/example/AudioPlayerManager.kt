package com.example

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.media.AudioAttributesCompat
import androidx.media.AudioFocusRequestCompat
import androidx.media.AudioManagerCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class PlaybackState {
    object Idle : PlaybackState()
    object Loading : PlaybackState()
    data class Playing(val song: SongEntity) : PlaybackState()
    data class Paused(val song: SongEntity) : PlaybackState()
    data class Error(val message: String) : PlaybackState()
}

enum class RepeatMode {
    OFF, ALL, ONE
}

class AudioPlayerManager(rawContext: Context) {
    private val context = rawContext
    private val TAG = "AudioPlayerManager"
    private var mediaPlayer: MediaPlayer? = null
    private val coroutineScope = CoroutineScope(Dispatchers.Main + Job())
    private var progressJob: Job? = null

    private val noisyReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: android.content.Intent?) {
            if (intent?.action == android.media.AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                Log.i(TAG, "Headphones unplugged / audio becoming noisy: Pausing music playback")
                focusPolicy.onUserAction()
                pausePlayback(fade = false)
            }
        }
    }

    private val focusPolicy = AudioFocusPolicy()
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val focusRequest = AudioFocusRequestCompat.Builder(AudioManagerCompat.AUDIOFOCUS_GAIN)
        .setAudioAttributes(
            AudioAttributesCompat.Builder()
                .setUsage(AudioAttributesCompat.USAGE_MEDIA)
                .setContentType(AudioAttributesCompat.CONTENT_TYPE_MUSIC)
                .build()
        )
        .setOnAudioFocusChangeListener { onAudioFocusChange(it) }
        .build()

    // False as soon as something asks for a pause, even while a song is loading or fading out
    private var playWhenReady = false
    private var primaryVolume = 1f
    private var duckFactor = 1f

    private val phoneRingMonitor = PhoneRingMonitor(context) { isBusy ->
        handleFocusAction(focusPolicy.onPhoneBusyChange(isBusy, playWhenReady))
    }

    private fun onAudioFocusChange(focusChange: Int) {
        handleFocusAction(focusPolicy.onFocusChange(focusChange, playWhenReady))
    }

    private fun handleFocusAction(action: AudioFocusPolicy.Action) {
        when (action) {
            AudioFocusPolicy.Action.PAUSE -> pausePlayback(fade = false)
            AudioFocusPolicy.Action.RESUME -> {
                duckFactor = 1f
                resume()
            }
            AudioFocusPolicy.Action.DUCK -> setDuckFactor(0.2f)
            AudioFocusPolicy.Action.RESTORE_VOLUME -> setDuckFactor(1f)
            AudioFocusPolicy.Action.NONE -> {}
        }
    }

    private fun requestAudioFocus(): Boolean {
        val granted = AudioManagerCompat.requestAudioFocus(audioManager, focusRequest) ==
            AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        if (granted) {
            focusPolicy.onFocusGranted()
            duckFactor = 1f
        } else {
            Toast.makeText(context, "Can't play while another app is using audio", Toast.LENGTH_SHORT).show()
        }
        return granted
    }

    private fun abandonAudioFocus() {
        playWhenReady = false
        AudioManagerCompat.abandonAudioFocusRequest(audioManager, focusRequest)
    }

    private fun setDuckFactor(factor: Float) {
        duckFactor = factor
        setPrimaryVolume(primaryVolume)
    }

    private fun setPrimaryVolume(volume: Float) {
        primaryVolume = volume
        setScaledVolume(mediaPlayer, volume)
    }

    private fun setScaledVolume(player: MediaPlayer?, volume: Float) {
        try {
            player?.setVolume(volume * duckFactor, volume * duckFactor)
        } catch (e: IllegalStateException) {
            // The player was released in the meantime
        }
    }

    private val _playbackState = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private val _currentPosition = MutableStateFlow(0L)
    val currentPosition: StateFlow<Long> = _currentPosition.asStateFlow()

    private val _duration = MutableStateFlow(0L)
    val duration: StateFlow<Long> = _duration.asStateFlow()

    private val _queue = MutableStateFlow<List<SongEntity>>(emptyList())
    val queue: StateFlow<List<SongEntity>> = _queue.asStateFlow()

    private val _currentIndex = MutableStateFlow(-1)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _isShuffleEnabled = MutableStateFlow(false)
    val isShuffleEnabled: StateFlow<Boolean> = _isShuffleEnabled.asStateFlow()

    private val _isSmartShuffleEnabled = MutableStateFlow(
        context.getSharedPreferences("music_settings", Context.MODE_PRIVATE)
            .getBoolean("smart_shuffle_enabled", true)
    )
    val isSmartShuffleEnabled: StateFlow<Boolean> = _isSmartShuffleEnabled.asStateFlow()

    private val _recentlyPlayedIds = MutableStateFlow<List<Long>>(emptyList())
    val recentlyPlayedIds: StateFlow<List<Long>> = _recentlyPlayedIds.asStateFlow()

    fun setSmartShuffleEnabled(enabled: Boolean) {
        _isSmartShuffleEnabled.value = enabled
        context.getSharedPreferences("music_settings", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("smart_shuffle_enabled", enabled)
            .apply()
    }

    private fun getSongCategoryInternal(song: SongEntity): String {
        val songGenre = song.genre?.lowercase()?.trim() ?: ""
        
        // 1. Check real genre tag first
        if (songGenre.isNotEmpty()) {
            when {
                songGenre.contains("melody") || songGenre.contains("melodies") || songGenre.contains("acoustic") ||
                songGenre.contains("ambient") || songGenre.contains("chill") || songGenre.contains("classical") ||
                songGenre.contains("piano") || songGenre.contains("instrumental") -> return "Melodies"
                
                songGenre.contains("pop") || songGenre.contains("dance") || songGenre.contains("r&b") ||
                songGenre.contains("country") || songGenre.contains("disco") -> return "Pop"
                
                songGenre.contains("rock") || songGenre.contains("metal") || songGenre.contains("grunge") ||
                songGenre.contains("punk") || songGenre.contains("alternative") || songGenre.contains("guitar") -> return "Rock"
            }
        }

        // 2. Keyword fallback
        val title = song.title.lowercase()
        val artist = song.artist.lowercase()
        val album = song.album.lowercase()
        return when {
            title.contains("melody") || title.contains("melodies") || title.contains("acoustic") ||
            title.contains("soft") || title.contains("piano") || title.contains("ambient") ||
            artist.contains("acoustic") || album.contains("acoustic") ||
            title.contains("chill") || title.contains("relax") || title.contains("peace") -> "Melodies"
            
            title.contains("pop") || artist.contains("pop") || album.contains("pop") ||
            title.contains("love") || title.contains("heart") || title.contains("star") ||
            title.contains("dance") || title.contains("night") || title.contains("dream") -> "Pop"
            
            title.contains("rock") || artist.contains("rock") || album.contains("rock") ||
            title.contains("thunder") || title.contains("fire") || title.contains("metal") ||
            title.contains("electric") || title.contains("guitar") || title.contains("wild") -> "Rock"
            
            else -> "Music"
        }
    }

    private fun loadRecentlyPlayed() {
        val sharedPrefs = context.getSharedPreferences("music_settings", Context.MODE_PRIVATE)
        val recentStr = sharedPrefs.getString("recently_played_ids", "") ?: ""
        val list = if (recentStr.isEmpty()) emptyList() else recentStr.split(",").mapNotNull { it.toLongOrNull() }
        _recentlyPlayedIds.value = list
    }

    fun recordRecentlyPlayed(songId: Long) {
        val sharedPrefs = context.getSharedPreferences("music_settings", Context.MODE_PRIVATE)
        val recentStr = sharedPrefs.getString("recently_played_ids", "") ?: ""
        val recentList = if (recentStr.isEmpty()) mutableListOf() else recentStr.split(",").mapNotNull { it.toLongOrNull() }.toMutableList()
        
        recentList.remove(songId)
        recentList.add(0, songId)
        val limitedList = recentList.take(30)
        
        sharedPrefs.edit().putString("recently_played_ids", limitedList.joinToString(",")).apply()
        _recentlyPlayedIds.value = limitedList
    }

    private val _repeatMode = MutableStateFlow(RepeatMode.OFF)
    val repeatMode: StateFlow<RepeatMode> = _repeatMode.asStateFlow()

    private val _sleepTimer = MutableStateFlow<SleepTimer?>(null)
    val sleepTimer: StateFlow<SleepTimer?> = _sleepTimer.asStateFlow()

    /** "End of queue" plays through to the last song, whatever the repeat button says. */
    private val activeRepeatMode: RepeatMode
        get() = if (_sleepTimer.value == SleepTimer.EndOfQueue) RepeatMode.OFF else _repeatMode.value

    private val soundStore = SoundStore(context)
    private val savedSound = soundStore.load()

    private val _equalizerEnabled = MutableStateFlow(savedSound.isEqualizerOn)
    val equalizerEnabled: StateFlow<Boolean> = _equalizerEnabled.asStateFlow()

    private val _equalizerAvailable = MutableStateFlow(true)
    val equalizerAvailable: StateFlow<Boolean> = _equalizerAvailable.asStateFlow()

    private val _equalizerMinLevel = MutableStateFlow(-15)
    val equalizerMinLevel: StateFlow<Int> = _equalizerMinLevel.asStateFlow()

    private val _equalizerMaxLevel = MutableStateFlow(15)
    val equalizerMaxLevel: StateFlow<Int> = _equalizerMaxLevel.asStateFlow()

    private val _equalizerPreset = MutableStateFlow(savedSound.preset)
    val equalizerPreset: StateFlow<String> = _equalizerPreset.asStateFlow()

    private val _equalizerBands = MutableStateFlow(savedSound.bands)
    val equalizerBands: StateFlow<List<Int>> = _equalizerBands.asStateFlow()

    private val _isFadeEnabled = MutableStateFlow(savedSound.isCrossfadeOn)
    val isFadeEnabled: StateFlow<Boolean> = _isFadeEnabled.asStateFlow()

    private val _crossfadeDuration = MutableStateFlow(savedSound.crossfadeSeconds)
    val crossfadeDuration: StateFlow<Int> = _crossfadeDuration.asStateFlow()


    private var secondaryMediaPlayer: MediaPlayer? = null
    private var isCrossfading = false
    private var crossfadeJob: Job? = null
    private var crossfadeSong: SongEntity? = null // set once the next song has started

    val soundChoices: SoundChoices
        get() = SoundChoices(
            isCrossfadeOn = _isFadeEnabled.value,
            crossfadeSeconds = _crossfadeDuration.value,
            isVolumeNormalized = _volumeNormalizationEnabled.value,
            isEqualizerOn = _equalizerEnabled.value,
            preset = _equalizerPreset.value,
            bands = _equalizerBands.value
        )

    private fun saveSound() = soundStore.save(soundChoices)

    /** Changes every sound choice at once. The music keeps playing. */
    fun applySound(choices: SoundChoices) {
        _isFadeEnabled.value = choices.isCrossfadeOn
        _crossfadeDuration.value = choices.crossfadeSeconds.coerceIn(2, 10)
        _equalizerEnabled.value = choices.isEqualizerOn
        setEqualizerBandsDirect(choices.bands, choices.preset)
        if (_volumeNormalizationEnabled.value != choices.isVolumeNormalized) toggleVolumeNormalization()
    }

    fun setCrossfadeDuration(seconds: Int) {
        _crossfadeDuration.value = seconds.coerceIn(2, 10)
        saveSound()
    }

    private var equalizer: Equalizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var fadeJob: Job? = null

    private val _volumeNormalizationEnabled = MutableStateFlow(savedSound.isVolumeNormalized)
    val volumeNormalizationEnabled: StateFlow<Boolean> = _volumeNormalizationEnabled.asStateFlow()

    fun toggleVolumeNormalization() {
        _volumeNormalizationEnabled.value = !_volumeNormalizationEnabled.value
        saveSound()
        try {
            mediaPlayer?.audioSessionId?.let { initVolumeNormalizer(it) }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting audioSessionId for volume normalization", e)
        }
    }

    private fun initVolumeNormalizer(audioSessionId: Int) {
        try {
            loudnessEnhancer?.release()
            loudnessEnhancer = null
            if (audioSessionId != 0 && _volumeNormalizationEnabled.value) {
                loudnessEnhancer = LoudnessEnhancer(audioSessionId).apply {
                    setTargetGain(300) // 3dB gain for quieter audio with built-in limiter
                    enabled = true
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing LoudnessEnhancer for volume normalization", e)
        }
    }

    val equalizerPresets = mapOf(
        "Flat" to listOf(0, 0, 0, 0, 0),
        "Classical" to listOf(5, 3, -2, 4, 4),
        "Dance" to listOf(6, 0, 2, 4, 1),
        "Heavy Metal" to listOf(4, 1, 9, 3, 0),
        "Hip Hop" to listOf(5, 3, 0, 1, 5),
        "Jazz" to listOf(4, 2, -2, 2, 5),
        "Pop" to listOf(-2, -1, 5, 1, -2),
        "Rock" to listOf(5, 3, -5, 2, 6)
    )

    init {
        try {
            val dummy = Equalizer(0, 0)
            val range = dummy.bandLevelRange
            _equalizerMinLevel.value = (range[0] / 100).toInt()
            _equalizerMaxLevel.value = (range[1] / 100).toInt()
            dummy.release()
            _equalizerAvailable.value = true
        } catch (e: Exception) {
            Log.e(TAG, "Equalizer physical device check failed", e)
            _equalizerAvailable.value = false
        }

        try {
            val filter = android.content.IntentFilter(android.media.AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            context.registerReceiver(noisyReceiver, filter)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to register noisy receiver", e)
        }
        phoneRingMonitor.start()
        loadRecentlyPlayed()
    }

    fun setEqualizerEnabled(enabled: Boolean) {
        _equalizerEnabled.value = enabled
        saveSound()
        equalizer?.enabled = enabled
        if (enabled) {
            applyBandsToHardware()
        }
    }

    fun setEqualizerBand(bandIndex: Int, levelDb: Int) {
        if (bandIndex !in 0..4) return
        val current = _equalizerBands.value.toMutableList()
        current[bandIndex] = levelDb.coerceIn(_equalizerMinLevel.value, _equalizerMaxLevel.value)
        _equalizerBands.value = current
        _equalizerPreset.value = "Custom"
        saveSound()
        applyBandsToHardware()
    }

    fun setEqualizerPreset(presetName: String) {
        if (presetName == "Custom") {
            _equalizerPreset.value = "Custom"
            saveSound()
            return
        }
        val bands = equalizerPresets[presetName] ?: return
        _equalizerPreset.value = presetName
        _equalizerBands.value = bands
        saveSound()
        applyBandsToHardware()
    }

    fun setEqualizerBandsDirect(bands: List<Int>, presetName: String) {
        val coerced = bands.map { it.coerceIn(_equalizerMinLevel.value, _equalizerMaxLevel.value) }
        _equalizerBands.value = coerced
        _equalizerPreset.value = presetName
        saveSound()
        applyBandsToHardware()
    }

    fun toggleFadeEnabled() {
        _isFadeEnabled.value = !_isFadeEnabled.value
        saveSound()
    }

    private fun initEqualizer(audioSessionId: Int) {
        try {
            equalizer?.release()
            if (audioSessionId != 0) {
                equalizer = Equalizer(0, audioSessionId).apply {
                    val levels = _equalizerBands.value
                    val numBands = numberOfBands.toInt()
                    for (i in 0 until numBands) {
                        if (i in levels.indices) {
                            val millibels = (levels[i] * 100).toShort()
                            val range = bandLevelRange
                            val min = range[0]
                            val max = range[1]
                            val clamped = millibels.coerceIn(min, max)
                            setBandLevel(i.toShort(), clamped)
                        }
                    }
                    enabled = false
                    enabled = _equalizerEnabled.value
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing physical Equalizer", e)
        }
    }

    private fun applyBandsToHardware() {
        val eq = equalizer ?: return
        try {
            val numBands = eq.numberOfBands.toInt()
            val levels = _equalizerBands.value
            for (i in 0 until numBands) {
                if (i in levels.indices) {
                    val millibels = (levels[i] * 100).toShort()
                    val range = eq.bandLevelRange
                    val min = range[0]
                    val max = range[1]
                    val clamped = millibels.coerceIn(min, max)
                    eq.setBandLevel(i.toShort(), clamped)
                }
            }
            eq.enabled = false
            eq.enabled = _equalizerEnabled.value
        } catch (e: Exception) {
            Log.e(TAG, "Error applying bands to hardware", e)
        }
    }

    private fun fadeVolume(from: Float, to: Float, durationMs: Long, onEnd: () -> Unit = {}) {
        fadeJob?.cancel()
        fadeJob = coroutineScope.launch {
            val steps = 15
            val stepDelay = durationMs / steps
            val stepDelta = (to - from) / steps
            var currentVolume = from
            for (i in 0..steps) {
                setPrimaryVolume(currentVolume)
                currentVolume += stepDelta
                delay(stepDelay)
            }
            setPrimaryVolume(to)
            onEnd()
        }
    }

    private var originalQueue: List<SongEntity> = emptyList()

    private fun getSmartShuffledRemaining(currentSong: SongEntity?, remainingSongs: List<SongEntity>): List<SongEntity> {
        if (remainingSongs.isEmpty()) return emptyList()
        val currentCategory = currentSong?.let { getSongCategoryInternal(it) } ?: "Music"
        val playCountsPrefs = context.getSharedPreferences("music_play_counts", Context.MODE_PRIVATE)
        
        val mutableRemaining = remainingSongs.toMutableList()
        val result = mutableListOf<SongEntity>()
        
        while (mutableRemaining.isNotEmpty()) {
            val weights = mutableRemaining.map { song ->
                val playCount = playCountsPrefs.getInt(song.id.toString(), 0)
                val isSameGenre = getSongCategoryInternal(song) == currentCategory
                var weight = 1.0
                weight += playCount * 0.5
                if (isSameGenre) {
                    weight += 2.0
                }
                weight
            }
            val totalWeight = weights.sum()
            if (totalWeight <= 0) {
                mutableRemaining.shuffle()
                result.addAll(mutableRemaining)
                break
            }
            var randomValue = kotlin.random.Random.nextDouble() * totalWeight
            var selectedIdx = mutableRemaining.lastIndex
            for (i in mutableRemaining.indices) {
                randomValue -= weights[i]
                if (randomValue <= 0) {
                    selectedIdx = i
                    break
                }
            }
            result.add(mutableRemaining.removeAt(selectedIdx))
        }
        return result
    }

    private var sleepTimerJob: Job? = null

    fun setInitialSong(song: SongEntity) {
        if (_playbackState.value is PlaybackState.Idle) {
            _queue.value = listOf(song)
            originalQueue = listOf(song)
            _currentIndex.value = 0
            _duration.value = song.duration
            _currentPosition.value = 0L
            _playbackState.value = PlaybackState.Paused(song)
        }
    }

    /** The order to go back to when shuffle is turned off. */
    val unshuffledQueue: List<SongEntity> get() = originalQueue

    /** Shows edited details everywhere a copy of the song is kept. */
    fun updateSongDetails(song: SongEntity) {
        fun List<SongEntity>.updated() = map { if (it.id == song.id) song else it }
        _queue.value = _queue.value.updated()
        originalQueue = originalQueue.updated()
        when (val state = _playbackState.value) {
            is PlaybackState.Playing -> if (state.song.id == song.id) _playbackState.value = PlaybackState.Playing(song)
            is PlaybackState.Paused -> if (state.song.id == song.id) _playbackState.value = PlaybackState.Paused(song)
            else -> {}
        }
    }

    /**
     * Lets go of the song's file so it can be changed, keeping the position.
     * Returns true if it was playing, in which case call [resume] afterwards.
     */
    fun releaseFile(songId: Long): Boolean {
        resetCrossfade() // The next song may already be open
        val song = _queue.value.getOrNull(_currentIndex.value)
        if (song?.id != songId || mediaPlayer == null) return false
        val wasPlaying = playWhenReady
        pausePlayback(fade = false)
        stopProgressTracker()
        mediaPlayer?.release()
        mediaPlayer = null
        _playbackState.value = PlaybackState.Paused(song)
        return wasPlaying
    }

    /** Brings back the queue from the last time the app was open, paused where it stopped. */
    fun restoreQueue(saved: RestoredQueue) {
        val song = saved.songs.getOrNull(saved.index) ?: return
        if (_playbackState.value !is PlaybackState.Idle) return
        originalQueue = saved.unshuffledSongs
        _queue.value = saved.songs
        _currentIndex.value = saved.index
        _isShuffleEnabled.value = saved.isShuffled
        _repeatMode.value = saved.repeatMode
        _duration.value = song.duration
        _currentPosition.value = saved.positionMs
        _playbackState.value = PlaybackState.Paused(song)
    }

    fun setPlaylist(songs: List<SongEntity>, startIndex: Int = 0) {
        originalQueue = songs
        if (songs.isEmpty()) {
            _queue.value = emptyList()
            _currentIndex.value = -1
            return
        }
        if (_isShuffleEnabled.value) {
            val shuffled = songs.toMutableList()
            if (startIndex in shuffled.indices) {
                val startSong = shuffled.removeAt(startIndex)
                val remaining = if (_isSmartShuffleEnabled.value) {
                    getSmartShuffledRemaining(startSong, shuffled)
                } else {
                    shuffled.shuffled()
                }
                val newQueue = mutableListOf(startSong)
                newQueue.addAll(remaining)
                _queue.value = newQueue
                _currentIndex.value = 0
            } else {
                val shuffledSongs = if (_isSmartShuffleEnabled.value) {
                    getSmartShuffledRemaining(null, shuffled)
                } else {
                    shuffled.shuffled()
                }
                _queue.value = shuffledSongs
                _currentIndex.value = 0
            }
        } else {
            _queue.value = songs
            _currentIndex.value = if (startIndex in songs.indices) startIndex else 0
        }
    }

    fun playCurrentIndex() {
        val currentQueue = _queue.value
        val curIndex = _currentIndex.value
        if (currentQueue.isEmpty() || curIndex !in currentQueue.indices) {
            _playbackState.value = PlaybackState.Error("Playlist is empty or index invalid")
            return
        }
        play(currentQueue[curIndex])
    }

    fun playQueueIndex(index: Int) {
        val currentQueue = _queue.value
        if (index in currentQueue.indices) {
            _currentIndex.value = index
            play(currentQueue[index])
        }
    }

    fun play(song: SongEntity, startAtMs: Long = 0L) {
        focusPolicy.onUserAction()
        resetCrossfade()
        fadeJob?.cancel()
        stopProgressTracker()
        val canPlay = requestAudioFocus()
        _playbackState.value = PlaybackState.Loading
        _currentPosition.value = startAtMs
        _duration.value = song.duration

        // Update currentIndex if song is in queue
        val currentQueue = _queue.value
        val idx = currentQueue.indexOfFirst { it.id == song.id }
        if (idx != -1) {
            _currentIndex.value = idx
        } else {
            val newQueue = currentQueue.toMutableList()
            val insertIdx = _currentIndex.value + 1
            if (insertIdx in 0..newQueue.size) {
                newQueue.add(insertIdx, song)
                _queue.value = newQueue
                _currentIndex.value = insertIdx
            } else {
                newQueue.add(song)
                _queue.value = newQueue
                _currentIndex.value = newQueue.lastIndex
            }
        }

        mediaPlayer?.release()
        mediaPlayer = null
        playWhenReady = canPlay
        if (!canPlay) {
            _playbackState.value = PlaybackState.Paused(song)
            return
        }
        recordPlay(song)

        try {
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(context, Uri.parse(song.dataUri))
                
                setOnPreparedListener { mp ->
                    initEqualizer(mp.audioSessionId)
                    initVolumeNormalizer(mp.audioSessionId)
                    _duration.value = mp.duration.toLong()
                    if (startAtMs > 0 && startAtMs < mp.duration - 1000) {
                        mp.seekTo(startAtMs.toInt())
                    } else {
                        _currentPosition.value = 0L
                    }
                    if (playWhenReady) {
                        startPrimary(mp, song, fadeInMs = 500)
                    } else {
                        _playbackState.value = PlaybackState.Paused(song)
                    }
                }

                setOnCompletionListener { onPlayerCompleted(it) }

                setOnErrorListener { _, what, extra ->
                    Log.e(TAG, "MediaPlayer error: what=$what, extra=$extra")
                    playWhenReady = false
                    _playbackState.value = PlaybackState.Error("Failed to play song. Error code: $what")
                    stopProgressTracker()
                    false
                }

                prepareAsync()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error playing song", e)
            abandonAudioFocus()
            _playbackState.value = PlaybackState.Error("Error: ${e.localizedMessage}")
        }
    }

    private fun recordPlay(song: SongEntity) {
        // Play count for Smart Shuffle
        val playCountsPrefs = context.getSharedPreferences("music_play_counts", Context.MODE_PRIVATE)
        val currentCount = playCountsPrefs.getInt(song.id.toString(), 0)
        playCountsPrefs.edit().putInt(song.id.toString(), currentCount + 1).apply()

        recordRecentlyPlayed(song.id)
    }

    private fun startPrimary(mp: MediaPlayer, song: SongEntity, fadeInMs: Long) {
        fadeJob?.cancel()
        setPrimaryVolume(if (_isFadeEnabled.value) 0f else 1f)
        mp.start()
        _playbackState.value = PlaybackState.Playing(song)
        startProgressTracker()
        if (_isFadeEnabled.value) {
            fadeVolume(0f, 1f, fadeInMs)
        }
    }

    private fun onPlayerCompleted(mp: MediaPlayer) {
        if (mp !== mediaPlayer) return
        if (isCrossfading) {
            // The old song ended just before the blend did, so the next one is already playing
            if (crossfadeSong != null) {
                finishCrossfade()
                return
            }
            resetCrossfade()
        }
        _currentPosition.value = _duration.value
        stopProgressTracker()
        handleSongCompletion()
    }

    private fun handleSongCompletion() {
        if (_sleepTimer.value == SleepTimer.EndOfTrack) {
            stopAfterTrack()
            return
        }
        val currentMode = activeRepeatMode
        val currentQueue = _queue.value
        val curIndex = _currentIndex.value

        when (currentMode) {
            RepeatMode.ONE -> {
                playCurrentIndex()
            }
            RepeatMode.ALL -> {
                playNext()
            }
            RepeatMode.OFF -> {
                if (currentQueue.isNotEmpty() && curIndex < currentQueue.lastIndex) {
                    playNext()
                } else {
                    finishQueue()
                }
            }
        }
    }

    private fun finishQueue() {
        if (_sleepTimer.value == SleepTimer.EndOfQueue) _sleepTimer.value = null
        abandonAudioFocus()
        _playbackState.value = PlaybackState.Idle
        _currentPosition.value = 0L
    }

    /** Leaves the next song ready but paused, so pressing play carries on from there. */
    private fun stopAfterTrack() {
        _sleepTimer.value = null
        val songs = _queue.value
        val nextIndex = when (_repeatMode.value) {
            RepeatMode.ONE -> _currentIndex.value
            RepeatMode.ALL -> if (_currentIndex.value >= songs.lastIndex) 0 else _currentIndex.value + 1
            RepeatMode.OFF -> _currentIndex.value + 1
        }
        val nextSong = songs.getOrNull(nextIndex)
        if (nextSong == null) {
            finishQueue()
            return
        }
        abandonAudioFocus()
        mediaPlayer?.release()
        mediaPlayer = null
        _currentIndex.value = nextIndex
        _duration.value = nextSong.duration
        _currentPosition.value = 0L
        _playbackState.value = PlaybackState.Paused(nextSong)
    }

    fun togglePlayPause() {
        if (playWhenReady) pause() else playOrResume()
    }

    /** Resumes the current song, or starts the queue if nothing is loaded. */
    fun playOrResume() {
        val state = _playbackState.value
        if (state is PlaybackState.Idle || state is PlaybackState.Error) {
            if (_queue.value.isNotEmpty()) playCurrentIndex()
        } else {
            resume()
        }
    }

    fun pause() {
        focusPolicy.onUserAction()
        pausePlayback(fade = _isFadeEnabled.value)
    }

    private fun pausePlayback(fade: Boolean) {
        playWhenReady = false
        resetCrossfade()
        fadeJob?.cancel()
        val song = (_playbackState.value as? PlaybackState.Playing)?.song ?: return
        if (fade) {
            fadeVolume(primaryVolume, 0f, 400) { finishPause(song) }
        } else {
            finishPause(song)
        }
    }

    private fun finishPause(song: SongEntity) {
        try {
            mediaPlayer?.let { if (it.isPlaying) it.pause() }
        } catch (e: IllegalStateException) {
            Log.e(TAG, "Error pausing player", e)
        }
        stopProgressTracker()
        _playbackState.value = PlaybackState.Paused(song)
    }

    fun resume() {
        focusPolicy.onUserAction()
        when (val state = _playbackState.value) {
            is PlaybackState.Paused -> {
                val mp = mediaPlayer
                if (mp == null) {
                    // The song was restored at launch, or could not start during a call
                    play(state.song, startAtMs = _currentPosition.value)
                    return
                }
                if (!requestAudioFocus()) return
                playWhenReady = true
                try {
                    startPrimary(mp, state.song, fadeInMs = 400)
                } catch (e: IllegalStateException) {
                    Log.e(TAG, "Error in resume()", e)
                    play(state.song)
                }
            }
            is PlaybackState.Playing -> if (!playWhenReady) {
                // Play was pressed again while the song was fading out
                playWhenReady = true
                fadeVolume(primaryVolume, 1f, 400)
            }
            is PlaybackState.Loading -> playWhenReady = true
            else -> {}
        }
    }

    fun seekTo(positionMs: Long) {
        resetCrossfade()
        if (mediaPlayer == null && _playbackState.value is PlaybackState.Paused) {
            // Restored at launch and not loaded yet, so playback will start from here
            _currentPosition.value = positionMs
            return
        }
        mediaPlayer?.let { mp ->
            try {
                mp.seekTo(positionMs.toInt())
                _currentPosition.value = positionMs
            } catch (e: Exception) {
                Log.e(TAG, "Error in seekTo()", e)
            }
        }
    }

    fun playNext() {
        val currentQueue = _queue.value
        if (currentQueue.isEmpty()) return

        _currentIndex.value = (_currentIndex.value + 1) % currentQueue.size
        playCurrentIndex()
    }

    fun playPrevious() {
        val currentQueue = _queue.value
        if (currentQueue.isEmpty()) return

        val curIndex = _currentIndex.value
        _currentIndex.value = if (curIndex - 1 < 0) currentQueue.size - 1 else curIndex - 1
        playCurrentIndex()
    }

    fun toggleShuffle() {
        _isShuffleEnabled.value = !_isShuffleEnabled.value
        val currentQueue = _queue.value
        val curIndex = _currentIndex.value
        if (currentQueue.isEmpty()) return

        val currentSong = if (curIndex in currentQueue.indices) currentQueue[curIndex] else null

        if (_isShuffleEnabled.value) {
            if (currentSong != null) {
                val remaining = currentQueue.filter { it.id != currentSong.id }
                val shuffledRemaining = if (_isSmartShuffleEnabled.value) {
                    getSmartShuffledRemaining(currentSong, remaining)
                } else {
                    remaining.shuffled()
                }
                val newQueue = mutableListOf(currentSong)
                newQueue.addAll(shuffledRemaining)
                _queue.value = newQueue
                _currentIndex.value = 0
            } else {
                val shuffledQueue = if (_isSmartShuffleEnabled.value) {
                    getSmartShuffledRemaining(null, currentQueue)
                } else {
                    currentQueue.shuffled()
                }
                _queue.value = shuffledQueue
                _currentIndex.value = 0
            }
        } else {
            if (originalQueue.isNotEmpty()) {
                val originalIndex = if (currentSong != null) originalQueue.indexOfFirst { it.id == currentSong.id } else -1
                _queue.value = originalQueue
                _currentIndex.value = if (originalIndex != -1) originalIndex else 0
            }
        }
    }

    fun toggleRepeatMode() {
        val nextMode = when (_repeatMode.value) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        _repeatMode.value = nextMode
    }

    /** Null turns it off. */
    fun setSleepTimer(timer: SleepTimer?) {
        sleepTimerJob?.cancel()
        _sleepTimer.value = timer
        // The next song may already be fading in, although the music should now stop before it
        if (isCrossfading && nextCrossfadeSong() == null) resetCrossfade()
        if (timer !is SleepTimer.Countdown) return
        sleepTimerJob = coroutineScope.launch {
            for (secondsLeft in timer.secondsLeft - 1 downTo 1) {
                delay(1000)
                _sleepTimer.value = SleepTimer.Countdown(secondsLeft)
            }
            delay(1000)
            _sleepTimer.value = null
            pause()
        }
    }

    fun addToQueue(song: SongEntity) {
        val currentQueue = _queue.value.toMutableList()
        currentQueue.add(song)
        _queue.value = currentQueue
        if (_currentIndex.value == -1) {
            _currentIndex.value = 0
        }
    }

    fun insertPlayNext(song: SongEntity) {
        val currentQueue = _queue.value.toMutableList()
        val curIdx = _currentIndex.value
        val insertIdx = if (curIdx == -1) 0 else curIdx + 1
        currentQueue.add(insertIdx, song)
        _queue.value = currentQueue
        if (_currentIndex.value == -1) {
            _currentIndex.value = 0
        }
    }

    fun removeFromQueue(index: Int) {
        val currentQueue = _queue.value.toMutableList()
        if (index !in currentQueue.indices) return

        val curIdx = _currentIndex.value
        currentQueue.removeAt(index)
        _queue.value = currentQueue

        if (currentQueue.isEmpty()) {
            _currentIndex.value = -1
            focusPolicy.onUserAction()
            pausePlayback(fade = false)
            mediaPlayer?.release()
            mediaPlayer = null
            abandonAudioFocus()
            _playbackState.value = PlaybackState.Idle
        } else {
            if (curIdx == index) {
                val nextIdx = if (index >= currentQueue.size) 0 else index
                _currentIndex.value = nextIdx
                playCurrentIndex()
            } else if (curIdx > index) {
                _currentIndex.value = curIdx - 1
            }
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val currentQueue = _queue.value.toMutableList()
        if (fromIndex !in currentQueue.indices || toIndex !in currentQueue.indices) return

        val item = currentQueue.removeAt(fromIndex)
        currentQueue.add(toIndex, item)
        _queue.value = currentQueue

        val curIdx = _currentIndex.value
        if (curIdx == fromIndex) {
            _currentIndex.value = toIndex
        } else if (curIdx in (fromIndex + 1)..toIndex) {
            _currentIndex.value = curIdx - 1
        } else if (curIdx in toIndex..<fromIndex) {
            _currentIndex.value = curIdx + 1
        }
    }

    fun release() {
        try {
            context.unregisterReceiver(noisyReceiver)
        } catch (e: Exception) {
            Log.e(TAG, "Error unregistering noisy receiver", e)
        }
        abandonAudioFocus()
        phoneRingMonitor.stop()
        stopProgressTracker()
        sleepTimerJob?.cancel()
        fadeJob?.cancel()
        crossfadeJob?.cancel()
        equalizer?.release()
        equalizer = null
        loudnessEnhancer?.release()
        loudnessEnhancer = null
        mediaPlayer?.release()
        mediaPlayer = null
        secondaryMediaPlayer?.release()
        secondaryMediaPlayer = null
    }

    private fun resetCrossfade() {
        if (!isCrossfading) return
        isCrossfading = false
        crossfadeSong = null
        crossfadeJob?.cancel()
        secondaryMediaPlayer?.release()
        secondaryMediaPlayer = null
        setPrimaryVolume(1f)
    }

    /** The song to blend into, or null when playback should repeat or end instead. */
    private fun nextCrossfadeSong(): SongEntity? {
        if (_sleepTimer.value == SleepTimer.EndOfTrack) return null
        val currentQueue = _queue.value
        val nextIndex = _currentIndex.value + 1
        return when (activeRepeatMode) {
            RepeatMode.ONE -> null
            RepeatMode.ALL -> if (currentQueue.isEmpty()) null else currentQueue[nextIndex % currentQueue.size]
            RepeatMode.OFF -> currentQueue.getOrNull(nextIndex)
        }
    }

    private fun triggerCrossfade() {
        val nextSong = nextCrossfadeSong() ?: return
        isCrossfading = true
        crossfadeSong = null

        try {
            secondaryMediaPlayer?.release()
            secondaryMediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                mediaPlayer?.audioSessionId?.let { if (it != 0) audioSessionId = it }
                if (nextSong.isDemo) {
                    setDataSource(nextSong.dataUri)
                } else {
                    setDataSource(context, Uri.parse(nextSong.dataUri))
                }
                setVolume(0f, 0f)
                setOnPreparedListener { startCrossfade(it, nextSong) }
                setOnCompletionListener { onPlayerCompleted(it) }
                setOnErrorListener { mp, what, extra ->
                    Log.e(TAG, "Next song failed: what=$what, extra=$extra")
                    // Before the blend ends, let the current song finish. After it, treat this as the current song.
                    if (mp === secondaryMediaPlayer) {
                        resetCrossfade()
                        true
                    } else {
                        false
                    }
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Crossfade failed to prepare next track", e)
            resetCrossfade()
        }
    }

    private fun startCrossfade(next: MediaPlayer, nextSong: SongEntity) {
        if (next !== secondaryMediaPlayer) return
        next.start()
        crossfadeSong = nextSong
        fadeJob?.cancel()
        crossfadeJob = coroutineScope.launch {
            val fadeSteps = 20
            val stepDelay = _crossfadeDuration.value * 1000L / fadeSteps
            for (step in 1..fadeSteps) {
                val alpha = step.toFloat() / fadeSteps
                setPrimaryVolume(1f - alpha)
                setScaledVolume(next, alpha)
                delay(stepDelay)
            }
            finishCrossfade()
        }
    }

    /** Makes the song that was fading in the current one. */
    private fun finishCrossfade() {
        val next = secondaryMediaPlayer ?: return
        val nextSong = crossfadeSong ?: return
        isCrossfading = false
        crossfadeSong = null
        crossfadeJob?.cancel()
        secondaryMediaPlayer = null
        mediaPlayer?.release()
        mediaPlayer = next
        setPrimaryVolume(1f)

        val currentQueue = _queue.value
        val nextIndex = if (currentQueue.isEmpty()) -1 else (_currentIndex.value + 1) % currentQueue.size
        _currentIndex.value = if (currentQueue.getOrNull(nextIndex)?.id == nextSong.id) {
            nextIndex
        } else {
            currentQueue.indexOfFirst { it.id == nextSong.id }.takeIf { it >= 0 } ?: _currentIndex.value
        }
        recordPlay(nextSong)
        _duration.value = next.duration.toLong()
        _currentPosition.value = next.currentPosition.toLong()
        _playbackState.value = PlaybackState.Playing(nextSong)
    }

    private fun startProgressTracker() {
        progressJob?.cancel()
        progressJob = coroutineScope.launch {
            while (true) {
                mediaPlayer?.let { mp ->
                    try {
                        if (mp.isPlaying) {
                            val currentPos = mp.currentPosition.toLong()
                            _currentPosition.value = currentPos

                            val dur = _duration.value
                            if (playWhenReady && !isCrossfading && _isFadeEnabled.value && dur > 0 && currentPos >= dur - (_crossfadeDuration.value * 1000)) {
                                triggerCrossfade()
                            }
                        }
                    } catch (e: Exception) {
                        // Safe ignore if MediaPlayer gets released or is in non-playable state
                    }
                }
                delay(100)
            }
        }
    }

    private fun stopProgressTracker() {
        progressJob?.cancel()
        progressJob = null
    }
}
