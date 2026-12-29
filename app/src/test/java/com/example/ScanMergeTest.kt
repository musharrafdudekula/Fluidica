package com.example

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanMergeTest {
  private fun song(id: Long, title: String, path: String?, liked: Boolean = false, lyrics: String? = null) =
    SongEntity(
      id = id, title = title, artist = "Artist", album = "Album", duration = 1000L,
      dataUri = "content://media/external/audio/media/$id", albumId = 1L,
      lyrics = lyrics, isFavorite = liked, filePath = path
    )

  @Test
  fun rescan_keepsLikesAndLyrics() {
    val old = listOf(song(1, "One", "/Music/one.mp3", liked = true, lyrics = "la"))
    val merged = mergeScannedSongs(old, listOf(song(1, "One", "/Music/one.mp3"), song(2, "Two", "/Music/two.mp3")))
    assertTrue(merged[0].isFavorite)
    assertEquals("la", merged[0].lyrics)
    assertFalse(merged[1].isFavorite)
    assertNull(merged[1].lyrics)
  }

  @Test
  fun rescan_usesNewTagsFromTheFile() {
    val old = listOf(song(1, "Old title", "/Music/one.mp3", liked = true))
    val merged = mergeScannedSongs(old, listOf(song(1, "New title", "/Music/one.mp3")))
    assertEquals("New title", merged[0].title)
    assertTrue(merged[0].isFavorite)
  }

  @Test
  fun newIdForTheSameFile_keepsTheLike() {
    val old = listOf(song(1, "One", "/Music/one.mp3", liked = true))
    val merged = mergeScannedSongs(old, listOf(song(9, "One", "/Music/one.mp3")))
    assertEquals(9L, merged[0].id)
    assertTrue(merged[0].isFavorite)
  }

  @Test
  fun reusedIdForAnotherFile_doesNotCopyTheLike() {
    val old = listOf(song(1, "One", "/Music/one.mp3", liked = true))
    val merged = mergeScannedSongs(old, listOf(song(1, "Other", "/Music/other.mp3")))
    assertFalse(merged[0].isFavorite)
  }

  @Test
  fun songsSavedWithoutAPath_matchByIdAndTags() {
    val old = listOf(song(1, "One", null, liked = true))
    val merged = mergeScannedSongs(old, listOf(song(1, "One", "/Music/one.mp3")))
    assertTrue(merged[0].isFavorite)
  }
}
