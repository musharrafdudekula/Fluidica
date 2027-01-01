package com.example

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class GrooveGameTest {
  private val random = Random(1)
  private fun mark(item: GrooveItem, lane: Int, at: Float) = GrooveMark(item, lane, at)

  @Test
  fun notesInTheSameGroove_areCollected() {
    val marks = listOf(mark(GrooveItem.NOTE, 0, 2f), mark(GrooveItem.NOTE, 1, 2f))
    val game = GrooveGame(marks = marks, nextAt = 10_000f).step(16, random)
    assertEquals(1, game.score)
    assertEquals(listOf(marks[1]), game.marks)
  }

  @Test
  fun aScratchInTheSameGroove_endsTheGame() {
    val scratch = mark(GrooveItem.SCRATCH, 0, 3f)
    val over = GrooveGame(marks = listOf(scratch), nextAt = 10_000f).step(16, random)
    assertTrue(over.isOver)
    assertSame(over, over.step(16, random))
    assertSame(over, over.switchLane())
    assertFalse(GrooveGame(lane = 1, position = 1f, marks = listOf(scratch), nextAt = 10_000f).step(16, random).isOver)
  }

  @Test
  fun aTap_movesTheDropletToTheOtherGroove() {
    var game = GrooveGame(nextAt = 10_000f).switchLane()
    repeat(7) { game = game.step(16, random) }
    assertEquals(1f, game.position, 0f)
    game = game.switchLane()
    repeat(7) { game = game.step(16, random) }
    assertEquals(0f, game.position, 0f)
  }

  @Test
  fun aLongPause_doesNotSkipAhead() {
    assertTrue(GrooveGame(nextAt = 10_000f).step(60_000, random).turned < 5f)
  }

  @Test
  fun aCarefulPlayer_canAlwaysSurvive() {
    for (seed in 1..40) {
      for (frameMs in listOf(16L, 50L)) {
        val marks = Random(seed)
        var game = GrooveGame()
        repeat((180_000 / frameMs).toInt()) {
          val next = game.marks.filter { it.item == GrooveItem.SCRATCH && it.at - game.turned > -GrooveGame.SCRATCH_REACH }
            .minByOrNull { it.at }
          // Reacts a quarter of a second before a scratch arrives
          val isClose = next != null && next.at - game.turned < GrooveGame.SCRATCH_REACH + game.speed * 0.25f
          if (isClose && next!!.lane == game.lane) game = game.switchLane()
          game = game.step(frameMs, marks)
          assertFalse("Seed $seed at ${game.seconds} seconds", game.isOver)
        }
        assertTrue(game.score > 50)
      }
    }
  }
}
