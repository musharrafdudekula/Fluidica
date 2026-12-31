package com.example

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.IBinder
import android.support.v4.media.session.MediaSessionCompat
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.media.app.NotificationCompat.MediaStyle

/** Keeps music playing in the background and shows the playback notification. */
class MusicService : Service() {

    override fun attachBaseContext(newBase: Context?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && newBase != null) {
            super.attachBaseContext(newBase.createAttributionContext("MusicPlayer"))
        } else {
            super.attachBaseContext(newBase)
        }
    }

    companion object {
        private const val TAG = "MusicService"
        const val CHANNEL_ID = "liquid_music_playback_channel"
        const val NOTIFICATION_ID = 1001

        private const val ACTION_SHOW = "com.example.action.SHOW"
        private const val ACTION_STOP = "com.example.action.STOP"
        private const val ACTION_PLAY = "com.example.action.PLAY"
        private const val ACTION_PAUSE = "com.example.action.PAUSE"
        private const val ACTION_NEXT = "com.example.action.NEXT"
        private const val ACTION_PREVIOUS = "com.example.action.PREVIOUS"
        private const val ACTION_FAVORITE = "com.example.action.FAVORITE"

        var controls: PlaybackControls? = null
        var sessionToken: MediaSessionCompat.Token? = null

        private var nowPlaying: NowPlaying? = null
        private var artwork: Bitmap? = null
        private var isServiceRunning = false

        /** Starts the service if needed, then shows [song] in the notification. */
        fun show(context: Context, song: NowPlaying, albumArt: Bitmap?) {
            nowPlaying = song
            artwork = albumArt
            val intent = Intent(context, MusicService::class.java).setAction(ACTION_SHOW)
            try {
                if (isServiceRunning) {
                    context.startService(intent)
                } else {
                    ContextCompat.startForegroundService(context, intent)
                    isServiceRunning = true
                }
            } catch (e: IllegalStateException) {
                // Android can refuse to start a service while the app is in the background.
                Log.w(TAG, "Could not show the playback notification", e)
            }
        }

        fun stop(context: Context) {
            if (!isServiceRunning) return
            try {
                context.startService(Intent(context, MusicService::class.java).setAction(ACTION_STOP))
            } catch (e: IllegalStateException) {
                Log.w(TAG, "Could not stop the playback service", e)
            }
            isServiceRunning = false
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_SHOW -> startForeground(NOTIFICATION_ID, buildNotification())
            ACTION_STOP -> {
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
                stopSelf(startId)
            }
            ACTION_PLAY -> controls?.play()
            ACTION_PAUSE -> controls?.pause()
            ACTION_NEXT -> controls?.next()
            ACTION_PREVIOUS -> controls?.previous()
            ACTION_FAVORITE -> controls?.toggleFavorite()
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

    private fun buildNotification(): Notification {
        val song = nowPlaying
        val isPlaying = song?.isPlaying == true
        val isFavorite = song?.isFavorite == true

        val openApp = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_player_note)
            .setContentTitle(song?.title ?: getString(R.string.app_name))
            .setContentText(song?.artist)
            .setLargeIcon(artwork)
            .setContentIntent(openApp)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(isPlaying)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .addAction(R.drawable.ic_player_previous, "Previous", serviceIntent(ACTION_PREVIOUS))
            .addAction(
                if (isPlaying) R.drawable.ic_player_pause else R.drawable.ic_player_play,
                if (isPlaying) "Pause" else "Play",
                serviceIntent(if (isPlaying) ACTION_PAUSE else ACTION_PLAY)
            )
            .addAction(R.drawable.ic_player_next, "Next", serviceIntent(ACTION_NEXT))
            .addAction(
                if (isFavorite) R.drawable.ic_player_favorite else R.drawable.ic_player_favorite_border,
                if (isFavorite) "Remove from favorites" else "Add to favorites",
                serviceIntent(ACTION_FAVORITE)
            )
            .setStyle(MediaStyle().setMediaSession(sessionToken).setShowActionsInCompactView(0, 1, 2))
            .build()
    }

    private fun serviceIntent(action: String): PendingIntent =
        PendingIntent.getService(
            this, 0,
            Intent(this, MusicService::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        isServiceRunning = false
    }
}
