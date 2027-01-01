package com.example

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

enum class GrooveItem { NOTE, SCRATCH }

/** Something on the record. [at] is how far the record must turn, in degrees, before it reaches the droplet. */
data class GrooveMark(val item: GrooveItem, val lane: Int, val at: Float)

/**
 * The hidden game's rules. A droplet sits on a turning record with two grooves: 0 is the outer one and 1 the inner.
 * It collects notes, and the game ends when it hits a scratch.
 */
data class GrooveGame(
    val turned: Float = 0f,
    val seconds: Float = 0f,
    val lane: Int = 0,
    /** Where the droplet is between the two grooves while it moves from one to the other. */
    val position: Float = 0f,
    val marks: List<GrooveMark> = emptyList(),
    val nextAt: Float = FIRST_MARK,
    val score: Int = 0,
    val isOver: Boolean = false
) {
    /** Degrees a second. The record slowly speeds up. */
    val speed: Float get() = min(MAX_SPEED, START_SPEED + seconds * SPEED_UP)

    fun switchLane(): GrooveGame = if (isOver) this else copy(lane = 1 - lane)

    fun step(deltaMs: Long, random: Random): GrooveGame {
        if (isOver) return this
        // After a slow frame, move less instead of jumping past something
        val delta = deltaMs.coerceIn(0L, MAX_STEP_MS) / 1000f
        val nowTurned = turned + speed * delta
        val target = lane.toFloat()
        val nowPosition =
            if (position < target) min(target, position + delta * LANES_PER_SECOND)
            else max(target, position - delta * LANES_PER_SECOND)

        var next = nextAt
        val added = mutableListOf<GrooveMark>()
        while (next - nowTurned <= VISIBLE_AHEAD) {
            added += newMarks(next, random)
            // Always leaves enough time to change grooves, however fast the record turns
            next += max(MIN_GAP, speed * MIN_GAP_SECONDS) + random.nextFloat() * EXTRA_GAP
        }

        var nowScore = score
        var hitScratch = false
        val remaining = (marks + added).filter { mark ->
            val ahead = mark.at - nowTurned
            val isInGroove = abs(nowPosition - mark.lane) < 0.5f
            when {
                ahead < -VISIBLE_BEHIND -> false
                isInGroove && mark.item == GrooveItem.NOTE && abs(ahead) <= NOTE_REACH -> {
                    nowScore++
                    false
                }
                isInGroove && mark.item == GrooveItem.SCRATCH && abs(ahead) <= SCRATCH_REACH -> {
                    hitScratch = true
                    true
                }
                else -> true
            }
        }
        return copy(
            turned = nowTurned,
            seconds = seconds + delta,
            position = nowPosition,
            marks = remaining,
            nextAt = next,
            score = nowScore,
            isOver = hitScratch
        )
    }

    private fun newMarks(at: Float, random: Random): List<GrooveMark> {
        val lane = random.nextInt(2)
        if (random.nextFloat() < NOTE_ONLY) return listOf(GrooveMark(GrooveItem.NOTE, lane, at))
        // The other groove is always clear of scratches, and often has a note
        val scratch = GrooveMark(GrooveItem.SCRATCH, lane, at)
        return if (random.nextFloat() < NOTE_BESIDE_SCRATCH) {
            listOf(scratch, GrooveMark(GrooveItem.NOTE, 1 - lane, at))
        } else {
            listOf(scratch)
        }
    }

    companion object {
        /** How many taps on the version number open the game. */
        const val SECRET_TAPS = 7

        const val VISIBLE_AHEAD = 290f
        const val VISIBLE_BEHIND = 40f
        const val SCRATCH_REACH = 6f
        private const val NOTE_REACH = 9f
        private const val FIRST_MARK = 120f
        private const val START_SPEED = 75f
        private const val MAX_SPEED = 175f
        private const val SPEED_UP = 1.5f
        private const val LANES_PER_SECOND = 10f
        private const val MIN_GAP = 36f
        private const val MIN_GAP_SECONDS = 0.42f
        private const val EXTRA_GAP = 26f
        private const val NOTE_ONLY = 0.35f
        private const val NOTE_BESIDE_SCRATCH = 0.6f
        private const val MAX_STEP_MS = 50L
    }
}
