package com.example

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class RingtoneTest {
  @Test
  fun startsWithHalfAMinuteFromTheGivenPoint() {
    assertEquals(RingtoneRange(50_000, 80_000, 200_000), RingtoneRange.startingAt(50_000, 200_000))
    // Near the end it moves back to fit, and a short song is used whole
    assertEquals(RingtoneRange(170_000, 200_000, 200_000), RingtoneRange.startingAt(195_000, 200_000))
    assertEquals(RingtoneRange(0, 12_000, 12_000), RingtoneRange.startingAt(5_000, 12_000))
  }

  @Test
  fun endsStayWithinTheAllowedLengthAndTheSong() {
    val range = RingtoneRange(50_000, 80_000, 100_000)
    assertEquals(20_000L, range.withStart(0).startMs)
    assertEquals(78_000L, range.withStart(99_000).startMs)
    assertEquals(52_000L, range.withEnd(0).endMs)
    assertEquals(100_000L, range.withEnd(500_000).endMs)
    assertEquals(RingtoneRange(70_000, 100_000, 100_000), range.movedTo(90_000))
    assertEquals(RingtoneRange(0, 30_000, 100_000), range.movedTo(-5))
  }

  @Test
  fun veryShortSong_doesNotCrash() {
    val range = RingtoneRange.startingAt(0, 800)
    assertEquals(range, range.withStart(500))
    assertEquals(range, range.withEnd(100))
  }

  @Test
  fun fades_startAndEndInSilence() {
    val audio = PcmAudio(ShortArray(2_000) { 1000 }, sampleRate = 1_000, channels = 2).withFades(100, 200)
    assertEquals(0, audio.samples.first().toInt())
    assertEquals(1000, audio.samples[1_000].toInt())
    assertEquals(0, audio.samples.last().toInt())
    assertEquals(500.0, audio.samples[100].toDouble(), 20.0)
  }

  @Test
  fun highQualityAudio_isSimplified() {
    // 96,000 samples a second in three channels: pairs of frames are averaged and the third channel is dropped
    val audio = PcmAudio(shortArrayOf(10, 1, 9, 20, 3, 9), sampleRate = 96_000, channels = 3).simplified()
    assertEquals(48_000, audio.sampleRate)
    assertEquals(2, audio.channels)
    assertArrayEquals(shortArrayOf(15, 2), audio.samples)
  }
}
