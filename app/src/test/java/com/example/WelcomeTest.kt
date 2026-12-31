package com.example

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WelcomeTest {
  private val current = ReleaseNotes.all.first().versionCode

  @Test
  fun `a new install shows the tour`() {
    assertEquals(WelcomeScreen.FIRST_RUN, WelcomeStore.screenAtLaunch(lastSeenVersion = 0, currentVersion = current))
  }

  @Test
  fun `an update shows what is new`() {
    assertEquals(WelcomeScreen.WHATS_NEW, WelcomeStore.screenAtLaunch(lastSeenVersion = current - 1, currentVersion = current))
  }

  @Test
  fun `opening the same version again shows nothing`() {
    assertEquals(WelcomeScreen.NONE, WelcomeStore.screenAtLaunch(lastSeenVersion = current, currentVersion = current))
  }

  @Test
  fun `this version has release notes at the top`() {
    val latest = ReleaseNotes.all.first()
    assertEquals(BuildConfig.VERSION_CODE, latest.versionCode)
    assertEquals(BuildConfig.VERSION_NAME, latest.versionName)
    assertTrue(latest.changes.isNotEmpty())
  }
}
