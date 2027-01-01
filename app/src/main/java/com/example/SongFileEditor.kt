package com.example

import android.app.RecoverableSecurityException
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.content.pm.PackageManager
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.Process
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.ContextCompat
import com.kyant.taglib.TagLib
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.math.abs

/** The details saved inside an audio file. */
data class SongTags(
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val albumArtist: String = "",
    val genre: String = "",
    val year: String = "",
    val track: String = ""
) {
    companion object {
        /** What Android or Fluidica shows when a file has no details. These don't belong in the file. */
        private val PLACEHOLDERS = setOf("<unknown>", "Unknown Title", "Unknown Artist", "Unknown Album")

        /** The file tags to change, by name. An empty value removes the tag. */
        fun changes(file: SongTags, song: SongEntity, edited: SongTags): Map<String, String> {
            val changes = LinkedHashMap<String, String>()

            fun compare(name: String, inFile: String, shown: String, value: String, canClear: Boolean) {
                val new = value.trim()
                if (new == inFile.trim() || (new.isEmpty() && !canClear)) return
                // An earlier edit that never reached the file is saved along with this one
                val isEarlierEdit = song.isEdited && new.isNotEmpty() && new !in PLACEHOLDERS
                if (new != shown.trim() || isEarlierEdit) changes[name] = new
            }

            compare("TITLE", file.title, song.title, edited.title, canClear = false)
            compare("ARTIST", file.artist, song.artist, edited.artist, canClear = false)
            compare("ALBUM", file.album, song.album, edited.album, canClear = false)
            compare("ALBUMARTIST", file.albumArtist, file.albumArtist, edited.albumArtist, canClear = true)
            compare("GENRE", file.genre, file.genre, edited.genre, canClear = true)
            compare("DATE", file.year, file.year, edited.year, canClear = true)
            compare("TRACKNUMBER", file.track, file.track, edited.track, canClear = true)
            return changes
        }
    }
}

/** What Android wants from the user before a file can be changed. */
sealed class FileAccess {
    class Consent(val sender: IntentSender) : FileAccess()
    object StoragePermission : FileAccess()
}

/**
 * Reads and changes the details inside audio files.
 *
 * Changes are made to a copy and checked first, so a file is never replaced by a damaged one.
 */
class SongFileEditor(private val context: Context) {
    sealed class Result {
        object Saved : Result()
        object Failed : Result()
        class NeedsAccess(val access: FileAccess) : Result()
    }

    private val resolver = context.contentResolver

    /** Null if the song is streamed or its file has no readable details. */
    suspend fun read(song: SongEntity): SongTags? = withContext(Dispatchers.IO) {
        if (song.isDemo) return@withContext null
        try {
            val tags = open(song, "r").use { TagLib.getMetadata(it.dup().detachFd(), readPictures = false) }?.propertyMap
                ?: return@withContext null
            fun value(name: String) = tags[name]?.joinToString("; ").orEmpty()
            SongTags(
                title = value("TITLE"),
                artist = value("ARTIST"),
                album = value("ALBUM"),
                albumArtist = value("ALBUMARTIST"),
                genre = value("GENRE"),
                year = value("DATE"),
                track = value("TRACKNUMBER")
            )
        } catch (e: Exception) {
            Log.w(TAG, "Couldn't read the details of ${song.dataUri}", e)
            null
        } catch (e: LinkageError) {
            Log.w(TAG, "The tag library is not available", e)
            null
        }
    }

