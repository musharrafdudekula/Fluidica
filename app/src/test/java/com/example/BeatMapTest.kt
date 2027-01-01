package com.example

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BeatMapTest {
  private val rate = 44_100

  private fun beatsOf(seconds: Int, startUs: Long = 0, loudness: Double = 1.0, sound: (Double) -> Double): BeatMap {
    val samples = ShortArray(seconds * rate * 2) { (sound(it / 2 / rate.toDouble()) * loudness * 32_000).toInt().toShort() }
    val map = BeatMap()
    val finder = BeatFinder(map)
    // Songs are read in blocks, as the phone's decoder does
    for (from in samples.indices step 2_304) {
      val block = samples.copyOfRange(from, minOf(from + 2_304, samples.size))
      finder.add(block, rate, 2, startUs + from / 2 * 1_000_000L / rate)
    }
    return map
  }

  /** A drum twice a second over a steady note. */
  private fun drums(time: Double): Double {
    val sinceBeat = time % 0.5
    return 0.6 * sin(2 * PI * 60 * time) * exp(-sinceBeat * 18) + 0.15 * sin(2 * PI * 440 * time)
  }

  @Test
  fun everyDrumHit_isFoundOnTime() {
    for (loudness in listOf(1.0, 0.1)) {
      val beats = beatsOf(10, loudness = loudness, sound = ::drums)
      for (beat in 2..18) {
        val at = beat * 500L
        assertTrue("Beat at $at", (0..60L step 20).maxOf { beats.at(at + it) } > 0.6f)
        assertTrue("Still at ${at - 40}", beats.at(at - 40) < 0.25f)
      }
    }
  }

  @Test
  fun softDrumsAfterALoudPart_stillMove() {
    val beats = beatsOf(12) { time ->
      val sinceBeat = time % 0.5
      val drum = if (time < 6) 0.6 else 0.12
      drum * sin(2 * PI * 60 * time) * exp(-sinceBeat * 18) + 0.25 * sin(2 * PI * 440 * time)
    }
    for (beat in 15..23) assertTrue("Beat $beat", (0..60L step 20).maxOf { beats.at(beat * 500L + it) } > 0.5f)
  }

  @Test
  fun steadyNoise_isMostlyStill() {
    val random = Random(1)
    val beats = beatsOf(10) { random.nextDouble(-0.5, 0.5) }
    val moving = (1_000L..9_900L step 20).count { beats.at(it) > 0.3f }
    assertTrue("$moving of 446", moving < 45)
  }

  @Test
  fun startingInTheMiddle_keepsTheRightTimes() {
    val beats = beatsOf(5, startUs = 60_000_000, sound = ::drums)
    assertEquals(0f, beats.at(30_000), 0f)
    assertTrue((0..60L step 20).maxOf { beats.at(62_000 + it) } > 0.6f)
  }

  @Test
  fun aSteadyNoteAndSilence_doNotMove() {
    val note = beatsOf(5) { 0.5 * sin(2 * PI * 100 * it) }
    val silence = beatsOf(5) { 0.0 }
    for (ms in 1_000L..4_900L step 20) {
      assertEquals(0f, note.at(ms), 0.05f)
      assertEquals(0f, silence.at(ms), 0f)
    }
  }

  @Test
  fun outsideTheSong_isStill() {
    assertEquals(0f, BeatMap().at(5_000), 0f)
  }
}
