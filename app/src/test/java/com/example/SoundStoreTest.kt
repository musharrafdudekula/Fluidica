package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SoundStoreTest {
  private val context = ApplicationProvider.getApplicationContext<Context>()
  private val prefs = context.getSharedPreferences("music_settings", Context.MODE_PRIVATE)

  @Before
  fun startEmpty() {
    prefs.edit().clear().commit()
  }

  @Test
  fun newInstall_usesTheDefaults() {
    assertEquals(SoundChoices(), SoundStore(context).load())
  }

  @Test
  fun choices_comeBackAfterARestart() {
    val choices = SoundChoices(
      isCrossfadeOn = true, crossfadeSeconds = 8, isVolumeNormalized = false,
      isEqualizerOn = false, preset = "My preset", bands = listOf(-3, 0, 12, 4, -15)
    )
    SoundStore(context).save(choices)
    assertEquals(choices, SoundStore(context).load())
  }

  @Test
  fun damagedBands_goBackToFlat() {
    SoundStore(context).save(SoundChoices(isCrossfadeOn = true, preset = "Rock", bands = listOf(5, 3, -5, 2, 6)))
    prefs.edit().putString("equalizer_bands", "5,3,x").commit()
    assertEquals(SoundChoices(isCrossfadeOn = true), SoundStore(context).load())
  }
}
