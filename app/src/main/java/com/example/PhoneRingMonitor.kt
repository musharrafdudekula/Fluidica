package com.example

import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.telephony.PhoneStateListener
import android.telephony.TelephonyManager
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat

/**
 * Reports when the phone starts ringing and when the call is over. Needs no permission.
 *
 * Android also takes the sound away from music apps for calls, which AudioFocusPolicy handles.
 * This notices the ring itself, so the music stops right away.
 */
class PhoneRingMonitor(private val context: Context, private val onBusyChanged: (Boolean) -> Unit) {

    private var isBusy = false
    private var stopWatching: (() -> Unit)? = null

    fun start() {
        if (stopWatching != null) return
        stopWatching = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) watchAudioMode() else watchCallState()
    }

    fun stop() {
        stopWatching?.invoke()
        stopWatching = null
        publish(false)
    }

    private fun publish(busy: Boolean) {
        if (busy != isBusy) {
            isBusy = busy
            onBusyChanged(busy)
        }
    }

    /** Android 12 and newer. Also covers calling apps that switch the phone to ringing. */
    @RequiresApi(Build.VERSION_CODES.S)
    private fun watchAudioMode(): () -> Unit {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val listener = AudioManager.OnModeChangedListener { mode ->
            when (mode) {
                AudioManager.MODE_RINGTONE -> publish(true)
                AudioManager.MODE_NORMAL -> publish(false)
            }
        }
        audioManager.addOnModeChangedListener(ContextCompat.getMainExecutor(context), listener)
        return { audioManager.removeOnModeChangedListener(listener) }
    }

    /** Android 11 and older share the call state with every app. */
    @Suppress("DEPRECATION")
    private fun watchCallState(): (() -> Unit)? {
        val telephony = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager ?: return null
        val listener = object : PhoneStateListener() {
            @Deprecated("Deprecated in Java")
            override fun onCallStateChanged(state: Int, phoneNumber: String?) =
                publish(state != TelephonyManager.CALL_STATE_IDLE)
        }
        return try {
            telephony.listen(listener, PhoneStateListener.LISTEN_CALL_STATE)
            val stop = { telephony.listen(listener, PhoneStateListener.LISTEN_NONE) }
            stop
        } catch (e: RuntimeException) {
            Log.w("PhoneRingMonitor", "Call state is not available", e)
            null
        }
    }
}
