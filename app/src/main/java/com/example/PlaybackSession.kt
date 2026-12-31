package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import android.util.Log
import java.io.File

/** What the lock screen, headset and notification can ask the player to do. */
interface PlaybackControls {
    fun play()
    fun pause()
    fun next()
    fun previous()
    fun seekTo(positionMs: Long)
    fun toggleFavorite()
}

/** The song details shown outside the app. */
data class NowPlaying(
    val songId: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val isPlaying: Boolean,
    val isFavorite: Boolean
)

/** Tells Android what is playing, so headset buttons, the lock screen and system controls work. */
class PlaybackSession(context: Context, private val controls: PlaybackControls) {

    private var current: NowPlaying? = null

    private val session = MediaSessionCompat(context, "Fluidica").apply {
        setCallback(object : MediaSessionCompat.Callback() {
            override fun onPlay() = controls.play()
            override fun onPause() = controls.pause()
            override fun onStop() = controls.pause()
            override fun onSkipToNext() = controls.next()
            override fun onSkipToPrevious() = controls.previous()
            override fun onSeekTo(pos: Long) = controls.seekTo(pos)
            override fun onCustomAction(action: String?, extras: Bundle?) {
                if (action == ACTION_FAVORITE) controls.toggleFavorite()
            }
        })
    }

    val token: MediaSessionCompat.Token get() = session.sessionToken

    fun update(nowPlaying: NowPlaying, artwork: Bitmap?, positionMs: Long) {
        current = nowPlaying
        session.setMetadata(
            MediaMetadataCompat.Builder()
                .putString(MediaMetadataCompat.METADATA_KEY_MEDIA_ID, nowPlaying.songId.toString())
                .putString(MediaMetadataCompat.METADATA_KEY_TITLE, nowPlaying.title)
                .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, nowPlaying.artist)
                .putString(MediaMetadataCompat.METADATA_KEY_ALBUM, nowPlaying.album)
                .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, nowPlaying.durationMs)
                .apply { if (artwork != null) putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, artwork) }
                .build()
        )
        updatePosition(positionMs)
        session.isActive = true
    }

    /** Android moves the seek bar by itself while playing, so this is only needed after a jump. */
    fun updatePosition(positionMs: Long) {
        val nowPlaying = current ?: return
        val state = if (nowPlaying.isPlaying) PlaybackStateCompat.STATE_PLAYING else PlaybackStateCompat.STATE_PAUSED
        session.setPlaybackState(
            stateBuilder(state, positionMs, if (nowPlaying.isPlaying) 1f else 0f)
                .addCustomAction(
                    ACTION_FAVORITE,
                    if (nowPlaying.isFavorite) "Remove from favorites" else "Add to favorites",
                    if (nowPlaying.isFavorite) R.drawable.ic_player_favorite else R.drawable.ic_player_favorite_border
                )
                .build()
        )
    }

    /** The queue has ended. The session stays active so a headset can start it again. */
    fun stop() {
        session.setPlaybackState(stateBuilder(PlaybackStateCompat.STATE_STOPPED, 0L, 0f).build())
    }

    fun release() {
        session.isActive = false
        session.release()
    }

    private fun stateBuilder(state: Int, positionMs: Long, speed: Float) =
        PlaybackStateCompat.Builder()
            .setActions(
                PlaybackStateCompat.ACTION_PLAY or
                    PlaybackStateCompat.ACTION_PAUSE or
                    PlaybackStateCompat.ACTION_PLAY_PAUSE or
                    PlaybackStateCompat.ACTION_STOP or
                    PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
                    PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
                    PlaybackStateCompat.ACTION_SEEK_TO
            )
            .setState(state, positionMs, speed)

    companion object {
        const val ACTION_FAVORITE = "com.example.action.FAVORITE"
    }
}

/** Loads album art at a size that is safe to hand to the system. Call it off the main thread. */
object AlbumArtLoader {
    private const val TAG = "AlbumArtLoader"
    private const val MAX_SIZE = 512

    fun load(context: Context, albumId: Long): Bitmap? {
        val downloaded = File(context.filesDir, "downloads/art_$albumId.jpg")
        val uri = when {
            downloaded.exists() -> Uri.fromFile(downloaded)
            albumId > 0 -> Uri.parse("content://media/external/audio/albumart/$albumId")
            else -> return null
        }
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            val options = BitmapFactory.Options().apply { inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight) }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        } catch (e: Exception) {
            Log.d(TAG, "No album art for album $albumId")
            null
        }
    }

    internal fun sampleSize(width: Int, height: Int): Int {
        var sample = 1
        while (maxOf(width, height) / sample > MAX_SIZE) sample *= 2
        return sample
    }
}
