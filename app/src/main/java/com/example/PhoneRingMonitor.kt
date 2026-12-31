package com.example

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.telephony.PhoneStateListener
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat

/**
 * Reports when the phone starts ringing and when the call is over.
 *
 * Android only takes the sound away from music apps when a ringtone is heard, so without this a
 * phone on silent or vibrate would keep playing until the call is answered.
 */
class PhoneRingMonitor(private val context: Context, private val onBusyChanged: (Boolean) -> Unit) {

    private var isOnCall = false
    private var isRinging = false
    private var isBusy = false
    private var stopCallState: (() -> Unit)? = null
    private var stopAudioMode: (() -> Unit)? = null

    /** Android 12 and newer need the Phone permission to share the call state. */
    val hasPermission: Boolean
        get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) ==
            PackageManager.PERMISSION_GRANTED

    /** Safe to call again, for example after the permission is granted. */
    fun start() {
        if (stopAudioMode == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            stopAudioMode = watchAudioMode()
        }
        if (stopCallState == null && hasPermission) {
            stopCallState = watchCallState()
        }
    }

    fun stop() {
        stopCallState?.invoke()
        stopCallState = null
        stopAudioMode?.invoke()
        stopAudioMode = null
        isOnCall = false
        isRinging = false
        publish()
    }

    private fun publish() {
        val busy = isOnCall || isRinging
        if (busy != isBusy) {
            isBusy = busy
            onBusyChanged(busy)
        }
    }

    private fun onCallState(state: Int) {
        isOnCall = state != TelephonyManager.CALL_STATE_IDLE
        publish()
    }

    private fun watchCallState(): (() -> Unit)? {
        val telephony = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager ?: return null
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val callback = CallStateCallback(::onCallState)
                telephony.registerTelephonyCallback(ContextCompat.getMainExecutor(context), callback)
                val stop = { telephony.unregisterTelephonyCallback(callback) }
                stop
            } else {
                watchCallStateLegacy(telephony)
            }
        } catch (e: RuntimeException) {
            // No permission, or a device without a phone
            Log.w(TAG, "Call state is not available", e)
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun watchCallStateLegacy(telephony: TelephonyManager): () -> Unit {
        val listener = object : PhoneStateListener() {
            @Deprecated("Deprecated in Java")
            override fun onCallStateChanged(state: Int, phoneNumber: String?) = onCallState(state)
        }
        telephony.listen(listener, PhoneStateListener.LISTEN_CALL_STATE)
        return { telephony.listen(listener, PhoneStateListener.LISTEN_NONE) }
    }

    /** Also covers calling apps that switch the phone to ringing. Needs no permission. */
    @RequiresApi(Build.VERSION_CODES.S)
    private fun watchAudioMode(): () -> Unit {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val listener = AudioManager.OnModeChangedListener { mode ->
            when (mode) {
                AudioManager.MODE_RINGTONE -> isRinging = true
                AudioManager.MODE_NORMAL -> isRinging = false
            }
            publish()
        }
        audioManager.addOnModeChangedListener(ContextCompat.getMainExecutor(context), listener)
        return { audioManager.removeOnModeChangedListener(listener) }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private class CallStateCallback(private val onState: (Int) -> Unit) :
        TelephonyCallback(), TelephonyCallback.CallStateListener {
        override fun onCallStateChanged(state: Int) = onState(state)
    }

    private companion object {
        const val TAG = "PhoneRingMonitor"
    }
}
