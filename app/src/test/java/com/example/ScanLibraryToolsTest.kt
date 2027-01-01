package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ui.IMPORTED_FOLDER
import com.example.ui.groupSongsByFolder
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Checks the v1.1.0 library tools: edited song details, the database upgrade and folders. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ScanLibraryToolsTest {
  private fun song(id: Long, title: String, path: String, uri: String = "content://media/external/audio/media/$id") =
    SongEntity(
      id = id, title = title, artist = "Artist", album = "Album", duration = 1000L,
      dataUri = uri, albumId = 1L, filePath = path
    )

  @Test
  fun rescan_keepsEditedDetails() {
    val edited = song(1, "My title", "/Music/one.mp3").copy(artist = "My artist", isEdited = true, isFavorite = true)
    val rescanned = mergeScannedSongs(listOf(edited), listOf(song(1, "Track 01", "/Music/one.mp3")))
    val again = mergeScannedSongs(rescanned, listOf(song(7, "Track 01", "/Music/one.mp3")))
    assertEquals("My title", again[0].title)
    assertEquals("My artist", again[0].artist)
    assertEquals(7L, again[0].id)
    assertTrue(again[0].isEdited)
    assertTrue(again[0].isFavorite)
  }

  @Test
  fun upgradeFromVersion3_keepsSongs() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val name = "upgrade_test.db"
    context.deleteDatabase(name)
    val file = context.getDatabasePath(name).apply { parentFile?.mkdirs() }
    SQLiteDatabase.openOrCreateDatabase(file, null).use { old ->
      old.execSQL(
        "CREATE TABLE songs (id INTEGER NOT NULL, title TEXT NOT NULL, artist TEXT NOT NULL, album TEXT NOT NULL, " +
          "duration INTEGER NOT NULL, dataUri TEXT NOT NULL, albumId INTEGER NOT NULL, lyrics TEXT, " +
          "isFavorite INTEGER NOT NULL, isDemo INTEGER NOT NULL, genre TEXT, filePath TEXT, PRIMARY KEY(id))"
      )
      old.execSQL("INSERT INTO songs VALUES (1, 'One', 'Artist', 'Album', 1000, 'content://1', 1, 'la', 1, 0, NULL, '/Music/one.mp3')")
      old.version = 3
    }
    val db = Room.databaseBuilder(context, AppDatabase::class.java, name)
      .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3, AppDatabase.MIGRATION_3_4)
      .build()
    try {
      val song = db.songDao().getSongById(1)!!
      assertEquals("One", song.title)
      assertEquals("la", song.lyrics)
      assertTrue(song.isFavorite)
      assertFalse(song.isEdited)
    } finally {
      db.close()
    }
  }

  @Test
  fun songs_areGroupedByFolder() {
    val folders = groupSongsByFolder(
      listOf(
        song(1, "One", "/storage/emulated/0/Music/one.mp3"),
        song(2, "Two", "/storage/emulated/0/Music/two.mp3"),
        song(3, "Three", "/storage/emulated/0/three.mp3"),
        song(4, "Four", "/storage/1A2B-3C4D/Albums/four.mp3"),
        song(5, "Five", "/data/user/0/app/files/downloads/five.mp3", uri = "/data/user/0/app/files/downloads/five.mp3"),
        song(-1, "Demo", "/demo.mp3").copy(isDemo = true)
      )
    )
    assertEquals(listOf("Albums", IMPORTED_FOLDER, "Internal storage", "Music"), folders.map { it.name })
    assertEquals("SD card/Albums", folders[0].location)
    assertEquals("Internal storage/Music", folders[3].location)
    assertEquals(2, folders[3].songs.size)
  }
}