    /** [beforeReplacing] runs on the main thread, right before the song's own file is changed. */
    suspend fun write(song: SongEntity, changes: Map<String, String>, beforeReplacing: () -> Unit): Result =
        withContext(Dispatchers.IO) {
            val extension = song.filePath.orEmpty().substringAfterLast('/').substringAfterLast('.', "")
            val copy = File(context.cacheDir, "song_edit.$extension") // The library needs the file type
            try {
                accessNeeded(song)?.let { return@withContext Result.NeedsAccess(it) }
                open(song, "r").use { source ->
                    FileInputStream(source.fileDescriptor).use { input ->
                        copy.outputStream().use { input.copyTo(it) }
                    }
                }
                if (!editCopy(copy, changes)) return@withContext Result.Failed
                open(song, "rw").use { target ->
                    withContext(Dispatchers.Main) { beforeReplacing() }
                    // Once started, finish it even if the screen is closed
                    withContext(NonCancellable) { replace(target, copy) }
                }
                Result.Saved
            } catch (e: SecurityException) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && e is RecoverableSecurityException) {
                    Result.NeedsAccess(FileAccess.Consent(e.userAction.actionIntent.intentSender))
                } else {
                    Log.w(TAG, "No access to ${song.dataUri}", e)
                    Result.Failed
                }
            } catch (e: Exception) {
                Log.e(TAG, "Couldn't change ${song.dataUri}", e)
                Result.Failed
            } catch (e: LinkageError) {
                Log.e(TAG, "The tag library is not available", e)
                Result.Failed
            } finally {
                copy.delete()
            }
        }

    /** Asks Android to read the file again. True once it shows the same title, artist and album. */
    suspend fun isIndexed(song: SongEntity, tags: SongTags): Boolean {
        if (!song.isOnPhone) return true
        val path = song.filePath ?: return false
        withTimeoutOrNull(10_000) {
            suspendCancellableCoroutine { continuation ->
                MediaScannerConnection.scanFile(context, arrayOf(path), null) { _, _ ->
                    if (continuation.isActive) continuation.resume(Unit)
                }
            }
        }
        return withContext(Dispatchers.IO) {
            val columns = arrayOf(
                MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.ALBUM
            )
            try {
                resolver.query(Uri.parse(song.dataUri), columns, null, null, null)?.use {
                    it.moveToFirst() && it.getString(0) == tags.title.trim() &&
                        it.getString(1) == tags.artist.trim() && it.getString(2) == tags.album.trim()
                } ?: false
            } catch (e: RuntimeException) {
                Log.w(TAG, "Couldn't check the scan of $path", e)
                false
            }
        }
    }

    // Songs found by the scan belong to the phone. Imported ones are in Fluidica's own folder.
    private val SongEntity.isOnPhone: Boolean get() = dataUri.startsWith("content://")

    private fun accessNeeded(song: SongEntity): FileAccess? {
        if (!song.isOnPhone) return null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val uri = Uri.parse(song.dataUri)
            val canWrite = context.checkUriPermission(
                uri, Process.myPid(), Process.myUid(), Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            ) == PackageManager.PERMISSION_GRANTED
            return if (canWrite) null else {
                FileAccess.Consent(MediaStore.createWriteRequest(resolver, listOf(uri)).intentSender)
            }
        }
        // Android 10 asks when the file is opened
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) return null
        val canWrite = ContextCompat.checkSelfPermission(
            context, android.Manifest.permission.WRITE_EXTERNAL_STORAGE
        ) == PackageManager.PERMISSION_GRANTED
        return if (canWrite) null else FileAccess.StoragePermission
    }

    private fun open(song: SongEntity, mode: String): ParcelFileDescriptor =
        if (song.isOnPhone) {
            resolver.openFileDescriptor(Uri.parse(song.dataUri), mode) ?: throw IOException("The file can't be opened")
        } else {
            ParcelFileDescriptor.open(File(song.dataUri), ParcelFileDescriptor.parseMode(mode))
        }

    /** True only if the copy has the new details and everything else in it is still the same. */
    private fun editCopy(copy: File, changes: Map<String, String>): Boolean {
        // The library closes each file handle it is given
        fun handle(mode: Int) = ParcelFileDescriptor.open(copy, mode).detachFd()
        val readOnly = ParcelFileDescriptor.MODE_READ_ONLY

        val before = TagLib.getMetadata(handle(readOnly)) ?: return false
        val lengthBefore = TagLib.getAudioProperties(handle(readOnly))?.length ?: return false

        val expected = HashMap(before.propertyMap)
        changes.forEach { (name, value) ->
            if (value.isEmpty()) expected.remove(name) else expected[name] = arrayOf(value)
        }
        if (!TagLib.savePropertyMap(handle(ParcelFileDescriptor.MODE_READ_WRITE), HashMap(expected))) return false

        val after = TagLib.getMetadata(handle(readOnly)) ?: return false
        val lengthAfter = TagLib.getAudioProperties(handle(readOnly))?.length ?: return false
        val hasSameTags = after.propertyMap.keys == expected.keys &&
            expected.all { (name, values) -> values.contentEquals(after.propertyMap[name]) }
        val hasSamePictures = before.pictures.size == after.pictures.size &&
            before.pictures.indices.all { before.pictures[it].data.contentEquals(after.pictures[it].data) }
        val isIntact = hasSameTags && hasSamePictures && abs(lengthAfter - lengthBefore) < 1000
        if (!isIntact) Log.w(TAG, "The edited copy is not as expected, so the file is left alone")
        return isIntact
    }

    private fun replace(target: ParcelFileDescriptor, copy: File) {
        fun overwrite() {
            copy.inputStream().channel.use { source ->
                // Not closed here, because the caller owns the file handle
                val output = FileOutputStream(target.fileDescriptor).channel
                output.position(0)
                var done = 0L
                while (done < source.size()) done += source.transferTo(done, source.size() - done, output)
                output.truncate(source.size())
                target.fileDescriptor.sync()
            }
        }
        try {
            overwrite()
        } catch (e: IOException) {
            // The copy is still complete, so try once more rather than leave half a file
            Log.w(TAG, "Saving the file failed, trying again", e)
            overwrite()
        }
    }

    private companion object {
        const val TAG = "SongFileEditor"
    }
}
