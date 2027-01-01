package com.example

import android.content.Context

/** What to show on top of the app when it opens, or when picked in Settings. */
enum class WelcomeScreen { NONE, FIRST_RUN, TOUR, WHATS_NEW }

data class ReleaseNote(val versionCode: Int, val versionName: String, val changes: List<String>)

/** Shown once after an update. Add the new version at the top for every release. */
object ReleaseNotes {
    val all = listOf(
        ReleaseNote(
            versionCode = 7,
            versionName = "1.2.0",
            changes = listOf(
                "Sound profiles: keep different sound settings for your car, earbuds and bedtime.",
                "A profile can turn on by itself when your car or headphones connect.",
                "The album art on Now Playing now moves with the real beats in your music.",
                "Crossfade, the equalizer and Appearance have their own pages in Settings.",
                "Your crossfade, equalizer and volume normalization choices stay when you reopen the app.",
                "Songs saved from a link get a proper name when the file has no title."
            )
        ),
        ReleaseNote(
            versionCode = 5,
            versionName = "1.1.0",
            changes = listOf(
                "Sort your songs by date added, name, artist or times played.",
                "Browse your music by folder in Your Library.",
                "Edit a song's title, artist, album, genre and more. Changes are saved in the file too.",
                "Make a ringtone from any part of a song.",
                "Rename and delete your playlists, or back them up to a file.",
                "Reopening the app brings back your whole queue, right where you stopped.",
                "The demo tracks disappear once you have music of your own.",
                "Music still pauses for calls, but Fluidica no longer asks for the Phone permission.",
                "Settings opens from every tab and brings you back to the same spot."
            )
        ),
        ReleaseNote(
            versionCode = 4,
            versionName = "1.0.3",
            changes = listOf(
                "Music pauses when your phone rings and carries on after the call.",
                "Headset buttons and the lock screen now control your music.",
                "Crossfade blends into the next song without starting it again.",
                "The song shown when you reopen the app now starts when you tap play.",
                "The sleep timer can stop at the end of the track or the queue.",
                "Missing something? Request a feature in Settings."
            )
        )
    )

    fun since(versionCode: Int): List<ReleaseNote> = all.filter { it.versionCode > versionCode }
}

/** Remembers which version the user has already been welcomed to. */
class WelcomeStore(context: Context) {
    // Left out of backups, so a new phone or a fresh install shows the tour again
    private val prefs = context.getSharedPreferences("app_welcome", Context.MODE_PRIVATE)

    val lastSeenVersion: Int get() = prefs.getInt(KEY_LAST_SEEN, 0)

    fun markSeen(versionCode: Int) {
        prefs.edit().putInt(KEY_LAST_SEEN, versionCode).apply()
    }

    companion object {
        private const val KEY_LAST_SEEN = "last_seen_version"

        fun screenAtLaunch(lastSeenVersion: Int, currentVersion: Int): WelcomeScreen = when {
            lastSeenVersion == 0 -> WelcomeScreen.FIRST_RUN
            lastSeenVersion < currentVersion && ReleaseNotes.since(lastSeenVersion).isNotEmpty() -> WelcomeScreen.WHATS_NEW
            else -> WelcomeScreen.NONE
        }
    }
}
