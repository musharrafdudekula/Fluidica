package com.example

import android.content.Context

/** The sound choices from Settings. The defaults are what a new install starts with. */
data class SoundChoices(
    val isCrossfadeOn: Boolean = false,
    val crossfadeSeconds: Int = 5,
    val isVolumeNormalized: Boolean = true,
    val isEqualizerOn: Boolean = true,
    val preset: String = "Flat",
    val bands: List<Int> = List(BAND_COUNT) { 0 }
) {
    companion object {
        const val BAND_COUNT = 5
    }
}

/** Keeps the sound choices on the phone, so they're still there when the app is reopened. */
class SoundStore(context: Context) {
    private val prefs = context.getSharedPreferences("music_settings", Context.MODE_PRIVATE)

    fun save(choices: SoundChoices) {
        prefs.edit()
            .putBoolean(KEY_CROSSFADE, choices.isCrossfadeOn)
            .putInt(KEY_CROSSFADE_SECONDS, choices.crossfadeSeconds)
            .putBoolean(KEY_NORMALIZED, choices.isVolumeNormalized)
            .putBoolean(KEY_EQUALIZER, choices.isEqualizerOn)
            .putString(KEY_PRESET, choices.preset)
            .putString(KEY_BANDS, choices.bands.joinToString(","))
            .apply()
    }

    fun load(): SoundChoices {
        val defaults = SoundChoices()
        val bands = prefs.getString(KEY_BANDS, null)?.split(",")?.mapNotNull { it.toIntOrNull() }
        // A preset without its bands would show the wrong name, so both come back or neither does
        val hasBands = bands?.size == SoundChoices.BAND_COUNT
        return SoundChoices(
            isCrossfadeOn = prefs.getBoolean(KEY_CROSSFADE, defaults.isCrossfadeOn),
            crossfadeSeconds = prefs.getInt(KEY_CROSSFADE_SECONDS, defaults.crossfadeSeconds),
            isVolumeNormalized = prefs.getBoolean(KEY_NORMALIZED, defaults.isVolumeNormalized),
            isEqualizerOn = prefs.getBoolean(KEY_EQUALIZER, defaults.isEqualizerOn),
            preset = prefs.getString(KEY_PRESET, null)?.takeIf { hasBands } ?: defaults.preset,
            bands = bands?.takeIf { hasBands } ?: defaults.bands
        )
    }

    private companion object {
        const val KEY_CROSSFADE = "crossfade_enabled"
        const val KEY_CROSSFADE_SECONDS = "crossfade_seconds"
        const val KEY_NORMALIZED = "volume_normalization_enabled"
        const val KEY_EQUALIZER = "equalizer_enabled"
        const val KEY_PRESET = "equalizer_preset"
        const val KEY_BANDS = "equalizer_bands"
    }
}
