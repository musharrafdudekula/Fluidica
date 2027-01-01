package com.example

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PlaylistBackupTest {
  private fun song(id: Long, title: String = "Song $id", path: String? = "/Music/$id.mp3", durationMs: Long = 1000L) =
    SongEntity(
      id = id, title = title, artist = "Artist", album = "Album", duration = durationMs,
      dataUri = "content://$id", albumId = 1L, filePath = path
    )

  @Test
  fun backup_restoresOnAnotherPhone() {
    val old = listOf(song(1, "One \"live\""), song(2).copy(isFavorite = true), song(3))
    val text = PlaylistBackup.write(mapOf("Gym, mix" to listOf(2L, 1L, 3L)), old)
    // New ids and folders, and song 3 is missing
    val now = listOf(song(11, "One \"live\"", "/sd/a.mp3"), song(12, "Song 2", "/sd/b.mp3"))
    val found = PlaylistBackup.match(PlaylistBackup.read(text)!!, now)
    assertEquals(listOf(12L, 11L), found.playlists["Gym, mix"])
    assertEquals(setOf(12L), found.likedIds)
    assertEquals(1, found.missingCount)
    assertEquals("Restored 1 playlist and 1 liked song. 1 song isn't on this phone.", found.summary())
  }

  @Test
  fun sameTitleTwice_picksTheClosestLength() {
    val text = PlaylistBackup.write(mapOf("A" to listOf(1L)), listOf(song(1, "Intro", null, 60_000)))
    val now = listOf(song(5, "Intro", "/a.mp3", 200_000), song(6, "intro", "/b.mp3", 61_000))
    assertEquals(listOf(6L), PlaylistBackup.match(PlaylistBackup.read(text)!!, now).playlists["A"])
  }

  @Test
  fun restoring_addsToExistingPlaylists() {
    val merged = PlaylistBackup.merge(mapOf("Gym" to listOf(1L, 2L)), mapOf("gym" to listOf(2L, 3L), "New" to listOf(4L)))
    assertEquals(mapOf("Gym" to listOf(1L, 2L, 3L), "New" to listOf(4L)), merged)
  }

  @Test
  fun otherFiles_areRefused() {
    assertNull(PlaylistBackup.read("hello"))
    assertNull(PlaylistBackup.read("{}"))
    assertTrue(PlaylistBackup.read("{\"app\":\"Fluidica\",\"playlists\":[]}")!!.playlists.isEmpty())
  }
}
