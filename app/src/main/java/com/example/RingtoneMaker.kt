package com.example

import android.content.ContentValues
import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

/** The part of a song to use. Every change keeps it inside the song and within the allowed length. */
data class RingtoneRange(val startMs: Long, val endMs: Long, val durationMs: Long) {
    val lengthMs: Long get() = endMs - startMs
    private val minLength: Long get() = minOf(MIN_LENGTH_MS, durationMs)

    fun withStart(ms: Long) = copy(startMs = ms.coerceIn(maxOf(0L, endMs - MAX_LENGTH_MS), endMs - minLength))

    fun withEnd(ms: Long) = copy(endMs = ms.coerceIn(startMs + minLength, minOf(durationMs, startMs + MAX_LENGTH_MS)))

    /** Moves the whole part without changing its length. */
    fun movedTo(start: Long): RingtoneRange {
        val newStart = start.coerceIn(0L, durationMs - lengthMs)
        return copy(startMs = newStart, endMs = newStart + lengthMs)
    }

    companion object {
        const val MIN_LENGTH_MS = 2_000L
        const val MAX_LENGTH_MS = 60_000L
        private const val DEFAULT_LENGTH_MS = 30_000L

        fun startingAt(startMs: Long, durationMs: Long): RingtoneRange {
            val length = minOf(DEFAULT_LENGTH_MS, durationMs)
            return RingtoneRange(0L, length, durationMs).movedTo(startMs)
        }
    }
}

/** Plain 16-bit sound, with the channels taking turns. */
class PcmAudio(val samples: ShortArray, val sampleRate: Int, val channels: Int) {

    /** Makes it suitable for any phone: at most two channels and 48,000 samples a second. */
    fun simplified(): PcmAudio {
        val step = (sampleRate + MAX_SAMPLE_RATE - 1) / MAX_SAMPLE_RATE
        val newChannels = minOf(channels, 2)
        if (step == 1 && newChannels == channels) return this
        val newFrames = samples.size / channels / step
        val result = ShortArray(newFrames * newChannels)
        for (frame in 0 until newFrames) {
            for (channel in 0 until newChannels) {
                var sum = 0
                for (i in 0 until step) sum += samples[(frame * step + i) * channels + channel]
                result[frame * newChannels + channel] = (sum / step).toShort()
            }
        }
        return PcmAudio(result, sampleRate / step, newChannels)
    }

    fun withFades(fadeInMs: Long, fadeOutMs: Long): PcmAudio {
        val frames = samples.size / channels
        val fadeIn = (fadeInMs * sampleRate / 1000).toInt().coerceAtMost(frames / 2)
        val fadeOut = (fadeOutMs * sampleRate / 1000).toInt().coerceAtMost(frames / 2)
        val result = samples.copyOf()
        for (frame in 0 until frames) {
            var volume = 1f
            if (frame < fadeIn) volume = frame.toFloat() / fadeIn
            if (frames - 1 - frame < fadeOut) volume = (frames - 1 - frame).toFloat() / fadeOut
            if (volume < 1f) {
                for (channel in 0 until channels) {
                    val i = frame * channels + channel
                    result[i] = (result[i] * volume).toInt().toShort()
                }
            }
        }
        return PcmAudio(result, sampleRate, channels)
    }

    private companion object {
        const val MAX_SAMPLE_RATE = 48_000
    }
}

/** Cuts a part out of a song and saves it as a ringtone. The song itself is not changed. */
class RingtoneMaker(private val context: Context) {

    suspend fun readDurationMs(song: SongEntity): Long = withContext(Dispatchers.IO) {
        useAudioTrack(song) { _, format ->
            if (format.containsKey(MediaFormat.KEY_DURATION)) format.getLong(MediaFormat.KEY_DURATION) / 1000 else song.duration
        }
    }

