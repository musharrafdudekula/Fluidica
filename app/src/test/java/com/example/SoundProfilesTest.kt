package com.example

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SoundProfilesTest {
  private val look = ProfileLook(followsPhone = true, isDark = false, preset = "Fluidica Teal")
  private val start = SoundProfiles.starting(SoundChoices(), isWeightedShuffle = true, look = look)
  private val linked = start.link("car", "My Car", emptySet()).link("earbuds", "Buds", emptySet())
  private val none = emptySet<String>()

  @Test
  fun carConnects_thenLeaves_goesBackToTheEarlierProfile() {
    val driving = linked.switchTo("sleep").onDevicesChanged(none, setOf("My Car"))
    assertEquals("car", driving.activeId)
    assertEquals("sleep", driving.onDevicesChanged(setOf("My Car"), none).activeId)
  }

  @Test
  fun unknownDevice_changesNothing() {
    assertEquals(linked, linked.onDevicesChanged(none, setOf("Kitchen")))
  }

  @Test
  fun profilePickedByHand_staysWhenTheDeviceLeaves() {
    val picked = linked.onDevicesChanged(none, setOf("My Car")).switchTo("sleep")
    assertEquals("sleep", picked.onDevicesChanged(setOf("My Car"), none).activeId)
  }

  @Test
  fun secondDevice_takesOver_andTheFirstTakesItBack() {
    val both = setOf("My Car", "Buds")
    val buds = linked.onDevicesChanged(none, setOf("My Car")).onDevicesChanged(setOf("My Car"), both)
    assertEquals("earbuds", buds.activeId)
    val car = buds.onDevicesChanged(both, setOf("My Car"))
    assertEquals("car", car.activeId)
    assertEquals(SoundProfiles.NORMAL, car.onDevicesChanged(setOf("My Car"), none).activeId)
  }

  @Test
  fun appReopenedAfterTheCarLeft_goesBack() {
    val reopened = SoundProfiles.fromJson(linked.onDevicesChanged(none, setOf("My Car")).toJson())!!
    assertEquals("car", reopened.onDevicesChanged(none, setOf("My Car")).activeId)
    assertEquals(SoundProfiles.NORMAL, reopened.onDevicesChanged(none, none).activeId)
  }

  @Test
  fun aDevice_belongsToOneProfile_andTurnsItOnWhenConnected() {
    val moved = linked.link("sleep", "Buds", setOf("Buds"))
    assertEquals(emptyList<String>(), moved.find("earbuds")!!.devices)
    assertEquals("sleep", moved.activeId)
    assertEquals(SoundProfiles.NORMAL, moved.onDevicesChanged(setOf("Buds"), none).activeId)
  }

  @Test
  fun deletingTheProfileInUse_goesBackToNormal() {
    val deleted = linked.switchTo("car").delete("car")
    assertEquals(SoundProfiles.NORMAL, deleted.activeId)
    assertNull(deleted.find("car"))
    assertEquals(start, start.delete(SoundProfiles.NORMAL))
  }

  @Test
  fun theme_followsNormalUntilTheProfileHasItsOwn() {
    assertEquals(look, start.lookOf(start.find("car")!!))
    assertEquals(true, start.lookOf(start.find("sleep")!!)!!.isDark)
  }

  @Test
  fun profiles_surviveSaving_andDamagedOnesAreDropped() {
    val driving = linked.onDevicesChanged(none, setOf("My Car"))
    assertEquals(driving, SoundProfiles.fromJson(driving.toJson()))
    assertNull(SoundProfiles.fromJson("{}"))
    assertNull(SoundProfiles.fromJson("not json"))
  }
}
