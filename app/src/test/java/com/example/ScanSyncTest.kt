package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Runs a library scan against the real Room database. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ScanSyncTest {
  private lateinit var db: AppDatabase
  private lateinit var dao: SongDao

  private fun song(id: Long, uri: String, demo: Boolean = false) =
    SongEntity(
      id = id, title = "Song $id", artist = "Artist", album = "Album", duration = 1000L,
      dataUri = uri, albumId = 1L, isDemo = demo, filePath = "/files/$id.mp3"
    )

  private fun scanned(id: Long) = song(id, "content://media/external/audio/media/$id")

  @Before
  fun open() {
    db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java).build()
    dao = db.songDao()
  }

  @After
  fun close() = db.close()

  @Test
  fun scans_keepLikesLyricsAndImports() = runBlocking {
    dao.insertSongs(
      listOf(
        song(-1, "https://example.com/demo.mp3", demo = true),
        scanned(1).copy(isFavorite = true, lyrics = "la"),
        scanned(2),
        song(1700, "/data/user/0/app/files/downloads/dl_1700.mp3").copy(isFavorite = true, lyrics = "lo")
      )
    )

    // Song 2 was deleted from the phone and song 3 is new. The app scans on every launch.
    repeat(3) { dao.syncScannedSongs(listOf(scanned(1), scanned(3))) }

    assertEquals(setOf(-1L, 1L, 3L, 1700L), dao.getAllSongs().first().map { it.id }.toSet())
    assertTrue(dao.getSongById(1)!!.isFavorite)
    assertEquals("la", dao.getSongById(1)!!.lyrics)
    assertNull(dao.getSongById(2))
    assertNotNull(dao.getSongById(3))
    assertTrue(dao.getSongById(1700)!!.isFavorite)
    assertEquals("lo", dao.getSongById(1700)!!.lyrics)
    assertEquals(2, dao.countScannedSongs())
  }
}
