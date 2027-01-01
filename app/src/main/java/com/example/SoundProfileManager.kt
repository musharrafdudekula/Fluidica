package com.example

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Switches between sound profiles, by hand or when a linked device connects.
 *
 * Like the seat settings in a car, changes belong to whichever profile is on. They are read from
 * the player when another profile takes over, so nothing else has to know about profiles.
 */
class SoundProfileManager(
    context: Context,
    private val player: AudioPlayerManager,
    private val currentLook: () -> ProfileLook,
    private val applyLook: (ProfileLook) -> Unit,
    private val onSwitchedByDevice: (SoundProfile) -> Unit
) {
    private val prefs = context.getSharedPreferences("sound_profiles", Context.MODE_PRIVATE)
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val _profiles = MutableStateFlow(
        prefs.getString(KEY_PROFILES, null)?.let(SoundProfiles::fromJson)
            ?: SoundProfiles.starting(player.soundChoices, player.isSmartShuffleEnabled.value, currentLook())
    )
    val profiles: StateFlow<SoundProfiles> = _profiles.asStateFlow()

    private val _connectedDevices = MutableStateFlow<Set<String>>(emptySet())
    val connectedDevices: StateFlow<Set<String>> = _connectedDevices.asStateFlow()

    // Android also calls this once with everything that is already connected
    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(added: Array<out AudioDeviceInfo>) = readDevices()
        override fun onAudioDevicesRemoved(removed: Array<out AudioDeviceInfo>) = readDevices()
    }

    fun start() = audioManager.registerAudioDeviceCallback(deviceCallback, Handler(Looper.getMainLooper()))

    fun stop() {
        audioManager.unregisterAudioDeviceCallback(deviceCallback)
        save(withCurrentChoices())
    }

    /** The profiles, with the changes made since the current one was turned on. */
    fun withCurrentChoices(): SoundProfiles {
        val profiles = _profiles.value
        val look = currentLook()
        val active = profiles.active
        return profiles.update(
            active.copy(
                sound = player.soundChoices,
                isWeightedShuffle = player.isSmartShuffleEnabled.value,
                look = if (active.id == SoundProfiles.NORMAL || look != profiles.lookOf(active)) look else active.look
            )
        )
    }

    fun change(transform: (SoundProfiles) -> SoundProfiles) {
        val before = withCurrentChoices()
        val after = transform(before)
        _profiles.value = after
        save(after)
        if (after.activeId != before.activeId) turnOn(after, before.active)
    }

    private fun turnOn(profiles: SoundProfiles, previous: SoundProfile) {
        val profile = profiles.active
        player.applySound(profile.sound)
        player.setSmartShuffleEnabled(profile.isWeightedShuffle)
        profiles.lookOf(profile)?.let(applyLook)
        when {
            profile.sleepMinutes != null -> player.setSleepTimer(SleepTimer.Countdown(profile.sleepMinutes * 60L))
            // The timer came with the previous profile, so it leaves with it
            previous.sleepMinutes != null -> player.setSleepTimer(null)
        }
    }

    private fun readDevices() {
        val before = _connectedDevices.value
        val now = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).mapNotNullTo(LinkedHashSet()) { nameOf(it) }
        if (now == before && now.isNotEmpty()) return
        _connectedDevices.value = now
        val activeBefore = _profiles.value.activeId
        change { it.onDevicesChanged(before, now) }
        val active = _profiles.value.active
        if (active.id != activeBefore) onSwitchedByDevice(active)
    }

    private fun save(profiles: SoundProfiles) = prefs.edit().putString(KEY_PROFILES, profiles.toJson()).apply()

    companion object {
        const val WIRED = "Wired headphones"
        private const val KEY_PROFILES = "profiles"

        private fun nameOf(device: AudioDeviceInfo): String? = when (device.type) {
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLE_HEADSET,
            AudioDeviceInfo.TYPE_BLE_SPEAKER -> device.productName?.toString()?.trim()?.ifEmpty { null } ?: "Bluetooth"
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_USB_HEADSET -> WIRED
            else -> null
        }
    }
}