    /** Reports the loudness of each part of the song, from 0 to 1, as it is read. */
    suspend fun readWaveform(song: SongEntity, durationMs: Long, bars: Int, onProgress: (List<Float>) -> Unit) {
        withContext(Dispatchers.Default) {
            val job = coroutineContext
            val peaks = FloatArray(bars)
            var reported = 0
            decode(song, 0L, Long.MAX_VALUE) { samples, _, _, timeUs ->
                job.ensureActive()
                val bar = (timeUs / 1000 * bars / durationMs.coerceAtLeast(1L)).toInt().coerceIn(0, bars - 1)
                var peak = 0
                for (i in samples.indices step 7) peak = maxOf(peak, abs(samples[i].toInt()))
                peaks[bar] = maxOf(peaks[bar], peak / 32768f)
                if (bar >= reported + 8) {
                    reported = bar
                    onProgress(peaks.toList())
                }
            }
            onProgress(peaks.toList())
        }
    }

    /** Returns the saved ringtone, which the phone then also lists in its own sound settings. */
    suspend fun create(song: SongEntity, range: RingtoneRange, fade: Boolean): Uri = withContext(Dispatchers.IO) {
        val file = File(context.cacheDir, "ringtone.m4a")
        try {
            var audio = cut(song, range).simplified()
            if (fade) audio = audio.withFades(FADE_IN_MS, FADE_OUT_MS)
            coroutineContext.ensureActive()
            encode(audio, file)
            save(file, song.title)
        } finally {
            file.delete()
        }
    }

    fun setAsRingtone(uri: Uri) {
        RingtoneManager.setActualDefaultRingtoneUri(context, RingtoneManager.TYPE_RINGTONE, uri)
    }

    private fun cut(song: SongEntity, range: RingtoneRange): PcmAudio {
        val startUs = range.startMs * 1000
        val endUs = range.endMs * 1000
        val parts = ArrayList<ShortArray>()
        var sampleRate = 0
        var channels = 0
        decode(song, startUs, endUs) { samples, rate, channelCount, timeUs ->
            sampleRate = rate
            channels = channelCount
            val frames = samples.size / channelCount
            val first = ((startUs - timeUs) * rate / 1_000_000).coerceIn(0L, frames.toLong()).toInt()
            val last = ((endUs - timeUs) * rate / 1_000_000).coerceIn(0L, frames.toLong()).toInt()
            if (last > first) parts += samples.copyOfRange(first * channelCount, last * channelCount)
        }
        if (parts.isEmpty()) throw IOException("There is no sound in this part")
        val all = ShortArray(parts.sumOf { it.size })
        var position = 0
        parts.forEach {
            it.copyInto(all, position)
            position += it.size
        }
        return PcmAudio(all, sampleRate, channels)
    }

