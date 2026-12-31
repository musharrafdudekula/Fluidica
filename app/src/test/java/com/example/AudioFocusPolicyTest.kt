package com.example

import android.media.AudioManager
import com.example.AudioFocusPolicy.Action
import org.junit.Assert.assertEquals
import org.junit.Test

class AudioFocusPolicyTest {
  private val policy = AudioFocusPolicy()

  @Test
  fun `resumes after a call that interrupted the music`() {
    assertEquals(Action.PAUSE, policy.onFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT, isPlaying = true))
    assertEquals(Action.RESUME, policy.onFocusChange(AudioManager.AUDIOFOCUS_GAIN, isPlaying = false))
    assertEquals(Action.NONE, policy.onFocusChange(AudioManager.AUDIOFOCUS_GAIN, isPlaying = true))
  }

  @Test
  fun `does not start music that was already paused before a call`() {
    assertEquals(Action.NONE, policy.onFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT, isPlaying = false))
    assertEquals(Action.NONE, policy.onFocusChange(AudioManager.AUDIOFOCUS_GAIN, isPlaying = false))
  }

  @Test
  fun `stays paused if the user pauses during a call`() {
    policy.onFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT, isPlaying = true)
    policy.onUserAction()
    assertEquals(Action.NONE, policy.onFocusChange(AudioManager.AUDIOFOCUS_GAIN, isPlaying = false))
  }

  @Test
  fun `stays paused after another app takes over`() {
    policy.onFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT, isPlaying = true)
    assertEquals(Action.NONE, policy.onFocusChange(AudioManager.AUDIOFOCUS_LOSS, isPlaying = false))
    assertEquals(Action.NONE, policy.onFocusChange(AudioManager.AUDIOFOCUS_GAIN, isPlaying = false))
  }

  @Test
  fun `lowers the volume for a navigation prompt and restores it`() {
    assertEquals(Action.DUCK, policy.onFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK, isPlaying = true))
    assertEquals(Action.RESTORE_VOLUME, policy.onFocusChange(AudioManager.AUDIOFOCUS_GAIN, isPlaying = true))
  }

  @Test
  fun `pauses at the first ring on a silent phone and resumes after the call`() {
    assertEquals(Action.PAUSE, policy.onPhoneBusyChange(true, isPlaying = true))
    // Answered: Android now takes the focus as well
    assertEquals(Action.NONE, policy.onFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT, isPlaying = false))
    // Hung up: wait for both signals
    assertEquals(Action.NONE, policy.onPhoneBusyChange(false, isPlaying = false))
    assertEquals(Action.RESUME, policy.onFocusChange(AudioManager.AUDIOFOCUS_GAIN, isPlaying = false))
  }

  @Test
  fun `resumes when a silent call is declined`() {
    policy.onPhoneBusyChange(true, isPlaying = true)
    assertEquals(Action.RESUME, policy.onPhoneBusyChange(false, isPlaying = false))
  }

  @Test
  fun `waits for the call to end if focus comes back first`() {
    policy.onFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT, isPlaying = true)
    policy.onPhoneBusyChange(true, isPlaying = false)
    assertEquals(Action.NONE, policy.onFocusChange(AudioManager.AUDIOFOCUS_GAIN, isPlaying = false))
    assertEquals(Action.RESUME, policy.onPhoneBusyChange(false, isPlaying = false))
  }
}
