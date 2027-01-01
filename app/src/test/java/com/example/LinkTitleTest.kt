package com.example

import org.junit.Assert.assertEquals
import org.junit.Test

class LinkTitleTest {
  @Test
  fun title_comesFromTheFileName() {
    assertEquals("SoundHelix Song 1", titleFromLink("https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3"))
    assertEquals("My song", titleFromLink("https://a.com/music/My%20song.mp3?token=a/b.c#part"))
    assertEquals("Artist Title", titleFromLink("https://a.com/Artist_-_Title.flac"))
    assertEquals("C++ blues", titleFromLink("https://a.com/C++%20blues.ogg"))
  }

  @Test
  fun oddLinks_stillGetAName() {
    assertEquals("100% love", titleFromLink("https://a.com/100%_love.mp3"))
    assertEquals("episode", titleFromLink("https://a.com/shows/episode/"))
    assertEquals("Imported Track", titleFromLink("https://a.com"))
    assertEquals("Imported Track", titleFromLink("https://a.com/?id=4"))
  }
}
