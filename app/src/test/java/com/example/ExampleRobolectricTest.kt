package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.browser.BrowserSessionManager
import com.example.media.MediaPlaybackState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `app name matches YouTube Web`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("YouTube Web", appName)
  }

  @Test
  fun `default home url is YouTube mobile web`() {
    assertEquals("https://m.youtube.com", MediaPlaybackState.DEFAULT_HOME_URL)
  }

  @Test
  fun `normalizeUrlOrSearch handles domains and search queries`() {
    assertEquals(
      "https://youtube.com",
      BrowserSessionManager.normalizeUrlOrSearch("youtube.com"),
    )
    assertEquals(
      "https://music.youtube.com/watch?v=123",
      BrowserSessionManager.normalizeUrlOrSearch("https://music.youtube.com/watch?v=123"),
    )
    val searchUrl = BrowserSessionManager.normalizeUrlOrSearch("lofi beats")
    assertTrue(searchUrl.startsWith("https://m.youtube.com/results?search_query="))
    assertTrue(searchUrl.contains("lofi"))
  }
}
