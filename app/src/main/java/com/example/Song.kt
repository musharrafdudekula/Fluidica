package com.example

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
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
    val filePath: String? = null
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

    @Query("DELETE FROM songs WHERE isDemo = 0")
    suspend fun clearScannedSongs()

    @Query("DELETE FROM songs")
    suspend fun deleteAllSongs()
}

@Database(entities = [SongEntity::class], version = 3, exportSchema = false)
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
    }
}
