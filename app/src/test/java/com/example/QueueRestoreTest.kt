package com.example

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QueueRestoreTest {
  private fun song(id: Long, title: String = "Song $id", path: String? = "/Music/$id.mp3", durationMs: Long = 1000L) =
    SongEntity(
      id = id, title = title, artist = "Artist", album = "Album", duration = durationMs,
      dataUri = "content://$id", albumId = 1L, filePath = path
    )

  private fun saved(ids: List<Long>, index: Int) =
    SavedQueue(ids, ids.sorted(), index, 42_000L, isShuffled = true, repeatMode = RepeatMode.ALL, source = "PLAYING FROM LIBRARY")

  @Test
  fun queue_comesBackInTheSameOrderAndPlace() {
    val restored = saved(listOf(3, 1, 2), index = 1).restoreFrom(listOf(song(1), song(2), song(3)))!!
    assertEquals(listOf(3L, 1L, 2L), restored.songs.map { it.id })
    assertEquals(listOf(1L, 2L, 3L), restored.unshuffledSongs.map { it.id })
    assertEquals(1, restored.index)
    assertEquals(42_000L, restored.positionMs)
    assertTrue(restored.isShuffled)
  }

  @Test
  fun deletedSongBeforeTheCurrentOne_keepsTheCurrentSong() {
    val restored = saved(listOf(3, 1, 2), index = 1).restoreFrom(listOf(song(1), song(2)))!!
    assertEquals(1L, restored.songs[restored.index].id)
    assertEquals(42_000L, restored.positionMs)
  }

  @Test
  fun deletedCurrentSong_startsTheNextOneFromTheBeginning() {
    val restored = saved(listOf(3, 1, 2), index = 1).restoreFrom(listOf(song(2), song(3)))!!
    assertEquals(2L, restored.songs[restored.index].id)
    assertEquals(0L, restored.positionMs)
  }

  @Test
  fun nothingLeft_restoresNothing() {
    assertNull(saved(listOf(3, 1), index = 0).restoreFrom(listOf(song(9))))
  }

  @Test
  fun demoSongs_hideOnceThereIsOtherMusic() {
    val demo = song(-1).copy(isDemo = true)
    assertEquals(listOf(-1L), hideDemoSongs(listOf(demo)).map { it.id })
    assertEquals(listOf(1L), hideDemoSongs(listOf(demo, song(1))).map { it.id })
  }
}
