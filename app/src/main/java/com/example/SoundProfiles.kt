package com.example

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** The theme part of a profile. */
data class ProfileLook(val followsPhone: Boolean, val isDark: Boolean, val preset: String)

/**
 * A set of sound choices for one situation, such as driving.
 * [look] is null while the profile uses the same theme as the Normal profile.
 */
data class SoundProfile(
    val id: String,
    val name: String,
    val sound: SoundChoices,
    val isWeightedShuffle: Boolean = true,
    val look: ProfileLook? = null,
    val sleepMinutes: Int? = null,
    val devices: List<String> = emptyList()
) {
    /** A short line about what the profile does. */
    fun summary(): String = listOfNotNull(
        "${sound.preset} equalizer".takeIf { sound.isEqualizerOn && sound.preset != "Flat" },
        "${sound.crossfadeSeconds} s crossfade".takeIf { sound.isCrossfadeOn },
        sleepMinutes?.let { "$it min sleep timer" }
    ).joinToString(" · ").ifEmpty { "Standard sound" }
}

/**
 * All profiles and the one in use. [autoDevice] is the device that turned the current profile on,
 * and [returnId] is the profile to go back to once that device is gone.
 */
data class SoundProfiles(
    val all: List<SoundProfile>,
    val activeId: String = NORMAL,
    val autoDevice: String? = null,
    val returnId: String? = null
) {
    val active: SoundProfile get() = find(activeId) ?: all.first()

    fun find(id: String?): SoundProfile? = all.find { it.id == id }

    fun lookOf(profile: SoundProfile): ProfileLook? = profile.look ?: find(NORMAL)?.look

    fun update(profile: SoundProfile) = copy(all = all.map { if (it.id == profile.id) profile else it })

    /** The user picked a profile, so it stays on whatever gets connected or disconnected. */
    fun switchTo(id: String) = if (find(id) == null) this else copy(activeId = id, autoDevice = null, returnId = null)

    fun add(profile: SoundProfile) = copy(all = all + profile)

    fun delete(id: String): SoundProfiles {
        if (id == NORMAL) return this
        val rest = copy(all = all.filter { it.id != id }, returnId = if (returnId == id) NORMAL else returnId)
        return if (activeId == id) rest.switchTo(NORMAL) else rest
    }

    /** A device belongs to one profile at most. Linking one that is connected turns the profile on. */
    fun link(id: String, device: String, connected: Set<String>): SoundProfiles {
        val linked = copy(all = all.map {
            it.copy(devices = if (it.id == id) (it.devices - device) + device else it.devices - device)
        })
        return if (device in connected) linked.turnOnFor(device) else linked
    }

    fun unlink(device: String): SoundProfiles {
        val unlinked = copy(all = all.map { it.copy(devices = it.devices - device) })
        return if (autoDevice == device) unlinked.copy(autoDevice = null, returnId = null) else unlinked
    }

    fun onDevicesChanged(before: Set<String>, now: Set<String>): SoundProfiles {
        val isDeviceGone = autoDevice != null && autoDevice !in now
        val start = if (isDeviceGone) switchTo(find(returnId)?.id ?: NORMAL) else this
        // Once its device is gone, another one that is still connected can take over
        val candidates = if (isDeviceGone) now else now - before
        val device = candidates.lastOrNull { start.ownerOf(it) != null } ?: return start
        return start.turnOnFor(device)
    }

    private fun ownerOf(device: String) = all.find { device in it.devices }

    private fun turnOnFor(device: String): SoundProfiles {
        val owner = ownerOf(device) ?: return this
        if (owner.id == activeId) return this
        return copy(
            activeId = owner.id,
            autoDevice = device,
            returnId = if (autoDevice != null) returnId else activeId
        )
    }

    fun toJson(): String = JSONObject()
        .put("active", activeId)
        .putOpt("autoDevice", autoDevice)
        .putOpt("return", returnId)
        .put("profiles", JSONArray(all.map { it.toJson() }))
        .toString()

    companion object {
        const val NORMAL = "normal"
        const val MAX_NAME_LENGTH = 24

        /** What everyone starts with. Normal keeps the choices the user has already made. */
        fun starting(sound: SoundChoices, isWeightedShuffle: Boolean, look: ProfileLook) = SoundProfiles(
            listOf(
                SoundProfile(NORMAL, "Normal", sound, isWeightedShuffle, look),
                SoundProfile(
                    "car", "Car",
                    SoundChoices(isCrossfadeOn = true, crossfadeSeconds = 4, preset = "Dance", bands = listOf(6, 0, 2, 4, 1)),
                    isWeightedShuffle
                ),
                SoundProfile("earbuds", "Earbuds", sound, isWeightedShuffle),
                SoundProfile(
                    "sleep", "Sleep",
                    SoundChoices(
                        isCrossfadeOn = true, crossfadeSeconds = 8, isVolumeNormalized = false,
                        preset = "Custom", bands = listOf(-2, 0, 0, -4, -6)
                    ),
                    isWeightedShuffle,
                    look = look.copy(followsPhone = false, isDark = true),
                    sleepMinutes = 30
                )
            )
        )

        /** Null if the text can't be read, so the app can start over instead of crashing. */
        fun fromJson(text: String): SoundProfiles? = try {
            val json = JSONObject(text)
            val list = json.getJSONArray("profiles")
            val profiles = List(list.length()) { profileFrom(list.getJSONObject(it)) }
            SoundProfiles(
                all = profiles,
                activeId = json.getString("active"),
                autoDevice = json.textOrNull("autoDevice"),
                returnId = json.textOrNull("return")
            ).takeIf { it.find(NORMAL) != null && it.find(it.activeId) != null }
        } catch (e: JSONException) {
            null
        }
    }
}

