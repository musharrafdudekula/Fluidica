package com.example

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import kotlin.math.abs

/**
 * Writes playlists and liked songs to a file and reads them back.
 * Songs are saved by name and file path, because their ids change on another phone.
 */
object PlaylistBackup {
    data class BackupSong(
        val title: String,
        val artist: String,
        val album: String,
        val durationMs: Long,
        val filePath: String?
    )

    data class Contents(val playlists: Map<String, List<BackupSong>>, val likedSongs: List<BackupSong>)

    data class Found(val playlists: Map<String, List<Long>>, val likedIds: Set<Long>, val missingCount: Int) {
        fun summary(): String {
            val lists = "${playlists.size} ${if (playlists.size == 1) "playlist" else "playlists"}"
            val likes = "${likedIds.size} liked ${if (likedIds.size == 1) "song" else "songs"}"
            val missing = when (missingCount) {
                0 -> ""
                1 -> " 1 song isn't on this phone."
                else -> " $missingCount songs aren't on this phone."
            }
            return "Restored $lists and $likes.$missing"
        }
    }

    fun write(playlists: Map<String, List<Long>>, library: List<SongEntity>): String {
        val byId = library.associateBy { it.id }
        val lists = JSONArray()
        playlists.forEach { (name, songIds) ->
            lists.put(
                JSONObject()
                    .put("name", name)
                    .put("songs", songsToJson(songIds.mapNotNull { byId[it] }))
            )
        }
        return JSONObject()
            .put("app", APP_NAME)
            .put("version", 1)
            .put("playlists", lists)
            .put("likedSongs", songsToJson(library.filter { it.isFavorite }))
            .toString(2)
    }

    /** Returns null if the text is not a Fluidica backup. */
    fun read(text: String): Contents? = try {
        val root = JSONObject(text)
        if (root.optString("app") != APP_NAME) {
            null
        } else {
            val lists = root.getJSONArray("playlists")
            val playlists = LinkedHashMap<String, List<BackupSong>>()
            for (i in 0 until lists.length()) {
                val list = lists.getJSONObject(i)
                val name = list.getString("name").trim()
                if (name.isNotEmpty()) playlists[name] = songsFromJson(list.optJSONArray("songs"))
            }
            Contents(playlists, songsFromJson(root.optJSONArray("likedSongs")))
        }
    } catch (e: JSONException) {
        null
    }

    /** Finds each song by its file, or else by title and artist, taking the closest length. */
    fun match(backup: Contents, library: List<SongEntity>): Found {
        val byPath = library.filter { it.filePath != null }.associateBy { it.filePath }
        val byName = library.groupBy { nameKey(it.title, it.artist) }
        val missing = HashSet<BackupSong>()

        fun find(song: BackupSong): Long? {
            val match = song.filePath?.let { byPath[it] }
                ?: byName[nameKey(song.title, song.artist)]?.minByOrNull { abs(it.duration - song.durationMs) }
            if (match == null) missing += song
            return match?.id
        }

        return Found(
            playlists = backup.playlists.mapValues { (_, songs) -> songs.mapNotNull { find(it) }.distinct() },
            likedIds = backup.likedSongs.mapNotNull { find(it) }.toSet(),
            missingCount = missing.size
        )
    }

    /** Adds restored songs to playlists with the same name, and creates the others. */
    fun merge(current: Map<String, List<Long>>, restored: Map<String, List<Long>>): Map<String, List<Long>> {
        val merged = LinkedHashMap(current)
        restored.forEach { (name, songIds) ->
            val existingName = merged.keys.find { it.equals(name, ignoreCase = true) } ?: name
            merged[existingName] = (merged[existingName].orEmpty() + songIds).distinct()
        }
        return merged
    }

    private fun nameKey(title: String, artist: String) = title.trim().lowercase() to artist.trim().lowercase()

    private fun songsToJson(songs: List<SongEntity>): JSONArray {
        val array = JSONArray()
        songs.forEach { song ->
            array.put(
                JSONObject()
                    .put("title", song.title)
                    .put("artist", song.artist)
                    .put("album", song.album)
                    .put("durationMs", song.duration)
                    .put("file", song.filePath) // Left out when null
            )
        }
        return array
    }

    private fun songsFromJson(array: JSONArray?): List<BackupSong> {
        if (array == null) return emptyList()
        return (0 until array.length()).map { i ->
            val song = array.getJSONObject(i)
            BackupSong(
                title = song.getString("title"),
                artist = song.optString("artist"),
                album = song.optString("album"),
                durationMs = song.optLong("durationMs"),
                filePath = song.optString("file").ifEmpty { null }
            )
        }
    }

    private const val APP_NAME = "Fluidica"
}
