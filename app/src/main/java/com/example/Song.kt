package com.example

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "songs")
data class SongEntity(
    @PrimaryKey val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val duration: Long,
    val dataUri: String,
    val albumId: Long,
    val lyrics: String? = null,
    val isFavorite: Boolean = false,
    val isDemo: Boolean = false,
    val genre: String? = null,
    val filePath: String? = null,
    /** The user changed the title, artist or album in Fluidica, so scans must not overwrite them. */
    @ColumnInfo(defaultValue = "0") val isEdited: Boolean = false
) {
    val durationText: String
        get() {
            val seconds = (duration / 1000) % 60
            val minutes = (duration / 1000) / 60
            return String.format("%02d:%02d", minutes, seconds)
        }
}

@Dao
interface SongDao {
    @Query("SELECT * FROM songs ORDER BY isDemo DESC, title ASC")
    fun getAllSongs(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE id = :id LIMIT 1")
    suspend fun getSongById(id: Long): SongEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSongs(songs: List<SongEntity>)

    @Update
    suspend fun updateSong(song: SongEntity)

    // Songs found by the phone scan use MediaStore links. Imported songs are files inside the app.
    @Query("SELECT * FROM songs WHERE isDemo = 0 AND dataUri LIKE 'content://%'")
    suspend fun getScannedSongs(): List<SongEntity>

    @Query("UPDATE songs SET isFavorite = 1 WHERE id IN (:ids)")
    suspend fun likeSongs(ids: List<Long>)

    @Query("SELECT COUNT(*) FROM songs WHERE isDemo = 0 AND dataUri LIKE 'content://%'")
    suspend fun countScannedSongs(): Int

    @Query("DELETE FROM songs WHERE id IN (:ids)")
    suspend fun deleteSongsByIds(ids: List<Long>)

    /** Updates the scanned songs without touching imported songs, likes or saved lyrics. */
    @Transaction
    suspend fun syncScannedSongs(scanned: List<SongEntity>) {
        val existing = getScannedSongs()
        val scannedIds = scanned.mapTo(HashSet()) { it.id }
        existing.map { it.id }.filter { it !in scannedIds }.chunked(500).forEach { deleteSongsByIds(it) }
        insertSongs(mergeScannedSongs(existing, scanned))
    }

    @Query("DELETE FROM songs WHERE isDemo = 0")
    suspend fun clearScannedSongs()

    @Query("DELETE FROM songs")
    suspend fun deleteAllSongs()
}

/** The demo tracks are only there until the library has music of its own. */
fun hideDemoSongs(songs: List<SongEntity>): List<SongEntity> =
    if (songs.any { !it.isDemo }) songs.filter { !it.isDemo } else songs

/**
 * Carries likes, saved lyrics and edited song details over from the songs already in the library to a fresh scan.
 * A song is matched by its id, or by its file path if Android gave the file a new id.
 */
fun mergeScannedSongs(existing: List<SongEntity>, scanned: List<SongEntity>): List<SongEntity> {
    val byId = existing.associateBy { it.id }
    val byPath = existing.filter { it.filePath != null }.associateBy { it.filePath }
    return scanned.map { song ->
        val sameId = byId[song.id]?.takeIf { old ->
            (old.filePath != null && old.filePath == song.filePath) ||
                (old.title == song.title && old.artist == song.artist)
        }
        val old = sameId ?: song.filePath?.let { byPath[it] }
        when {
            old == null -> song
            old.isEdited -> song.copy(
                isFavorite = old.isFavorite,
                lyrics = old.lyrics,
                title = old.title,
                artist = old.artist,
                album = old.album,
                isEdited = true
            )
            else -> song.copy(isFavorite = old.isFavorite, lyrics = old.lyrics)
        }
    }
}

@Database(entities = [SongEntity::class], version = 4, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun songDao(): SongDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE songs ADD COLUMN genre TEXT")
            }
        }
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE songs ADD COLUMN filePath TEXT")
            }
        }
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE songs ADD COLUMN isEdited INTEGER NOT NULL DEFAULT 0")
            }
        }
    }
}