private fun JSONObject.textOrNull(key: String): String? = if (has(key)) getString(key) else null

private fun SoundProfile.toJson() = JSONObject()
    .put("id", id)
    .put("name", name)
    .put("crossfade", sound.isCrossfadeOn)
    .put("crossfadeSeconds", sound.crossfadeSeconds)
    .put("normalized", sound.isVolumeNormalized)
    .put("equalizer", sound.isEqualizerOn)
    .put("preset", sound.preset)
    .put("bands", JSONArray(sound.bands))
    .put("weightedShuffle", isWeightedShuffle)
    .put("devices", JSONArray(devices))
    .putOpt("sleepMinutes", sleepMinutes)
    .putOpt("look", look?.let {
        JSONObject().put("followsPhone", it.followsPhone).put("dark", it.isDark).put("preset", it.preset)
    })

private fun profileFrom(json: JSONObject): SoundProfile {
    val bands = json.getJSONArray("bands").let { list -> List(list.length()) { list.getInt(it) } }
    if (bands.size != SoundChoices.BAND_COUNT) throw JSONException("Wrong number of bands")
    return SoundProfile(
        id = json.getString("id"),
        name = json.getString("name"),
        sound = SoundChoices(
            isCrossfadeOn = json.getBoolean("crossfade"),
            crossfadeSeconds = json.getInt("crossfadeSeconds"),
            isVolumeNormalized = json.getBoolean("normalized"),
            isEqualizerOn = json.getBoolean("equalizer"),
            preset = json.getString("preset"),
            bands = bands
        ),
        isWeightedShuffle = json.getBoolean("weightedShuffle"),
        look = json.optJSONObject("look")?.let {
            ProfileLook(it.getBoolean("followsPhone"), it.getBoolean("dark"), it.getString("preset"))
        },
        sleepMinutes = if (json.has("sleepMinutes")) json.getInt("sleepMinutes") else null,
        devices = json.getJSONArray("devices").let { list -> List(list.length()) { list.getString(it) } }
    )
}
