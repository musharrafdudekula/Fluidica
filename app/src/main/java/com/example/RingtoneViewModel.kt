package com.example

import android.app.Application
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RingtoneUiState(
    val range: RingtoneRange? = null, // Null while the song is being opened
    val waveform: List<Float> = emptyList(),
    val hasFade: Boolean = true,
    val isPreviewing: Boolean = false,
    val previewMs: Long = 0L,
    val isSaving: Boolean = false
)

class RingtoneViewModel(application: Application) : AndroidViewModel(application) {
    private val maker = RingtoneMaker(application)
    private val _state = MutableStateFlow(RingtoneUiState())
    val state: StateFlow<RingtoneUiState> = _state.asStateFlow()

    private var song: SongEntity? = null
    private var loadJob: Job? = null
    private var previewJob: Job? = null
    private var player: MediaPlayer? = null
    private var savedRingtone: Uri? = null

    fun open(newSong: SongEntity, startAtMs: Long) {
        if (song?.id == newSong.id) return // The screen was only rotated
        song = newSong
        _state.value = RingtoneUiState()
        loadJob = viewModelScope.launch {
            val durationMs = try {
                maker.readDurationMs(newSong)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Couldn't read the song", e)
                newSong.duration
            }.coerceAtLeast(1L)
            _state.update { it.copy(range = RingtoneRange.startingAt(startAtMs, durationMs)) }
            try {
                maker.readWaveform(newSong, durationMs, WAVEFORM_BARS) { bars -> _state.update { it.copy(waveform = bars) } }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The part can still be picked by time and by ear
                Log.w(TAG, "Couldn't draw the waveform", e)
            }
        }
    }

    fun close() {
        stopPreview()
        loadJob?.cancel()
        song = null
        savedRingtone = null
        _state.value = RingtoneUiState()
    }

    fun changeRange(change: (RingtoneRange) -> RingtoneRange) {
        stopPreview()
        _state.update { it.copy(range = it.range?.let(change)) }
    }

    fun setFade(isOn: Boolean) {
        _state.update { it.copy(hasFade = isOn) }
    }

    fun togglePreview() {
        if (_state.value.isPreviewing) stopPreview() else startPreview()
    }

    private fun startPreview() {
        val song = song ?: return
        val range = _state.value.range ?: return
        _state.update { it.copy(isPreviewing = true, previewMs = range.startMs) }
        try {
            player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(getApplication<Application>(), Uri.parse(song.dataUri))
                setOnPreparedListener { playPart(it, range) }
                setOnErrorListener { _, _, _ ->
                    stopPreview()
                    showMessage("This song can't be played.")
                    true
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Preview failed", e)
            stopPreview()
            showMessage("This song can't be played.")
        }
    }

    private fun playPart(preview: MediaPlayer, range: RingtoneRange) {
        if (preview !== player) return
        fun seekToStart() {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                preview.seekTo(range.startMs, MediaPlayer.SEEK_CLOSEST)
            } else {
                preview.seekTo(range.startMs.toInt())
            }
        }
        seekToStart()
        preview.start()
        previewJob = viewModelScope.launch {
            while (true) {
                // Starts again at the end, like a phone that keeps ringing
                if (!preview.isPlaying || preview.currentPosition >= range.endMs) {
                    seekToStart()
                    preview.start()
                }
                val position = preview.currentPosition.toLong().coerceIn(range.startMs, range.endMs)
                val volume = if (_state.value.hasFade) {
                    minOf(
                        1f,
                        (position - range.startMs + 30f) / RingtoneMaker.FADE_IN_MS,
                        (range.endMs - position).toFloat() / RingtoneMaker.FADE_OUT_MS
                    )
                } else {
                    1f
                }
                preview.setVolume(volume, volume)
                _state.update { it.copy(previewMs = position) }
                delay(40)
            }
        }
    }

    fun stopPreview() {
        previewJob?.cancel()
        previewJob = null
        player?.release()
        player = null
        _state.update { it.copy(isPreviewing = false) }
    }

    val canSetRingtone: Boolean get() = Settings.System.canWrite(getApplication<Application>())

    /** [onSaved] runs once the ringtone is on the phone, but before it is set. */
    fun save(onSaved: () -> Unit) {
        val song = song ?: return
        val state = _state.value
        val range = state.range ?: return
        if (state.isSaving) return
        stopPreview()
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                savedRingtone = maker.create(song, range, state.hasFade)
                onSaved()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Couldn't make the ringtone", e)
                showMessage("Couldn't make a ringtone from this song.")
            } finally {
                _state.update { it.copy(isSaving = false) }
            }
        }
    }

    /** Sets the saved ringtone if the user allowed it. It stays on the phone either way. */
    fun setSavedRingtone() {
        val uri = savedRingtone ?: return
        savedRingtone = null
        val isSet = canSetRingtone && try {
            maker.setAsRingtone(uri)
            true
        } catch (e: RuntimeException) {
            Log.w(TAG, "Couldn't set the ringtone", e)
            false
        }
        showMessage(if (isSet) "Ringtone set." else "Ringtone saved. You can choose it in your phone's sound settings.")
    }

    private fun showMessage(message: String) {
        Toast.makeText(getApplication<Application>(), message, Toast.LENGTH_LONG).show()
    }

    override fun onCleared() {
        stopPreview()
    }

    companion object {
        const val WAVEFORM_BARS = 120
        private const val TAG = "RingtoneViewModel"
    }
}
