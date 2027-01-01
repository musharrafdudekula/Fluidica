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
import java.io.RandomAccessFile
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

/** A readable song title from a link, for files that have no title of their own. */
internal fun titleFromLink(url: String): String {
    val path = url.substringBefore('#').substringBefore('?').substringAfter("://").substringAfter('/', "")
    val fileName = path.trimEnd('/').substringAfterLast('/')
    val decoded = try {
        java.net.URLDecoder.decode(fileName.replace("+", "%2B"), "UTF-8")
    } catch (e: IllegalArgumentException) {
        fileName
    }
    return decoded.substringBeforeLast('.')
        .replace('_', ' ').replace('-', ' ')
        .replace(Regex("\\s+"), " ").trim()
        .ifBlank { "Imported Track" }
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

        val guessTitle = titleFromLink(trimmed)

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
        onProgress: (DownloadState) -> Unit
    ): DownloadState = withContext(Dispatchers.IO) {
        downloadAudioWithTask(
            taskId = "legacy", url = url, title = title, artist = artist, album = album,
            genre = genre, thumbnailUrl = null,
            onProgress = { progress, statusText -> onProgress(DownloadState.Downloading(progress, statusText)) }
        )
    }

    suspend fun downloadAudioWithTask(
        taskId: String, url: String, title: String, artist: String, album: String,
        genre: String, thumbnailUrl: String?,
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
                val ext = extensionOf(cleanUrl).takeIf { it in AUDIO_EXTENSIONS }
                    ?: when {
                        contentType?.contains("mpeg") == true -> "mp3"
                        contentType?.contains("mp4") == true || contentType?.contains("m4a") == true -> "m4a"
                        contentType?.contains("aac") == true -> "aac"
                        contentType?.contains("wav") == true -> "wav"
                        contentType?.contains("flac") == true -> "flac"
                        contentType?.contains("opus") == true -> "opus"
                        contentType?.contains("ogg") == true -> "ogg"
                        else -> "mp3"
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
                    outputFile, customId, title.ifBlank { titleFromLink(cleanUrl) }, artist, album, genre, thumbnailUrl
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

        return SongEntity(
            id = customId, title = extracted.title,
            artist = extracted.artist.ifBlank { "Unknown Artist" },
            album = extracted.album.ifBlank { "Downloads" },
            duration = if (extracted.duration > 0) extracted.duration else 180000L,
            dataUri = outputFile.absolutePath, albumId = customId, isDemo = false,
            genre = extracted.genre.ifBlank { "Downloads" },
            filePath = outputFile.absolutePath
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
            if (duration > 0 && hasLikelyEmbeddedPicture(filePath)) {
                embeddedArt = try {
                    retriever.embeddedPicture
                } catch (e: Exception) {
                    Log.w(TAG, "Ignoring unreadable embedded artwork in $filePath", e)
                    null
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read metadata from $filePath (likely not audio)", e)
            return null
        } finally {
            try { retriever.release() } catch (_: Exception) {}
        }
        if (duration <= 0) return null
        return ExtractedMetadata(title, artist, album, genre, duration, embeddedArt)
    }

    /**
     * Checks container metadata headers for embedded artwork markers before calling
     * MediaMetadataRetriever.getEmbeddedPicture(), which logs a JNI error on Android
     * whenever an audio file has no cover art.
     */
    internal fun hasLikelyEmbeddedPicture(filePath: String): Boolean {
        return try {
            RandomAccessFile(filePath, "r").use { raf ->
                val fileLength = raf.length()
                if (fileLength < 12L) return false
                val head = ByteArray(12)
                if (raf.read(head) != 12) return false

                when {
                    // MP3 with ID3v2 header
                    head[0] == 'I'.code.toByte() && head[1] == 'D'.code.toByte() && head[2] == '3'.code.toByte() ->
                        id3v2HasPictureFrame(raf, head, fileLength)

                    // FLAC metadata blocks
                    head[0] == 'f'.code.toByte() && head[1] == 'L'.code.toByte() &&
                        head[2] == 'a'.code.toByte() && head[3] == 'C'.code.toByte() ->
                        flacHasPictureBlock(raf, fileLength)

                    // MP4 / M4A container
                    head[4] == 'f'.code.toByte() && head[5] == 't'.code.toByte() &&
                        head[6] == 'y'.code.toByte() && head[7] == 'p'.code.toByte() ->
                        mp4HasCoverAtom(raf, 0L, fileLength, depth = 0)

                    // OGG / Opus container
                    head[0] == 'O'.code.toByte() && head[1] == 'g'.code.toByte() &&
                        head[2] == 'g'.code.toByte() && head[3] == 'S'.code.toByte() -> {
                        val scanLen = fileLength.coerceAtMost(131_072L).toInt()
                        val buf = ByteArray(scanLen)
                        raf.seek(0L)
                        val read = raf.read(buf)
                        read > 0 && containsAscii(buf, read, "METADATA_BLOCK_PICTURE")
                    }

                    else -> false
                }
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun id3v2HasPictureFrame(raf: RandomAccessFile, head: ByteArray, fileLength: Long): Boolean {
        val majorVersion = head[3].toInt() and 0xFF
        val flags = head[5].toInt() and 0xFF
        val tagSize = readSynchsafeInt(head, 6)
        if (tagSize <= 0) return false
        val tagEnd = (10L + tagSize).coerceAtMost(fileLength)

        // If whole-tag unsynchronization is set, frame sizes may not match raw offsets; only probe large tags.
        if ((flags and 0x80) != 0) return tagSize > 4096

        var pos = 10L
        return when (majorVersion) {
            3, 4 -> {
                if ((flags and 0x40) != 0) {
                    if (pos + 4 > tagEnd) return false
                    val ext = ByteArray(4)
                    raf.seek(pos)
                    if (raf.read(ext) != 4) return false
                    val extSize = if (majorVersion == 4) {
                        readSynchsafeInt(ext, 0).toLong()
                    } else {
                        readUInt32BE(ext, 0) + 4L
                    }
                    if (extSize <= 0L) return false
                    pos += extSize
                }
                val frameHeader = ByteArray(10)
                while (pos + 10 <= tagEnd) {
                    raf.seek(pos)
                    if (raf.read(frameHeader) != 10) return false
                    if (frameHeader[0] == 0.toByte()) return false
                    val id = String(frameHeader, 0, 4, Charsets.ISO_8859_1)
                    if (id == "APIC") return true
                    val frameSize = if (majorVersion == 4) {
                        readSynchsafeInt(frameHeader, 4).toLong()
                    } else {
                        readUInt32BE(frameHeader, 4)
                    }
                    if (frameSize < 0L || pos + 10L + frameSize > tagEnd) return false
                    pos += 10L + frameSize
                }
                false
            }
            2 -> {
                val frameHeader = ByteArray(6)
                while (pos + 6 <= tagEnd) {
                    raf.seek(pos)
                    if (raf.read(frameHeader) != 6) return false
                    if (frameHeader[0] == 0.toByte()) return false
                    val id = String(frameHeader, 0, 3, Charsets.ISO_8859_1)
                    if (id == "PIC") return true
                    val frameSize = readUInt24BE(frameHeader, 3).toLong()
                    if (frameSize < 0L || pos + 6L + frameSize > tagEnd) return false
                    pos += 6L + frameSize
                }
                false
            }
            else -> false
        }
    }

    private fun flacHasPictureBlock(raf: RandomAccessFile, fileLength: Long): Boolean {
        var pos = 4L
        val blockHeader = ByteArray(4)
        while (pos + 4 <= fileLength) {
            raf.seek(pos)
            if (raf.read(blockHeader) != 4) return false
            val isLast = (blockHeader[0].toInt() and 0x80) != 0
            val blockType = blockHeader[0].toInt() and 0x7F
            if (blockType == 6) return true
            val blockLength = readUInt24BE(blockHeader, 1).toLong()
            if (isLast || blockLength < 0L || pos + 4L + blockLength > fileLength) return false
            pos += 4L + blockLength
        }
        return false
    }

    private fun mp4HasCoverAtom(raf: RandomAccessFile, start: Long, end: Long, depth: Int): Boolean {
        val path = MP4_COVER_PATH
        if (depth >= path.size) return true
        val target = path[depth]
        var pos = start
        val header = ByteArray(8)
        while (pos + 8 <= end) {
            raf.seek(pos)
            if (raf.read(header) != 8) return false
            var boxSize = readUInt32BE(header, 0)
            val boxType = String(header, 4, 4, Charsets.ISO_8859_1)
            val headerSize = if (boxSize == 1L) {
                if (pos + 16 > end) return false
                boxSize = raf.readLong()
                16L
            } else {
                8L
            }
            if (boxSize == 0L) boxSize = end - pos
            if (boxSize < headerSize || pos + boxSize > end) return false
            if (boxType == target) {
                val payloadOffset = if (boxType == "meta") headerSize + 4L else headerSize
                if (pos + payloadOffset > pos + boxSize) return false
                if (depth == path.lastIndex) return true
                if (mp4HasCoverAtom(raf, pos + payloadOffset, pos + boxSize, depth + 1)) return true
            }
            pos += boxSize
        }
        return false
    }

    private fun readSynchsafeInt(bytes: ByteArray, offset: Int): Int {
        return ((bytes[offset].toInt() and 0x7F) shl 21) or
            ((bytes[offset + 1].toInt() and 0x7F) shl 14) or
            ((bytes[offset + 2].toInt() and 0x7F) shl 7) or
            (bytes[offset + 3].toInt() and 0x7F)
    }

    private fun readUInt24BE(bytes: ByteArray, offset: Int): Int {
        return ((bytes[offset].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
            (bytes[offset + 2].toInt() and 0xFF)
    }

    private fun readUInt32BE(bytes: ByteArray, offset: Int): Long {
        return ((bytes[offset].toLong() and 0xFF) shl 24) or
            ((bytes[offset + 1].toLong() and 0xFF) shl 16) or
            ((bytes[offset + 2].toLong() and 0xFF) shl 8) or
            (bytes[offset + 3].toLong() and 0xFF)
    }

    private fun containsAscii(haystack: ByteArray, length: Int, needle: String): Boolean {
        val target = needle.toByteArray(Charsets.ISO_8859_1)
        if (target.isEmpty() || length < target.size) return false
        val limit = length - target.size
        outer@ for (i in 0..limit) {
            for (j in target.indices) {
                if (haystack[i + j] != target[j]) continue@outer
            }
            return true
        }
        return false
    }
}

private val MP4_COVER_PATH = listOf("moov", "udta", "meta", "ilst", "covr")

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
    val state: DownloadState,
    val progress: Float = 0f,
    val statusText: String = "Pending",
    val addedAt: Long = System.currentTimeMillis()
)