    private fun <T> useAudioTrack(song: SongEntity, block: (MediaExtractor, MediaFormat) -> T): T {
        val extractor = MediaExtractor()
        try {
            if (song.dataUri.startsWith("content://")) {
                extractor.setDataSource(context, Uri.parse(song.dataUri), null)
            } else {
                extractor.setDataSource(song.dataUri)
            }
            val track = (0 until extractor.trackCount).firstOrNull {
                extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME).orEmpty().startsWith("audio/")
            } ?: throw IOException("The file has no audio")
            extractor.selectTrack(track)
            return block(extractor, extractor.getTrackFormat(track))
        } finally {
            extractor.release()
        }
    }

    /** Reads the song's audio from [fromUs] to [toUs] and passes it on block by block. */
    fun decode(
        song: SongEntity,
        fromUs: Long,
        toUs: Long,
        onAudio: (samples: ShortArray, sampleRate: Int, channels: Int, timeUs: Long) -> Unit
    ) = useAudioTrack(song) { extractor, format ->
        extractor.seekTo(fromUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
        val codec = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME)!!)
        try {
            codec.configure(format, null, null, 0)
            codec.start()
            var outputFormat = format
            val info = MediaCodec.BufferInfo()
            var isInputDone = false
            var isDone = false
            while (!isDone) {
                if (!isInputDone) {
                    val index = codec.dequeueInputBuffer(0L) // Waiting here as well would slow down every block
                    if (index >= 0) {
                        val size = extractor.readSampleData(codec.getInputBuffer(index)!!, 0)
                        val timeUs = extractor.sampleTime
                        if (size < 0 || timeUs > toUs) {
                            codec.queueInputBuffer(index, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            isInputDone = true
                        } else {
                            codec.queueInputBuffer(index, 0, size, timeUs, 0)
                            extractor.advance()
                        }
                    }
                }
                val index = codec.dequeueOutputBuffer(info, WAIT_US)
                if (index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    outputFormat = codec.outputFormat
                } else if (index >= 0) {
                    if (info.size > 0) {
                        val buffer = codec.getOutputBuffer(index)!!
                        buffer.position(info.offset).limit(info.offset + info.size)
                        onAudio(
                            readSamples(buffer, outputFormat),
                            outputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE),
                            outputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT),
                            info.presentationTimeUs
                        )
                    }
                    codec.releaseOutputBuffer(index, false)
                    isDone = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                }
            }
            codec.stop()
        } finally {
            codec.release()
        }
    }

    private fun readSamples(buffer: ByteBuffer, format: MediaFormat): ShortArray {
        buffer.order(ByteOrder.nativeOrder())
        val encoding = if (format.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
            format.getInteger(MediaFormat.KEY_PCM_ENCODING)
        } else {
            AudioFormat.ENCODING_PCM_16BIT
        }
        return when (encoding) {
            AudioFormat.ENCODING_PCM_16BIT -> buffer.asShortBuffer().let { source ->
                ShortArray(source.remaining()).also { source.get(it) }
            }
            AudioFormat.ENCODING_PCM_FLOAT -> buffer.asFloatBuffer().let { source ->
                ShortArray(source.remaining()) { (source.get() * 32767f).coerceIn(-32768f, 32767f).toInt().toShort() }
            }
            else -> throw IOException("This kind of audio can't be cut")
        }
    }

    private fun encode(audio: PcmAudio, output: File) {
        if (audio.sampleRate <= 0 || audio.channels <= 0 || audio.samples.size < audio.channels) {
            throw IOException("There is no sound in this part")
        }
        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, audio.sampleRate, audio.channels).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, minOf(96_000, audio.sampleRate * 2) * audio.channels)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16_384)
        }
        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        var muxer: MediaMuxer? = null
        var pendingFormat: MediaFormat? = null
        var pendingCsd: ByteBuffer? = null
        var codecStarted = false
        var muxerStarted = false
        var muxerStopAttempted = false
        var wroteSample = false
        var track = -1
        var lastPresentationTimeUs = -1L
        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()
            codecStarted = true
            val info = MediaCodec.BufferInfo()
            val sampleInfo = MediaCodec.BufferInfo()
            var sent = 0
            var isInputDone = false
            var isDone = false
            while (!isDone) {
                if (!isInputDone) {
                    val index = codec.dequeueInputBuffer(0L) // Waiting here as well would slow down every block
                    if (index >= 0) {
                        val timeUs = sent.toLong() / audio.channels * 1_000_000L / audio.sampleRate
                        if (sent >= audio.samples.size) {
                            codec.queueInputBuffer(index, 0, 0, timeUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            isInputDone = true
                        } else {
                            val buffer = codec.getInputBuffer(index)!!
                            buffer.clear()
                            val target = buffer.order(ByteOrder.nativeOrder()).asShortBuffer()
                            var count = minOf(target.remaining(), audio.samples.size - sent)
                            count -= count % audio.channels
                            if (count <= 0) {
                                codec.queueInputBuffer(index, 0, 0, timeUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                isInputDone = true
                            } else {
                                target.put(audio.samples, sent, count)
                                sent += count
                                codec.queueInputBuffer(index, 0, count * 2, timeUs, 0)
                            }
                        }
                    }
                }
                val index = codec.dequeueOutputBuffer(info, WAIT_US)
                if (index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    if (!muxerStarted) {
                        pendingFormat = codec.outputFormat
                    }
                } else if (index >= 0) {
                    val isConfig = info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0
                    val outputBuffer = codec.getOutputBuffer(index)
                    if (outputBuffer != null && info.size > 0 && info.offset >= 0 && info.offset + info.size <= outputBuffer.capacity()) {
                        outputBuffer.limit(info.offset + info.size)
                        outputBuffer.position(info.offset)
                        if (isConfig) {
                            val csd = ByteBuffer.allocate(info.size)
                            csd.put(outputBuffer)
                            csd.flip()
                            pendingCsd = csd
                        } else {
                            if (!muxerStarted) {
                                val targetFormat = pendingFormat ?: runCatching { codec.outputFormat }.getOrNull()
                                if (targetFormat != null && targetFormat.containsKey(MediaFormat.KEY_MIME)) {
                                    if (!targetFormat.containsKey("csd-0") && pendingCsd != null) {
                                        targetFormat.setByteBuffer("csd-0", pendingCsd!!.duplicate())
                                    }
                                    if (output.exists()) output.delete()
                                    val newMuxer = MediaMuxer(output.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                                    muxer = newMuxer
                                    track = newMuxer.addTrack(targetFormat)
                                    newMuxer.start()
                                    muxerStarted = true
                                }
                            }
                            val activeMuxer = muxer
                            if (activeMuxer != null && muxerStarted && track >= 0) {
                                val ptsUs = if (!wroteSample) {
                                    maxOf(0L, info.presentationTimeUs)
                                } else {
                                    maxOf(lastPresentationTimeUs + 1L, info.presentationTimeUs)
                                }
                                lastPresentationTimeUs = ptsUs
                                // Strip EOS and codec-config flags so MPEG4Writer doesn't abort the track mid-write.
                                sampleInfo.set(
                                    info.offset,
                                    info.size,
                                    ptsUs,
                                    info.flags and MediaCodec.BUFFER_FLAG_KEY_FRAME
                                )
                                activeMuxer.writeSampleData(track, outputBuffer, sampleInfo)
                                wroteSample = true
                            }
                        }
                    }
                    codec.releaseOutputBuffer(index, false)
                    isDone = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                }
            }
            if (!muxerStarted || !wroteSample) {
                throw IOException("Couldn't save the ringtone audio")
            }
            muxerStopAttempted = true
            muxer!!.stop()
        } finally {
            if (codecStarted) {
                runCatching { codec.stop() }
            }
            runCatching { codec.release() }
            val activeMuxer = muxer
            if (activeMuxer != null) {
                if (muxerStarted && !muxerStopAttempted && wroteSample) {
                    muxerStopAttempted = true
                    runCatching { activeMuxer.stop() }
                }
                runCatching { activeMuxer.release() }
            }
        }
    }

    private fun save(file: File, songTitle: String): Uri {
        val name = songTitle.map { if (it in "\\/:*?\"<>|") ' ' else it }.joinToString("").trim().take(80).ifEmpty { "Song" } +
            " ringtone"
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.TITLE, name)
            put(MediaStore.Audio.Media.MIME_TYPE, "audio/mp4")
            put(MediaStore.Audio.Media.IS_RINGTONE, true)
            put(MediaStore.Audio.Media.IS_MUSIC, false) // Keeps it out of the music library
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.put(MediaStore.Audio.Media.DISPLAY_NAME, "$name.m4a")
            values.put(MediaStore.Audio.Media.RELATIVE_PATH, Environment.DIRECTORY_RINGTONES)
            values.put(MediaStore.Audio.Media.IS_PENDING, 1)
            val collection = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val uri = resolver.insert(collection, values) ?: throw IOException("The ringtone can't be saved")
            try {
                resolver.openOutputStream(uri)!!.use { output -> file.inputStream().use { it.copyTo(output) } }
                resolver.update(uri, ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }, null, null)
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                throw e
            }
            return uri
        }
        @Suppress("DEPRECATION")
        val folder = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_RINGTONES).apply { mkdirs() }
        val target = generateSequence(1) { it + 1 }
            .map { File(folder, if (it == 1) "$name.m4a" else "$name ($it).m4a") }
            .first { !it.exists() }
        file.copyTo(target)
        @Suppress("DEPRECATION")
        values.put(MediaStore.Audio.Media.DATA, target.absolutePath)
        return resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw IOException("The ringtone can't be saved")
    }

    companion object {
        const val FADE_IN_MS = 300L
        const val FADE_OUT_MS = 1_000L
        private const val WAIT_US = 10_000L
    }
}
