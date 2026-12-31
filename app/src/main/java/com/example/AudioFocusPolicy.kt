package com.example

import android.media.AudioManager

/** Decides what the player should do when another app needs the sound or the phone rings. */
class AudioFocusPolicy {

    enum class Action { NONE, PAUSE, RESUME, DUCK, RESTORE_VOLUME }

    // True while music is paused for something that will end, such as a call
    private var isInterrupted = false
    private var isFocusAway = false
    private var isPhoneBusy = false
    private var isDucked = false

    fun onFocusChange(focusChange: Int, isPlaying: Boolean): Action = when (focusChange) {
        AudioManager.AUDIOFOCUS_GAIN -> {
            isFocusAway = false
            when {
                isInterrupted -> resumeIfClear()
                isDucked -> {
                    isDucked = false
                    Action.RESTORE_VOLUME
                }
                else -> Action.NONE
            }
        }

        // A call or voice assistant: carry on afterwards, but only if music was playing.
        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
            isFocusAway = true
            interrupt(isPlaying)
        }

        // Navigation prompts and notification sounds.
        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> if (isPlaying) {
            isDucked = true
            Action.DUCK
        } else {
            Action.NONE
        }

        // Another app started playing. Stay paused until the user presses play.
        AudioManager.AUDIOFOCUS_LOSS -> {
            isInterrupted = false
            isDucked = false
            if (isPlaying) Action.PAUSE else Action.NONE
        }

        else -> Action.NONE
    }

    /** [isBusy] is true from the first ring until the call ends or is declined. */
    fun onPhoneBusyChange(isBusy: Boolean, isPlaying: Boolean): Action {
        if (isBusy == isPhoneBusy) return Action.NONE
        isPhoneBusy = isBusy
        return if (isBusy) interrupt(isPlaying) else resumeIfClear()
    }

    /** Call when the user plays or pauses, so a call ending never overrides their choice. */
    fun onUserAction() {
        isInterrupted = false
    }

    fun onFocusGranted() {
        isFocusAway = false
    }

    private fun interrupt(isPlaying: Boolean): Action {
        if (!isPlaying) return Action.NONE
        isInterrupted = true
        return Action.PAUSE
    }

    /** A ringing phone can be noticed twice, so wait until both the call and the other sound are over. */
    private fun resumeIfClear(): Action {
        if (!isInterrupted || isFocusAway || isPhoneBusy) return Action.NONE
        isInterrupted = false
        isDucked = false
        return Action.RESUME
    }
}
