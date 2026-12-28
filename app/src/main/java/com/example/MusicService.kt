package com.example
 
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
 
class MusicService : Service() {

    override fun attachBaseContext(newBase: android.content.Context?) {
        if (Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S && newBase != null) {
            super.attachBaseContext(newBase.createAttributionContext("MusicPlayer"))
        } else {
            super.attachBaseContext(newBase)
        }
    }

    interface MusicServiceListener {
        fun onPlayPause()
        fun onNext()
        fun onPrev()
        fun onFavoriteToggle()
    }
 
    companion object {
        const val CHANNEL_ID = "liquid_music_playback_channel"
        const val NOTIFICATION_ID = 1001
 
        const val ACTION_START = "com.example.action.START"
        const val ACTION_UPDATE = "com.example.action.UPDATE"
        const val ACTION_STOP = "com.example.action.STOP"
 
        const val EXTRA_SONG_TITLE = "extra_song_title"
        const val EXTRA_SONG_ARTIST = "extra_song_artist"
        const val EXTRA_IS_PLAYING = "extra_is_playing"
        const val EXTRA_ALBUM_ID = "extra_album_id"
        const val EXTRA_IS_FAVORITE = "extra_is_favorite"
 
        var listener: MusicServiceListener? = null
        private var lastTitle = ""
        private var lastArtist = ""
        private var lastIsPlaying = false
        private var lastAlbumId = 0L
        private var lastIsFavorite = false
        private var isServiceRunning = false
 
        fun startService(context: Context, songTitle: String, songArtist: String, isPlaying: Boolean, albumId: Long = 0L, isFavorite: Boolean = false) {
            lastTitle = songTitle
            lastArtist = songArtist
            lastIsPlaying = isPlaying
            lastAlbumId = albumId
            lastIsFavorite = isFavorite
            val intent = Intent(context, MusicService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_SONG_TITLE, songTitle)
                putExtra(EXTRA_SONG_ARTIST, songArtist)
                putExtra(EXTRA_IS_PLAYING, isPlaying)
                putExtra(EXTRA_ALBUM_ID, albumId)
                putExtra(EXTRA_IS_FAVORITE, isFavorite)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
            isServiceRunning = true
        }
 
        fun updateNotification(context: Context, songTitle: String, songArtist: String, isPlaying: Boolean, albumId: Long = 0L, isFavorite: Boolean = false) {
            if (!isServiceRunning) {
                startService(context, songTitle, songArtist, isPlaying, albumId, isFavorite)
                return
            }
            lastTitle = songTitle
            lastArtist = songArtist
            lastIsPlaying = isPlaying
            lastAlbumId = albumId
            lastIsFavorite = isFavorite
            val intent = Intent(context, MusicService::class.java).apply {
                action = ACTION_UPDATE
                putExtra(EXTRA_SONG_TITLE, songTitle)
                putExtra(EXTRA_SONG_ARTIST, songArtist)
                putExtra(EXTRA_IS_PLAYING, isPlaying)
                putExtra(EXTRA_ALBUM_ID, albumId)
                putExtra(EXTRA_IS_FAVORITE, isFavorite)
            }
            context.startService(intent)
        }
 
        fun stopService(context: Context) {
            if (!isServiceRunning) return
            val intent = Intent(context, MusicService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
            isServiceRunning = false
        }
    }
 
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }
 
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: return START_NOT_STICKY
 
        when (action) {
            ACTION_START -> {
                val title = intent.getStringExtra(EXTRA_SONG_TITLE) ?: "Unknown"
                val artist = intent.getStringExtra(EXTRA_SONG_ARTIST) ?: "Unknown"
                val isPlaying = intent.getBooleanExtra(EXTRA_IS_PLAYING, false)
                val albumId = intent.getLongExtra(EXTRA_ALBUM_ID, 0L)
                val isFavorite = intent.getBooleanExtra(EXTRA_IS_FAVORITE, false)
                val notification = buildNotification(title, artist, isPlaying, albumId, isFavorite)
                startForeground(NOTIFICATION_ID, notification)
            }
            ACTION_UPDATE -> {
                val title = intent.getStringExtra(EXTRA_SONG_TITLE) ?: "Unknown"
                val artist = intent.getStringExtra(EXTRA_SONG_ARTIST) ?: "Unknown"
                val isPlaying = intent.getBooleanExtra(EXTRA_IS_PLAYING, false)
                val albumId = intent.getLongExtra(EXTRA_ALBUM_ID, 0L)
                val isFavorite = intent.getBooleanExtra(EXTRA_IS_FAVORITE, false)
                val notification = buildNotification(title, artist, isPlaying, albumId, isFavorite)
                val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                notificationManager.notify(NOTIFICATION_ID, notification)
            }
            ACTION_STOP -> {
                stopForeground(true)
                stopSelf()
            }
            "ACTION_PLAY_PAUSE" -> {
                listener?.onPlayPause()
                // Update local visual state in notification immediately to be responsive
                val title = lastTitle
                val artist = lastArtist
                val newPlaying = !lastIsPlaying
                updateNotification(this, title, artist, newPlaying, lastAlbumId, lastIsFavorite)
            }
            "ACTION_NEXT" -> {
                listener?.onNext()
            }
            "ACTION_PREV" -> {
                listener?.onPrev()
            }
            "ACTION_FAVORITE" -> {
                listener?.onFavoriteToggle()
            }
        }
 
