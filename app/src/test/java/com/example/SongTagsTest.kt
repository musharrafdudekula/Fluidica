package com.example

import org.junit.Assert.assertEquals
import org.junit.Test

class SongTagsTest {
  private val file = SongTags("One", "Artist", "Album", "Band", "Pop", "2020", "3")
  private val song = SongEntity(
    id = 1, title = "One", artist = "Artist", album = "Album", duration = 1000L,
    dataUri = "content://1", albumId = 1L, filePath = "/Music/one.mp3"
  )

  @Test
  fun onlyChangedDetails_areWritten() {
    assertEquals(emptyMap<String, String>(), SongTags.changes(file, song, file))
    assertEquals(
      mapOf("TITLE" to "Two", "DATE" to "2021"),
      SongTags.changes(file, song, file.copy(title = " Two ", year = "2021"))
    )
  }

  @Test
  fun clearedDetails_areRemovedButTheNameStays() {
    assertEquals(
      mapOf("GENRE" to ""),
      SongTags.changes(file, song, file.copy(genre = "", artist = " "))
    )
  }

  @Test
  fun placeholders_areNotWrittenIntoTheFile() {
    val untagged = SongTags(title = "", artist = "", album = "")
    val shown = song.copy(title = "track01", artist = "<unknown>", album = "Download")
    val edited = SongTags(title = "Real name", artist = "<unknown>", album = "Download")
    assertEquals(mapOf("TITLE" to "Real name"), SongTags.changes(untagged, shown, edited))
  }

  @Test
  fun earlierEdit_thatNeverReachedTheFile_isWrittenToo() {
    val editedBefore = song.copy(title = "Better title", isEdited = true)
    val edited = file.copy(title = "Better title", track = "4")
    assertEquals(
      mapOf("TITLE" to "Better title", "TRACKNUMBER" to "4"),
      SongTags.changes(file, editedBefore, edited)
    )
  }
}
