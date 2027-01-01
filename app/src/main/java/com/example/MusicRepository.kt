package com.example

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.MediaStore
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class MusicRepository(
    private val context: Context,
    private val songDao: SongDao
) {
    private val TAG = "MusicRepository"

    val allSongsFlow: Flow<List<SongEntity>> = songDao.getAllSongs().map { hideDemoSongs(it) }

    suspend fun likeSongs(ids: Collection<Long>) {
        ids.chunked(500).forEach { songDao.likeSongs(it) }
    }

    suspend fun getSongById(id: Long): SongEntity? {
        return songDao.getSongById(id)
    }

    suspend fun updateSong(song: SongEntity) {
        songDao.updateSong(song)
    }

    suspend fun toggleFavorite(songId: Long) {
        songDao.getSongById(songId)?.let { song ->
            val updated = song.copy(isFavorite = !song.isFavorite)
            songDao.updateSong(updated)
        }
    }

    suspend fun fetchAndSaveLyrics(songId: Long): String {
        val song = songDao.getSongById(songId) ?: return "Song not found."
        val lyrics = OnlineMetadataService.fetchLyrics(song.title, song.artist)
        val updated = song.copy(lyrics = lyrics)
        songDao.updateSong(updated)
        return lyrics
    }

    suspend fun initializeDemoSongs() {
        val demoSongs = listOf(
            SongEntity(
                id = -1,
                title = "Acoustic Breeze",
                artist = "Bensound",
                album = "SoundHelix Collection",
                duration = 372000, // ~6:12
                dataUri = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
                albumId = -1,
                isDemo = true,
                lyrics = null
            ),
            SongEntity(
                id = -2,
                title = "Summer Vibes",
                artist = "Creative Minds",
                album = "SoundHelix Collection",
                duration = 423000, // ~7:03
                dataUri = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3",
                albumId = -2,
                isDemo = true,
                lyrics = null
            ),
            SongEntity(
                id = -3,
                title = "Midnight Drive",
                artist = "Retro Beats",
                album = "SoundHelix Collection",
                duration = 302000, // ~5:02
                dataUri = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-4.mp3",
                albumId = -3,
                isDemo = true,
                lyrics = null
            )
        )
        // Check if demo songs already exist. If not, insert them.
        for (demo in demoSongs) {
            if (songDao.getSongById(demo.id) == null) {
                songDao.insertSongs(listOf(demo))
            }
        }
    }

    suspend fun scanLocalAudioFiles(): Int = withContext(Dispatchers.IO) {
        val contentResolver: ContentResolver = context.contentResolver
        val uri: Uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        
        // Select only music files (is_music != 0)
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val projection = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ALBUM,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.ALBUM_ID,
                MediaStore.Audio.Media.GENRE,
                MediaStore.Audio.Media.DATA
            )
        } else {
            arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ALBUM,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.ALBUM_ID,
                MediaStore.Audio.Media.DATA
            )
        }
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        val cursor: Cursor? = contentResolver.query(
            uri,
            projection,
            selection,
            null,
            sortOrder
        )

        val scannedSongs = mutableListOf<SongEntity>()

        cursor?.use { c ->
            val idColumn = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleColumn = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistColumn = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumColumn = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durationColumn = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val albumIdColumn = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val dataColumn = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
            val genreColumn = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                c.getColumnIndex(MediaStore.Audio.Media.GENRE)
            } else {
                -1
            }

            while (c.moveToNext()) {
                val id = c.getLong(idColumn)
                val title = c.getString(titleColumn) ?: "Unknown Title"
                val artist = c.getString(artistColumn) ?: "Unknown Artist"
                val album = c.getString(albumColumn) ?: "Unknown Album"
                val duration = c.getLong(durationColumn)
                val albumId = c.getLong(albumIdColumn)
                val filePath = c.getString(dataColumn)
                
                val genreVal = if (genreColumn != -1) {
                    try {
                        c.getString(genreColumn)
                    } catch (e: Exception) {
                        null
                    }
                } else {
                    null
                }
                
                // Construct standard media content URI
                val songUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id).toString()

                scannedSongs.add(
                    SongEntity(
                        id = id,
                        title = title,
                        artist = artist,
                        album = album,
                        duration = duration,
                        dataUri = songUri,
                        albumId = albumId,
                        isDemo = false,
                        genre = genreVal,
                        filePath = filePath
                    )
                )
            }
        }

        Log.d(TAG, "Scanned ${scannedSongs.size} local audio files.")
        if (scannedSongs.isNotEmpty()) {
            // Add new songs and drop deleted ones, keeping likes, lyrics and imported songs
            songDao.syncScannedSongs(scannedSongs)
        }
        return@withContext scannedSongs.size
    }

    suspend fun countScannedSongs(): Int = songDao.countScannedSongs()

    suspend fun clearScannedSongs() {
        songDao.clearScannedSongs()
    }

    suspend fun insertSongs(songs: List<SongEntity>) {
        songDao.insertSongs(songs)
    }
}