        return START_NOT_STICKY
    }
 
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Music Playback Controls",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows controls for active music playback"
                setShowBadge(false)
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }
 
    private fun buildNotification(title: String, artist: String, isPlaying: Boolean, albumId: Long, isFavorite: Boolean): Notification {
        val mainIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val mainPendingIntent = PendingIntent.getActivity(
            this, 0, mainIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
 
        val prevIntent = Intent(this, MusicService::class.java).apply { action = "ACTION_PREV" }
        val prevPendingIntent = PendingIntent.getService(
            this, 1, prevIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
 
        val playPauseIntent = Intent(this, MusicService::class.java).apply { action = "ACTION_PLAY_PAUSE" }
        val playPausePendingIntent = PendingIntent.getService(
            this, 2, playPauseIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
 
        val nextIntent = Intent(this, MusicService::class.java).apply { action = "ACTION_NEXT" }
        val nextPendingIntent = PendingIntent.getService(
            this, 3, nextIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
 
        val favIntent = Intent(this, MusicService::class.java).apply { action = "ACTION_FAVORITE" }
        val favPendingIntent = PendingIntent.getService(
            this, 4, favIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
 
        // Try to load album art bitmap
        var albumArtBitmap: android.graphics.Bitmap? = null
        val localArtFile = java.io.File(filesDir, "downloads/art_${albumId}.jpg")
        if (localArtFile.exists()) {
            try {
                val inputStream = java.io.FileInputStream(localArtFile)
                albumArtBitmap = android.graphics.BitmapFactory.decodeStream(inputStream)
                inputStream.close()
            } catch (e: Exception) {
                // Ignore fallback
            }
        } else if (albumId > 0) {
            try {
                val artUri = android.content.ContentUris.withAppendedId(
                    android.net.Uri.parse("content://media/external/audio/albumart"),
                    albumId
                )
                val inputStream = contentResolver.openInputStream(artUri)
                albumArtBitmap = android.graphics.BitmapFactory.decodeStream(inputStream)
                inputStream?.close()
            } catch (e: Exception) {
                // Ignore fallback
            }
        }
 
        // Inflate RemoteViews
        val collapsedView = android.widget.RemoteViews(packageName, R.layout.notification_player)
        val expandedView = android.widget.RemoteViews(packageName, R.layout.notification_player_expanded)
 
        // Bind song details
        collapsedView.setTextViewText(R.id.notification_song_title, title)
        collapsedView.setTextViewText(R.id.notification_song_artist, artist)
        collapsedView.setImageViewResource(
            R.id.notification_btn_play_pause,
            if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        )
 
        expandedView.setTextViewText(R.id.notification_song_title, title)
        expandedView.setTextViewText(R.id.notification_song_artist, artist)
        expandedView.setImageViewResource(
            R.id.notification_btn_play_pause,
            if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        )
        expandedView.setImageViewResource(
            R.id.notification_btn_fav,
            if (isFavorite) android.R.drawable.btn_star_big_on else android.R.drawable.btn_star_big_off
        )
 
        if (albumArtBitmap != null) {
            collapsedView.setImageViewBitmap(R.id.notification_album_art, albumArtBitmap)
            expandedView.setImageViewBitmap(R.id.notification_album_art, albumArtBitmap)
        } else {
            collapsedView.setImageViewResource(R.id.notification_album_art, android.R.drawable.ic_media_play)
            expandedView.setImageViewResource(R.id.notification_album_art, android.R.drawable.ic_media_play)
        }
 
        // Set click handlers
        collapsedView.setOnClickPendingIntent(R.id.notification_btn_prev, prevPendingIntent)
        collapsedView.setOnClickPendingIntent(R.id.notification_btn_play_pause, playPausePendingIntent)
        collapsedView.setOnClickPendingIntent(R.id.notification_btn_next, nextPendingIntent)
 
        expandedView.setOnClickPendingIntent(R.id.notification_btn_prev, prevPendingIntent)
        expandedView.setOnClickPendingIntent(R.id.notification_btn_play_pause, playPausePendingIntent)
        expandedView.setOnClickPendingIntent(R.id.notification_btn_next, nextPendingIntent)
        expandedView.setOnClickPendingIntent(R.id.notification_btn_fav, favPendingIntent)
 
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentIntent(mainPendingIntent)
            .setCustomContentView(collapsedView)
            .setCustomBigContentView(expandedView)
            .setStyle(androidx.media.app.NotificationCompat.DecoratedMediaCustomViewStyle())
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(isPlaying)
            .setShowWhen(false)
 
        return builder.build()
    }
 
    override fun onBind(intent: Intent?): IBinder? = null
 
    override fun onDestroy() {
        super.onDestroy()
        isServiceRunning = false
    }
}
