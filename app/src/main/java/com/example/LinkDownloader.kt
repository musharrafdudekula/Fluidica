package com.example

import android.content.Context
import android.media.MediaMetadataRetriever
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

/**
 * Direct-audio URL importer.
 *
 * This module imports audio the user is entitled to save: a direct link to an
 * actual audio file (mp3, m4a, aac, wav, flac, ogg, opus), a podcast episode
 * enclosure, a Creative-Commons / royalty-free track, or the user's own hosted
 * file. It performs a plain HTTP download of that file, verifies it is really
 * audio, reads the embedded tags, and adds it to the library.
 *
 * It deliberately does NOT rip audio from streaming platforms (YouTube,
 * Spotify, SoundCloud). Those require circumventing their terms/DRM and depend
 * on fragile third-party relay servers that are unreliable by nature. If the
 * user pastes such a link, we detect it and return a clear, honest error.
 */
sealed class DownloadState {
    object Idle : DownloadState()
    object FetchingMetadata : DownloadState()
    data class MetadataFetched(
        val title: String,
        val artist: String,
        val thumbnailUrl: String?,
        val sourceProvider: String?,
        val originalUrl: String
    ) : DownloadState()
    object RequestingLink : DownloadState()
    data class Downloading(val progress: Float, val statusText: String) : DownloadState()
    data class Success(val songTitle: String, val song: SongEntity) : DownloadState()
    data class Error(val message: String) : DownloadState()
}

class LinkDownloader(private val context: Context) {
    private val TAG = "LinkDownloader"

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    companion object {
        private val AUDIO_EXTENSIONS = setOf(
            "mp3", "m4a", "aac", "wav", "flac", "ogg", "oga", "opus", "weba", "mp4a"
        )
        private val AUDIO_MIME_HINTS = listOf("audio/", "application/ogg")
        private val BLOCKED_HOSTS = listOf(
            "youtube.com", "youtu.be", "music.youtube.com",
            "spotify.com", "open.spotify.com",
            "soundcloud.com", "snd.sc",
            "music.apple.com",
            "deezer.com", "tidal.com", "pandora.com"
        )
    }

    private fun isBlockedStreamingHost(url: String): Boolean {
        val host = try { android.net.Uri.parse(url).host?.lowercase() ?: "" } catch (e: Exception) { "" }
        return BLOCKED_HOSTS.any { host.contains(it) }
    }

    private fun extensionOf(url: String): String {
        val path = try { android.net.Uri.parse(url).path ?: "" } catch (e: Exception) { "" }
        return path.substringAfterLast('.', "").lowercase().substringBefore('?').trim()
    }

    private fun looksLikeAudioUrl(url: String): Boolean = extensionOf(url) in AUDIO_EXTENSIONS

    private fun isAudioContentType(contentType: String?): Boolean {
        if (contentType.isNullOrBlank()) return false
        val ct = contentType.lowercase()
        return AUDIO_MIME_HINTS.any { ct.startsWith(it) || ct.contains(it) }
    }

