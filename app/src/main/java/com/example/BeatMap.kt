package com.example

import android.content.Context
import android.util.Log
import kotlin.coroutines.coroutineContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sqrt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** How strongly the beat hits at each moment of a song, from 0 to 1. Can be read while it is still being filled. */
class BeatMap {
    @Volatile private var pulses = FloatArray(0)

    fun at(positionMs: Long): Float = pulses.getOrElse((positionMs / STEP_MS).toInt()) { 0f }

    fun set(step: Int, pulse: Float) {
        if (step < 0) return
        if (step >= pulses.size) pulses = pulses.copyOf(max(step + 1, pulses.size * 2))
        pulses[step] = pulse
    }

    companion object {
        const val STEP_MS = 20
    }
}

/** Listens for sudden rises in loudness, mostly in the bass, and writes each one to [map] as a hit that fades away. */
class BeatFinder(private val map: BeatMap) {
    private var frame = -1L
    private var framesInStep = 0
    private var bassOnce = 0f
    private var bass = 0f
    private var bassSum = 0f
    private var fullSum = 0f
    private var usualBass = 0f
    private var usualFull = 0f
    private var usualRise = 0f
    private var biggestRise = QUIET
    private var pulse = 0f

    fun add(samples: ShortArray, sampleRate: Int, channels: Int, timeUs: Long) {
        val stepFrames = sampleRate * BeatMap.STEP_MS / 1000
        if (stepFrames <= 0 || channels <= 0) return
        if (frame < 0) frame = timeUs * sampleRate / 1_000_000
        val smoothing = 1f - exp(-2.0 * PI * BASS_HZ / sampleRate).toFloat()
        for (start in 0..samples.size - channels step channels) {
            var sum = 0
            for (channel in 0 until channels) sum += samples[start + channel]
            val sample = sum / (channels * 32768f)
            bassOnce += smoothing * (sample - bassOnce)
            bass += smoothing * (bassOnce - bass)
            bassSum += bass * bass
            fullSum += sample * sample
            frame++
            if (++framesInStep == stepFrames) endStep(((frame - 1) / stepFrames).toInt())
        }
    }

    private fun endStep(step: Int) {
        val bassLevel = sqrt(bassSum / framesInStep)
        val fullLevel = sqrt(fullSum / framesInStep)
        val rise = max(0f, bassLevel - usualBass) + FULL_SHARE * max(0f, fullLevel - usualFull)
        usualBass += FOLLOW * (bassLevel - usualBass)
        usualFull += FOLLOW * (fullLevel - usualFull)
        // Compared with the last second or two, so soft parts after loud ones still move
        biggestRise = max(max(rise, biggestRise * FORGET), QUIET)
        val isHit = rise > QUIET_HIT && rise > usualRise * STANDS_OUT && rise > fullLevel * SHARE_OF_SOUND
        usualRise += SLOW_FOLLOW * (rise - usualRise)
        pulse = max(if (isHit) SOFTEST + (1f - SOFTEST) * rise / biggestRise else 0f, pulse * FADE)
        map.set(step, pulse)
        framesInStep = 0
        bassSum = 0f
        fullSum = 0f
    }

    private companion object {
        const val BASS_HZ = 150.0
        const val FULL_SHARE = 0.4f // Lets songs without bass move too
        const val FOLLOW = 0.35f
        const val SLOW_FOLLOW = 0.03f
        const val FORGET = 0.985f
        const val QUIET = 0.01f
        const val QUIET_HIT = 0.002f
        const val STANDS_OUT = 1.8f
        const val SHARE_OF_SOUND = 0.06f
        const val SOFTEST = 0.35f
        const val FADE = 0.84f
    }
}

/** Reads a song's audio, much faster than it plays, to find its beats. Needs no permission. */
class BeatReader(context: Context) {
    private val decoder = RingtoneMaker(context)

    /** Starts at [fromMs], so the part that is playing is ready first, and then reads what came before it. */
    suspend fun read(song: SongEntity, fromMs: Long, map: BeatMap) = withContext(Dispatchers.Default) {
        try {
            readPart(song, fromMs, Long.MAX_VALUE / 1000, map)
            if (fromMs > 0) readPart(song, 0L, fromMs, map)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("BeatReader", "Couldn't find the beats", e)
        }
    }

    private suspend fun readPart(song: SongEntity, fromMs: Long, toMs: Long, map: BeatMap) {
        val job = coroutineContext
        val finder = BeatFinder(map)
        decoder.decode(song, fromMs * 1000, toMs * 1000) { samples, sampleRate, channels, timeUs ->
            job.ensureActive()
            finder.add(samples, sampleRate, channels, timeUs)
        }
    }
}
