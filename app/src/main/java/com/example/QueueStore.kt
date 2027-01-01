package com.example

import android.content.Context

/** The queue as it was when the app was last open. */
data class SavedQueue(
    val songIds: List<Long>,
    val unshuffledIds: List<Long>,
    val index: Int,
    val positionMs: Long,
    val isShuffled: Boolean,
    val repeatMode: RepeatMode,
    val source: String
) {
    /** Looks the songs up in the library, skipping any that are gone. Null if none are left. */
    fun restoreFrom(library: List<SongEntity>): RestoredQueue? {
        val byId = library.associateBy { it.id }
        val songs = songIds.mapNotNull { byId[it] }
        if (songs.isEmpty()) return null
        val isCurrentSongHere = songIds.getOrNull(index) in byId
        val songsBefore = songIds.take(index.coerceAtLeast(0)).count { it in byId }
        return RestoredQueue(
            songs = songs,
            unshuffledSongs = unshuffledIds.mapNotNull { byId[it] }.ifEmpty { songs },
            // If the current song is gone, the one after it takes its place
            index = songsBefore.coerceAtMost(songs.lastIndex),
            positionMs = if (isCurrentSongHere) positionMs.coerceAtLeast(0L) else 0L,
            isShuffled = isShuffled,
            repeatMode = repeatMode,
            source = source
        )
    }
}

data class RestoredQueue(
    val songs: List<SongEntity>,
    val unshuffledSongs: List<SongEntity>,
    val index: Int,
    val positionMs: Long,
    val isShuffled: Boolean,
    val repeatMode: RepeatMode,
    val source: String
)

class QueueStore(context: Context) {
    private val prefs = context.getSharedPreferences("playback_queue", Context.MODE_PRIVATE)

    fun save(queue: SavedQueue) {
        prefs.edit()
            .putString(KEY_SONGS, queue.songIds.joinToString(","))
            .putString(KEY_UNSHUFFLED, queue.unshuffledIds.joinToString(","))
            .putInt(KEY_INDEX, queue.index)
            .putLong(KEY_POSITION, queue.positionMs)
            .putBoolean(KEY_SHUFFLED, queue.isShuffled)
            .putString(KEY_REPEAT, queue.repeatMode.name)
            .putString(KEY_SOURCE, queue.source)
            .apply()
    }

    fun savePosition(positionMs: Long) {
        prefs.edit().putLong(KEY_POSITION, positionMs).apply()
    }

    fun load(): SavedQueue? {
        val songIds = readIds(KEY_SONGS)
        if (songIds.isEmpty()) return null
        return SavedQueue(
            songIds = songIds,
            unshuffledIds = readIds(KEY_UNSHUFFLED),
            index = prefs.getInt(KEY_INDEX, 0),
            positionMs = prefs.getLong(KEY_POSITION, 0L),
            isShuffled = prefs.getBoolean(KEY_SHUFFLED, false),
            repeatMode = RepeatMode.entries.find { it.name == prefs.getString(KEY_REPEAT, null) } ?: RepeatMode.OFF,
            source = prefs.getString(KEY_SOURCE, null) ?: "PLAYING FROM LIBRARY"
        )
    }

    private fun readIds(key: String): List<Long> =
        prefs.getString(key, null).orEmpty().split(",").mapNotNull { it.toLongOrNull() }

    private companion object {
        const val KEY_SONGS = "song_ids"
        const val KEY_UNSHUFFLED = "unshuffled_ids"
        const val KEY_INDEX = "index"
        const val KEY_POSITION = "position_ms"
        const val KEY_SHUFFLED = "is_shuffled"
        const val KEY_REPEAT = "repeat_mode"
        const val KEY_SOURCE = "source"
    }
}