    suspend fun fetchMetadata(url: String): DownloadState = withContext(Dispatchers.IO) {
        val trimmed = url.trim()
        if (trimmed.isBlank()) {
            return@withContext DownloadState.Error("Please enter a link.")
        }
        if (!trimmed.startsWith("http://", true) && !trimmed.startsWith("https://", true)) {
            return@withContext DownloadState.Error("That doesn't look like a web link. Paste a direct link to an audio file (ending in .mp3, .m4a, .flac, etc.).")
        }
        if (isBlockedStreamingHost(trimmed)) {
            return@withContext DownloadState.Error(
                "Importing from streaming services like YouTube or Spotify isn't supported. Paste a direct link to an audio file you're allowed to download (for example a .mp3 or .m4a URL, a podcast episode link, or a royalty-free track)."
            )
        }

        val fileName = android.net.Uri.parse(trimmed).lastPathSegment ?: ""
        val guessTitle = fileName.substringBeforeLast('.', fileName)
            .replace('_', ' ').replace('-', ' ').trim()
            .ifBlank { "Imported Track" }

        if (looksLikeAudioUrl(trimmed)) {
            return@withContext DownloadState.MetadataFetched(
                title = guessTitle, artist = "Unknown Artist", thumbnailUrl = null,
                sourceProvider = "Direct Link", originalUrl = trimmed
            )
        }

        try {
            val headRequest = Request.Builder().url(trimmed).head()
                .header("User-Agent", "Fluidica/1.0").build()
            client.newCall(headRequest).execute().use { response ->
                val contentType = response.header("Content-Type")
                if (response.isSuccessful && isAudioContentType(contentType)) {
                    return@withContext DownloadState.MetadataFetched(
                        title = guessTitle, artist = "Unknown Artist", thumbnailUrl = null,
                        sourceProvider = "Direct Link", originalUrl = trimmed
                    )
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "HEAD probe failed; letting the import attempt decide", e)
            return@withContext DownloadState.MetadataFetched(
                title = guessTitle, artist = "Unknown Artist", thumbnailUrl = null,
                sourceProvider = "Direct Link", originalUrl = trimmed
            )
        }

        DownloadState.Error(
            "This link doesn't appear to point to an audio file. Make sure it's a direct link to a file such as .mp3, .m4a, .wav, .flac, .ogg, or .opus."
        )
    }

    suspend fun downloadAudio(
        url: String, title: String, artist: String, album: String, genre: String,
        quality: String, format: String, onProgress: (DownloadState) -> Unit
    ): DownloadState = withContext(Dispatchers.IO) {
        downloadAudioWithTask(
            taskId = "legacy", url = url, title = title, artist = artist, album = album,
            genre = genre, quality = quality, format = format, thumbnailUrl = null,
            onProgress = { progress, statusText -> onProgress(DownloadState.Downloading(progress, statusText)) }
        )
    }

    suspend fun downloadAudioWithTask(
        taskId: String, url: String, title: String, artist: String, album: String,
        genre: String, quality: String, format: String, thumbnailUrl: String?,
        onProgress: (progress: Float, statusText: String) -> Unit
    ): DownloadState = withContext(Dispatchers.IO) {
        val cleanUrl = url.trim()
        if (isBlockedStreamingHost(cleanUrl)) {
            return@withContext DownloadState.Error(
                "Importing from streaming services isn't supported. Use a direct link to an audio file you're allowed to download."
            )
        }

        try {
            onProgress(-1f, "Connecting…")
            val downloadRequest = Request.Builder().url(cleanUrl)
                .header("User-Agent", "Fluidica/1.0").get().build()

            client.newCall(downloadRequest).execute().use { dlResponse ->
                if (!dlResponse.isSuccessful) {
                    return@withContext DownloadState.Error("Couldn't reach the file (HTTP ${dlResponse.code}). Check the link and try again.")
                }
                val contentType = dlResponse.header("Content-Type")
                val extIsAudio = looksLikeAudioUrl(cleanUrl)
                if (!extIsAudio && contentType != null &&
                    (contentType.contains("text/html") || contentType.contains("application/xhtml"))
                ) {
                    return@withContext DownloadState.Error(
                        "That link returned a web page, not an audio file. Paste a direct link that ends in .mp3, .m4a, .flac, etc."
                    )
                }

                val dlBody = dlResponse.body ?: return@withContext DownloadState.Error("The server returned an empty response.")
                val totalBytes = dlBody.contentLength()
                val inputStream = dlBody.byteStream()

                val downloadsDir = File(context.filesDir, "downloads")
                if (!downloadsDir.exists()) downloadsDir.mkdirs()

                val customId = System.currentTimeMillis()
                val ext = extensionOf(cleanUrl).ifBlank {
                    when {
                        contentType?.contains("mpeg") == true -> "mp3"
                        contentType?.contains("mp4") == true || contentType?.contains("m4a") == true -> "m4a"
                        contentType?.contains("aac") == true -> "aac"
                        contentType?.contains("wav") == true -> "wav"
                        contentType?.contains("flac") == true -> "flac"
                        contentType?.contains("opus") == true -> "opus"
                        contentType?.contains("ogg") == true -> "ogg"
                        else -> "mp3"
                    }
                }
                val outputFile = File(downloadsDir, "dl_${customId}.$ext")

                var totalBytesRead = 0L
                FileOutputStream(outputFile).use { outputStream ->
                    val buffer = ByteArray(8192)
                    var bytesRead: Int
                    while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                        outputStream.write(buffer, 0, bytesRead)
                        totalBytesRead += bytesRead
                        val progress = if (totalBytes > 0) totalBytesRead.toFloat() / totalBytes.toFloat() else -1f
                        val statusText = if (totalBytes > 0) {
                            String.format("Importing: %.1f MB / %.1f MB",
                                totalBytesRead / (1024.0 * 1024.0), totalBytes / (1024.0 * 1024.0))
                        } else {
                            String.format("Importing: %.1f MB", totalBytesRead / (1024.0 * 1024.0))
                        }
                        onProgress(progress, statusText)
                    }
                }

                if (totalBytesRead == 0L) {
                    outputFile.delete()
                    return@withContext DownloadState.Error("The downloaded file was empty.")
                }

                onProgress(1f, "Verifying audio…")
                val processed = postProcessMetadata(
                    outputFile, customId, title, artist, album, genre, thumbnailUrl
                )
                if (processed == null) {
                    outputFile.delete()
                    return@withContext DownloadState.Error(
                        "The file downloaded but isn't a valid audio track. Make sure the link points to an actual audio file."
                    )
                }
                return@withContext DownloadState.Success(songTitle = processed.title, song = processed)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error importing audio for task $taskId", e)
            return@withContext DownloadState.Error("Import failed: ${e.localizedMessage ?: "Unknown connection error."}")
        }
    }

    private fun postProcessMetadata(
        outputFile: File, customId: Long, providedTitle: String, providedArtist: String,
        providedAlbum: String, providedGenre: String, providedThumbnailUrl: String?
    ): SongEntity? {
        val extracted = extractEmbeddedMetadata(
            outputFile.absolutePath, providedTitle, providedArtist, providedAlbum, providedGenre
        ) ?: return null

        val downloadsDir = File(context.filesDir, "downloads")
        val artFile = File(downloadsDir, "art_${customId}.jpg")

        if (extracted.embeddedArt != null) {
            try { FileOutputStream(artFile).use { it.write(extracted.embeddedArt) } }
            catch (e: Exception) { Log.e(TAG, "Failed to save embedded art", e) }
        } else if (!providedThumbnailUrl.isNullOrBlank()) {
            try {
                val artRequest = Request.Builder().url(providedThumbnailUrl).build()
                client.newCall(artRequest).execute().use { artResponse ->
                    if (artResponse.isSuccessful) {
                        artResponse.body?.byteStream()?.use { input ->
                            FileOutputStream(artFile).use { output -> input.copyTo(output) }
                        }
                    }
                }
            } catch (e: Exception) { Log.e(TAG, "Failed to download provided thumbnail", e) }
        }

        var finalTitle = extracted.title
        if (finalTitle.isBlank() || finalTitle.startsWith("dl_") || finalTitle == "Imported Track") {
            finalTitle = providedTitle.ifBlank {
                (android.net.Uri.parse(outputFile.name).lastPathSegment ?: "Imported Track").substringBeforeLast('.')
            }
        }

        return SongEntity(
            id = customId, title = finalTitle,
            artist = extracted.artist.ifBlank { "Unknown Artist" },
            album = extracted.album.ifBlank { "Downloads" },
            duration = if (extracted.duration > 0) extracted.duration else 180000L,
            dataUri = outputFile.absolutePath, albumId = customId, isDemo = false,
            genre = extracted.genre.ifBlank { "Downloads" }
        )
    }

    private fun extractEmbeddedMetadata(
        filePath: String, fallbackTitle: String, fallbackArtist: String,
        fallbackAlbum: String, fallbackGenre: String
    ): ExtractedMetadata? {
        val retriever = MediaMetadataRetriever()
        var title = fallbackTitle
        var artist = fallbackArtist
        var album = fallbackAlbum
        var genre = fallbackGenre
        var duration = -1L
        var embeddedArt: ByteArray? = null
        try {
            retriever.setDataSource(filePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.let { if (it.isNotBlank()) title = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.let { if (it.isNotBlank()) artist = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.let { if (it.isNotBlank()) album = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)?.let { if (it.isNotBlank()) genre = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.let { duration = it.toLongOrNull() ?: -1L }
            embeddedArt = retriever.embeddedPicture
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read metadata from $filePath (likely not audio)", e)
            return null
        } finally {
            try { retriever.release() } catch (_: Exception) {}
        }
        if (duration <= 0) return null
        return ExtractedMetadata(title, artist, album, genre, duration, embeddedArt)
    }
}

data class ExtractedMetadata(
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val duration: Long,
    val embeddedArt: ByteArray?
)

data class DownloadTask(
    val id: String,
    val url: String,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val quality: String,
    val format: String,
    val state: DownloadState,
    val progress: Float = 0f,
    val statusText: String = "Pending",
    val addedAt: Long = System.currentTimeMillis()
)
