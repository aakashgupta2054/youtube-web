package com.example.media

data class MediaPlaybackState(
  val title: String = "YouTube Premium",
  val artist: String = "YouTube Premium",
  val artworkUrl: String = "",
  val isPlaying: Boolean = false,
  val hasVideo: Boolean = false,
  val currentPositionMs: Long = 0L,
  val durationMs: Long = 0L,
  val currentUrl: String = DEFAULT_HOME_URL,
  val pageTitle: String = "YouTube",
  val isLoading: Boolean = true,
  val loadProgress: Int = 0,
  val canGoBack: Boolean = false,
  val canGoForward: Boolean = false,
  val isFullscreen: Boolean = false,
  val keepScreenOn: Boolean = false,
  val adBlockEnabled: Boolean = true,
  val adBlockStatusMessage: String? = null,
  val adBlockCenterXFraction: Float = 0.5f,
  val adBlockCenterYFraction: Float = 0.25f,
  val botCheckNoticeVisible: Boolean = false,
) {
  companion object {
    const val DEFAULT_HOME_URL = "https://m.youtube.com"
    const val YOUTUBE_MUSIC_URL = "https://music.youtube.com"
    const val GOOGLE_SIGN_IN_URL =
      "https://accounts.google.com/ServiceLogin?service=youtube&continue=https%3A%2F%2Fm.youtube.com%2F"
  }
}
