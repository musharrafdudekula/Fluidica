package com.example

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.util.Log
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
                pause()
            }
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

    private val _sleepTimerRemaining = MutableStateFlow<Long?>(null) // in seconds
    val sleepTimerRemaining: StateFlow<Long?> = _sleepTimerRemaining.asStateFlow()

    private val _equalizerEnabled = MutableStateFlow(true)
    val equalizerEnabled: StateFlow<Boolean> = _equalizerEnabled.asStateFlow()

    private val _equalizerAvailable = MutableStateFlow(true)
    val equalizerAvailable: StateFlow<Boolean> = _equalizerAvailable.asStateFlow()

    private val _equalizerMinLevel = MutableStateFlow(-15)
    val equalizerMinLevel: StateFlow<Int> = _equalizerMinLevel.asStateFlow()

    private val _equalizerMaxLevel = MutableStateFlow(15)
    val equalizerMaxLevel: StateFlow<Int> = _equalizerMaxLevel.asStateFlow()

    private val _equalizerPreset = MutableStateFlow("Flat")
    val equalizerPreset: StateFlow<String> = _equalizerPreset.asStateFlow()

    private val _equalizerBands = MutableStateFlow(listOf(0, 0, 0, 0, 0))
    val equalizerBands: StateFlow<List<Int>> = _equalizerBands.asStateFlow()

    private val _isFadeEnabled = MutableStateFlow(false)
    val isFadeEnabled: StateFlow<Boolean> = _isFadeEnabled.asStateFlow()

    private val _crossfadeDuration = MutableStateFlow(5)
    val crossfadeDuration: StateFlow<Int> = _crossfadeDuration.asStateFlow()

    private val _audioAmplitude = MutableStateFlow(0f)
    val audioAmplitude: StateFlow<Float> = _audioAmplitude.asStateFlow()

    private var secondaryMediaPlayer: MediaPlayer? = null
    private var isCrossfading = false

    fun setCrossfadeDuration(seconds: Int) {
        _crossfadeDuration.value = seconds.coerceIn(2, 10)
    }

    private var equalizer: Equalizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var fadeJob: Job? = null

    private val _volumeNormalizationEnabled = MutableStateFlow(true)
    val volumeNormalizationEnabled: StateFlow<Boolean> = _volumeNormalizationEnabled.asStateFlow()

    fun toggleVolumeNormalization() {
        _volumeNormalizationEnabled.value = !_volumeNormalizationEnabled.value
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
        loadRecentlyPlayed()
    }

    fun setEqualizerEnabled(enabled: Boolean) {
        _equalizerEnabled.value = enabled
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
        applyBandsToHardware()
    }

    fun setEqualizerPreset(presetName: String) {
        if (presetName == "Custom") {
            _equalizerPreset.value = "Custom"
            return
        }
        val bands = equalizerPresets[presetName] ?: return
        _equalizerPreset.value = presetName
        _equalizerBands.value = bands
        applyBandsToHardware()
    }

    fun setEqualizerBandsDirect(bands: List<Int>, presetName: String) {
        val coerced = bands.map { it.coerceIn(_equalizerMinLevel.value, _equalizerMaxLevel.value) }
        _equalizerBands.value = coerced
        _equalizerPreset.value = presetName
        applyBandsToHardware()
    }

    fun toggleFadeEnabled() {
        _isFadeEnabled.value = !_isFadeEnabled.value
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
                mediaPlayer?.let { mp ->
                    try {
                        mp.setVolume(currentVolume, currentVolume)
                    } catch (e: Exception) {
                        // ignore if player is released in the middle
                    }
                }
                currentVolume += stepDelta
                delay(stepDelay)
            }
            mediaPlayer?.let { mp ->
                try {
                    mp.setVolume(to, to)
                } catch (e: Exception) {
                    // ignore
                }
            }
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

    fun play(song: SongEntity) {
        resetCrossfade()
        stopProgressTracker()
        _playbackState.value = PlaybackState.Loading
        _currentPosition.value = 0L
        _duration.value = song.duration

        // Record play count for Smart Shuffle
        val playCountsPrefs = context.getSharedPreferences("music_play_counts", Context.MODE_PRIVATE)
        val currentCount = playCountsPrefs.getInt(song.id.toString(), 0)
        playCountsPrefs.edit().putInt(song.id.toString(), currentCount + 1).apply()

        // Record to recently played tracks list
        recordRecentlyPlayed(song.id)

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

        try {
            mediaPlayer?.release()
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
                    if (_isFadeEnabled.value) {
                        mp.setVolume(0f, 0f)
                        mp.start()
                        fadeVolume(0f, 1f, 500)
                    } else {
                        mp.setVolume(1f, 1f)
                        mp.start()
                    }
                    _playbackState.value = PlaybackState.Playing(song)
                    _duration.value = mp.duration.toLong()
                    startProgressTracker()
                }

                setOnCompletionListener {
                    _currentPosition.value = _duration.value
                    stopProgressTracker()
                    handleSongCompletion()
                }

                setOnErrorListener { _, what, extra ->
                    Log.e(TAG, "MediaPlayer error: what=$what, extra=$extra")
                    _playbackState.value = PlaybackState.Error("Failed to play song. Error code: $what")
                    stopProgressTracker()
                    false
                }

                prepareAsync()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error playing song", e)
            _playbackState.value = PlaybackState.Error("Error: ${e.localizedMessage}")
        }
    }

    private fun handleSongCompletion() {
        val currentMode = _repeatMode.value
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
                    _playbackState.value = PlaybackState.Idle
                    _currentPosition.value = 0L
                }
            }
        }
    }

    fun togglePlayPause() {
        val state = _playbackState.value
        if (state is PlaybackState.Playing) {
            pause()
        } else if (state is PlaybackState.Paused) {
            resume()
        } else if (state is PlaybackState.Idle && _queue.value.isNotEmpty()) {
            playCurrentIndex()
        }
    }

    fun pause() {
        resetCrossfade()
        val state = _playbackState.value
        if (state is PlaybackState.Playing) {
            mediaPlayer?.let { mp ->
                try {
                    if (mp.isPlaying) {
                        if (_isFadeEnabled.value) {
                            fadeVolume(1f, 0f, 400) {
                                try {
                                    if (mp.isPlaying) {
                                        mp.pause()
                                    }
                                    _playbackState.value = PlaybackState.Paused(state.song)
                                    stopProgressTracker()
                                } catch (e: Exception) {
                                    Log.e(TAG, "Error pausing player during fade", e)
                                }
                            }
                        } else {
                            mp.pause()
                            _playbackState.value = PlaybackState.Paused(state.song)
                            stopProgressTracker()
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error in pause()", e)
                }
            }
        }
    }

    fun resume() {
        resetCrossfade()
        val state = _playbackState.value
        if (state is PlaybackState.Paused) {
            mediaPlayer?.let { mp ->
                try {
                    if (_isFadeEnabled.value) {
                        mp.setVolume(0f, 0f)
                        mp.start()
                        _playbackState.value = PlaybackState.Playing(state.song)
                        startProgressTracker()
                        fadeVolume(0f, 1f, 400)
                    } else {
                        mp.setVolume(1f, 1f)
                        mp.start()
                        _playbackState.value = PlaybackState.Playing(state.song)
                        startProgressTracker()
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error in resume()", e)
                }
            }
        }
    }

    fun seekTo(positionMs: Long) {
        resetCrossfade()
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

    fun setSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _sleepTimerRemaining.value = null
            return
        }
        _sleepTimerRemaining.value = minutes * 60L
        sleepTimerJob = coroutineScope.launch {
            while (true) {
                delay(1000)
                val remaining = _sleepTimerRemaining.value
                if (remaining != null) {
                    if (remaining > 1) {
                        _sleepTimerRemaining.value = remaining - 1
                    } else {
                        _sleepTimerRemaining.value = null
                        pause()
                        break
                    }
                } else {
                    break
                }
            }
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
            pause()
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
        stopProgressTracker()
        sleepTimerJob?.cancel()
        fadeJob?.cancel()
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
        if (isCrossfading) {
            secondaryMediaPlayer?.let {
                try {
                    it.stop()
                    it.release()
                } catch (e: Exception) {}
            }
            secondaryMediaPlayer = null
            isCrossfading = false
            mediaPlayer?.let {
                try {
                    it.setVolume(1f, 1f)
                } catch (e: Exception) {}
            }
        }
    }

    private fun triggerCrossfade() {
        val currentQueue = _queue.value
        if (currentQueue.isEmpty()) return
        isCrossfading = true
        
        val nextIdx = (_currentIndex.value + 1) % currentQueue.size
        val nextSong = currentQueue[nextIdx]
        
        secondaryMediaPlayer?.release()
        secondaryMediaPlayer = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            mediaPlayer?.let { primary ->
                try {
                    val sessionId = primary.audioSessionId
                    if (sessionId != 0) {
                        audioSessionId = sessionId
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to set audio session ID on secondary player", e)
                }
            }
            try {
                if (nextSong.isDemo) {
                    setDataSource(nextSong.dataUri)
                } else {
                    setDataSource(context, Uri.parse(nextSong.dataUri))
                }
                setVolume(0f, 0f)
                prepareAsync()
                setOnPreparedListener { mp2 ->
                    mp2.start()
                    coroutineScope.launch {
                        val fadeSteps = 20
                        val fadeDurationMs = _crossfadeDuration.value * 1000L
                        val delayMs = fadeDurationMs / fadeSteps
                        
                        for (step in 1..fadeSteps) {
                            if (!isCrossfading) break
                            val alpha = step.toFloat() / fadeSteps
                            mediaPlayer?.let { mp1 ->
                                try { mp1.setVolume(1f - alpha, 1f - alpha) } catch (e: Exception) {}
                            }
                            try { mp2.setVolume(alpha, alpha) } catch (e: Exception) {}
                            delay(delayMs)
                        }
                        
                        if (isCrossfading) {
                            mediaPlayer?.let { mp1 ->
                                try {
                                    if (mp1.isPlaying) mp1.stop()
                                    mp1.release()
                                } catch (e: Exception) {}
                            }
                            mediaPlayer = mp2
                            secondaryMediaPlayer = null
                            _currentIndex.value = nextIdx
                            _playbackState.value = PlaybackState.Playing(nextSong)
                            _duration.value = mp2.duration.toLong()
                            isCrossfading = false
                        }
                    }
                }
                setOnErrorListener { _, _, _ ->
                    isCrossfading = false
                    secondaryMediaPlayer?.release()
                    secondaryMediaPlayer = null
                    true
                }
            } catch (e: Exception) {
                isCrossfading = false
                Log.e(TAG, "Crossfade failed to prepare next track", e)
                secondaryMediaPlayer?.release()
                secondaryMediaPlayer = null
            }
        }
    }

    private fun startProgressTracker() {
        progressJob?.cancel()
        progressJob = coroutineScope.launch {
            var simTick = 0f
            while (true) {
                mediaPlayer?.let { mp ->
                    try {
                        if (mp.isPlaying) {
                            val currentPos = mp.currentPosition.toLong()
                            _currentPosition.value = currentPos
                            
                            simTick += 0.2f
                            val base = 0.4f + 0.3f * kotlin.math.sin(simTick)
                            val noise = 0.3f * kotlin.random.Random.nextFloat()
                            _audioAmplitude.value = (base + noise).coerceIn(0.1f, 1.0f)

                            val dur = _duration.value
                            if (!isCrossfading && _isFadeEnabled.value && dur > 0 && currentPos >= dur - (_crossfadeDuration.value * 1000)) {
                                triggerCrossfade()
                            }
                        } else {
                            _audioAmplitude.value = 0f
                        }
                    } catch (e: Exception) {
                        // Safe ignore if MediaPlayer gets released or is in non-playable state
                        _audioAmplitude.value = 0f
                    }
                }
                delay(100)
            }
        }
    }

    private fun stopProgressTracker() {
        progressJob?.cancel()
        progressJob = null
        _audioAmplitude.value = 0f
    }
}
