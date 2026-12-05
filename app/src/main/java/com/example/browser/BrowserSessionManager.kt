package com.example.browser

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.MutableContextWrapper
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.core.content.ContextCompat
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.example.data.BrowserPreferences
import com.example.media.MediaPlaybackState
import com.example.service.MediaPlaybackService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class JsDialogRequest(
  val title: String,
  val message: String,
  val isConfirm: Boolean = false,
  val isPrompt: Boolean = false,
  val defaultValue: String = "",
  val jsResult: JsResult? = null,
  val jsPromptResult: JsPromptResult? = null,
)

class BrowserSessionManager private constructor(context: Context) {
  private val appContext = context.applicationContext
  private val mainHandler = Handler(Looper.getMainLooper())
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val preferences = BrowserPreferences(appContext)
  private val contextWrapper = MutableContextWrapper(appContext)

  private val _state = MutableStateFlow(MediaPlaybackState())
  val state: StateFlow<MediaPlaybackState> = _state.asStateFlow()

  private val _customFullscreenView = MutableStateFlow<View?>(null)
  val customFullscreenView: StateFlow<View?> = _customFullscreenView.asStateFlow()
  private var customViewCallback: WebChromeClient.CustomViewCallback? = null

  private val _jsDialog = MutableStateFlow<JsDialogRequest?>(null)
  val jsDialog: StateFlow<JsDialogRequest?> = _jsDialog.asStateFlow()

  private var mobileChromeUserAgent: String = ""
  private var hasLoadedInitialUrl = false
  private var lastRecoveredBotVideoId: String = ""
  private var rendererRecoveryCount = 0
  private var attachedContainer: FrameLayout? = null
  private var currentWebView: BackgroundWebView? = null

  private fun getOrCreateWebView(forceSoftwareLayer: Boolean = false): BackgroundWebView {
    val existing = currentWebView
    if (existing != null && !existing.isDestroyed) {
      return existing
    }
    return createWebView(forceSoftwareLayer).also { currentWebView = it }
  }

  init {
    scope.launch {
      preferences.settingsFlow.collect { settings ->
        _state.update {
          it.copy(
            backgroundPlayEnabled = settings.backgroundPlayEnabled,
            desktopMode = settings.desktopMode,
            keepScreenOn = settings.keepScreenOn,
            adBlockEnabled = settings.adBlockEnabled,
          )
        }
        applyBackgroundPlaySetting(settings.backgroundPlayEnabled)
        applyAdBlockSetting(settings.adBlockEnabled)
        applyDesktopModeSetting(settings.desktopMode)
      }
    }
  }

  @SuppressLint("SetJavaScriptEnabled")
  @Suppress("DEPRECATION")
  private fun createWebView(forceSoftwareLayer: Boolean = false): BackgroundWebView {
    val wv = BackgroundWebView(contextWrapper)
    wv.allowBackgroundPlayback = _state.value.backgroundPlayEnabled
    if (forceSoftwareLayer || isEmulatorEnvironment()) {
      wv.setLayerType(View.LAYER_TYPE_SOFTWARE, null)
    }

    val cookieManager = CookieManager.getInstance()
    cookieManager.setAcceptCookie(true)
    cookieManager.setAcceptThirdPartyCookies(wv, true)

    val chromeVersion =
      try {
        WebViewCompat.getCurrentWebViewPackage(appContext)
          ?.versionName
          ?.takeIf { it.isNotBlank() } ?: "131.0.0.0"
      } catch (_: Exception) {
        "131.0.0.0"
      }

    mobileChromeUserAgent =
      "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$chromeVersion Mobile Safari/537.36"

    wv.settings.apply {
      javaScriptEnabled = true
      domStorageEnabled = true
      databaseEnabled = true
      mediaPlaybackRequiresUserGesture = false
      useWideViewPort = true
      loadWithOverviewMode = true
      builtInZoomControls = true
      displayZoomControls = false
      setSupportZoom(true)
      allowContentAccess = true
      mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
      userAgentString = if (_state.value.desktopMode) DESKTOP_USER_AGENT else mobileChromeUserAgent
    }

    if (WebViewFeature.isFeatureSupported(WebViewFeature.REQUESTED_WITH_HEADER_ALLOW_LIST)) {
      WebSettingsCompat.setRequestedWithHeaderOriginAllowList(wv.settings, emptySet())
    }

    if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
      WebViewCompat.addDocumentStartJavaScript(
        wv,
        YouTubeBridgeScript.buildInitScript(
          backgroundEnabled = _state.value.backgroundPlayEnabled,
          adBlockEnabled = _state.value.adBlockEnabled,
        ),
        setOf("*"),
      )
    }

    wv.addJavascriptInterface(AndroidMediaBridge(), "AndroidMediaBridge")

    wv.webViewClient =
      object : WebViewClient() {
        override fun shouldInterceptRequest(
          view: WebView,
          request: WebResourceRequest,
        ): WebResourceResponse? {
          if (_state.value.adBlockEnabled && AdBlocker.shouldBlock(request)) {
            return AdBlocker.emptyResponse()
          }
          return super.shouldInterceptRequest(view, request)
        }

        override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
          super.onPageStarted(view, url, favicon)
          _state.update {
            it.copy(
              currentUrl = url ?: it.currentUrl,
              isLoading = true,
              canGoBack = view.canGoBack(),
              canGoForward = view.canGoForward(),
              botCheckNoticeVisible = false,
            )
          }
          injectBridgeScript(view)
        }

        override fun onPageFinished(view: WebView, url: String?) {
          super.onPageFinished(view, url)
          _state.update {
            it.copy(
              currentUrl = url ?: it.currentUrl,
              pageTitle = view.title?.takeIf { t -> t.isNotBlank() } ?: it.pageTitle,
              isLoading = false,
              loadProgress = 100,
              canGoBack = view.canGoBack(),
              canGoForward = view.canGoForward(),
            )
          }
          injectBridgeScript(view)
          try {
            CookieManager.getInstance().flush()
          } catch (_: Exception) {}
        }

        override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
          super.doUpdateVisitedHistory(view, url, isReload)
          _state.update {
            it.copy(
              currentUrl = url ?: it.currentUrl,
              canGoBack = view.canGoBack(),
              canGoForward = view.canGoForward(),
            )
          }
          injectBridgeScript(view)
        }

        override fun onRenderProcessGone(
          view: WebView,
          detail: RenderProcessGoneDetail,
        ): Boolean {
          val resumeUrl = _state.value.currentUrl.ifBlank { MediaPlaybackState.DEFAULT_HOME_URL }
          mainHandler.post {
            (view.parent as? ViewGroup)?.removeView(view)
            try {
              view.destroy()
            } catch (_: Exception) {}
            if (currentWebView === view) {
              currentWebView = null
            }
            if (rendererRecoveryCount < MAX_RENDERER_RECOVERIES) {
              rendererRecoveryCount++
              val fresh = getOrCreateWebView(forceSoftwareLayer = true)
              attachedContainer?.let { container ->
                (fresh.parent as? ViewGroup)?.removeView(fresh)
                container.addView(
                  fresh,
                  FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                  ),
                )
              }
              fresh.loadUrl(resumeUrl)
            }
          }
          return true
        }

        override fun shouldOverrideUrlLoading(
          view: WebView,
          request: WebResourceRequest,
        ): Boolean {
          val uri = request.url ?: return false
          val scheme = uri.scheme?.lowercase() ?: return false
          if (scheme == "http" || scheme == "https" || scheme == "about") {
            return false
          }
          if (scheme == "intent") {
            try {
              val intent = Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME)
              val fallbackUrl = intent.getStringExtra("browser_fallback_url")
              if (!fallbackUrl.isNullOrBlank()) {
                view.loadUrl(fallbackUrl)
              }
            } catch (_: Exception) {}
            return true
          }
          return try {
            val externalIntent =
              Intent(Intent.ACTION_VIEW, uri).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            appContext.startActivity(externalIntent)
            true
          } catch (_: Exception) {
            true
          }
        }
      }

    wv.webChromeClient =
      object : WebChromeClient() {
        override fun onProgressChanged(view: WebView, newProgress: Int) {
          super.onProgressChanged(view, newProgress)
          _state.update {
            it.copy(
              loadProgress = newProgress,
              isLoading = newProgress < 100,
              canGoBack = view.canGoBack(),
              canGoForward = view.canGoForward(),
            )
          }
        }

        override fun onReceivedTitle(view: WebView, title: String?) {
          super.onReceivedTitle(view, title)
          if (!title.isNullOrBlank()) {
            _state.update { it.copy(pageTitle = title) }
          }
        }

        override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
          if (view == null) {
            callback?.onCustomViewHidden()
            return
          }
          customViewCallback?.onCustomViewHidden()
          customViewCallback = callback
          _customFullscreenView.value = view
          _state.update { it.copy(isFullscreen = true) }
        }

        override fun onHideCustomView() {
          customViewCallback?.onCustomViewHidden()
          customViewCallback = null
          _customFullscreenView.value = null
          _state.update { it.copy(isFullscreen = false) }
        }

        override fun onJsAlert(
          view: WebView?,
          url: String?,
          message: String?,
          result: JsResult?,
        ): Boolean {
          _jsDialog.value =
            JsDialogRequest(
              title = "Page Notice",
              message = message ?: "",
              jsResult = result,
            )
          return true
        }

        override fun onJsConfirm(
          view: WebView?,
          url: String?,
          message: String?,
          result: JsResult?,
        ): Boolean {
          _jsDialog.value =
            JsDialogRequest(
              title = "Confirm",
              message = message ?: "",
              isConfirm = true,
              jsResult = result,
            )
          return true
        }

        override fun onJsPrompt(
          view: WebView?,
          url: String?,
          message: String?,
          defaultValue: String?,
          result: JsPromptResult?,
        ): Boolean {
          _jsDialog.value =
            JsDialogRequest(
              title = "Input",
              message = message ?: "",
              isPrompt = true,
              defaultValue = defaultValue ?: "",
              jsPromptResult = result,
            )
          return true
        }
      }

    return wv
  }

  private fun injectBridgeScript(view: WebView) {
    if ((view as? BackgroundWebView)?.isDestroyed == true) return
    val bgEnabled = _state.value.backgroundPlayEnabled
    val adBlockEnabled = _state.value.adBlockEnabled
    val script = YouTubeBridgeScript.buildInitScript(bgEnabled, adBlockEnabled)
    view.evaluateJavascript(script, null)
    view.evaluateJavascript(
      "window.__tubeWaveSetBgEnabled && window.__tubeWaveSetBgEnabled($bgEnabled);" +
        "window.__tubeWaveSetAdBlockEnabled && window.__tubeWaveSetAdBlockEnabled($adBlockEnabled);",
      null,
    )
  }

  fun attachToHost(container: FrameLayout, activityContext: Context) {
    attachedContainer = container
    contextWrapper.baseContext = activityContext
    val wv = getOrCreateWebView()
    (wv.parent as? ViewGroup)?.removeView(wv)
    container.addView(
      wv,
      FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT,
      ),
    )
    if (!hasLoadedInitialUrl) {
      hasLoadedInitialUrl = true
      wv.loadUrl(MediaPlaybackState.DEFAULT_HOME_URL)
    }
    if (_state.value.backgroundPlayEnabled) {
      ensureServiceStarted()
    }
  }

  fun detachFromHost(container: FrameLayout) {
    if (attachedContainer === container) {
      attachedContainer = null
    }
    val wv = currentWebView
    if (wv != null && wv.parent === container) {
      container.removeView(wv)
    }
    contextWrapper.baseContext = appContext
  }

  fun ensureServiceStarted() {
    val intent =
      Intent(appContext, MediaPlaybackService::class.java).apply {
        action = MediaPlaybackService.ACTION_START
      }
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        ContextCompat.startForegroundService(appContext, intent)
      } else {
        appContext.startService(intent)
      }
    } catch (_: Exception) {
      // Foreground start might be restricted if called while fully backgrounded; ignored safely.
    }
  }

  fun loadInput(rawInput: String) {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) return
    val url = normalizeUrlOrSearch(trimmed)
    mainHandler.post { getOrCreateWebView().loadUrl(url) }
  }

  fun loadUrl(url: String) {
    mainHandler.post { getOrCreateWebView().loadUrl(url) }
  }

  fun goHome() {
    lastRecoveredBotVideoId = ""
    _state.update { it.copy(botCheckNoticeVisible = false) }
    loadUrl(MediaPlaybackState.DEFAULT_HOME_URL)
  }

  fun openGoogleSignIn() {
    _state.update { it.copy(botCheckNoticeVisible = false) }
    loadUrl(MediaPlaybackState.GOOGLE_SIGN_IN_URL)
  }

  fun dismissBotCheckNotice() {
    _state.update { it.copy(botCheckNoticeVisible = false) }
  }

  fun goBack() {
    mainHandler.post {
      val wv = currentWebView ?: return@post
      if (!wv.isDestroyed && wv.canGoBack()) {
        wv.goBack()
      }
    }
  }

  fun goForward() {
    mainHandler.post {
      val wv = currentWebView ?: return@post
      if (!wv.isDestroyed && wv.canGoForward()) {
        wv.goForward()
      }
    }
  }

  fun reload() {
    lastRecoveredBotVideoId = ""
    mainHandler.post {
      val wv = currentWebView ?: return@post
      if (!wv.isDestroyed) wv.reload()
    }
  }

  fun stopLoading() {
    mainHandler.post {
      val wv = currentWebView ?: return@post
      if (!wv.isDestroyed) wv.stopLoading()
    }
  }

  fun exitFullscreen() {
    mainHandler.post {
      customViewCallback?.onCustomViewHidden()
      customViewCallback = null
      _customFullscreenView.value = null
      _state.update { it.copy(isFullscreen = false) }
    }
  }

  fun play() {
    mainHandler.post {
      val wv = currentWebView ?: return@post
      if (!wv.isDestroyed) {
        wv.evaluateJavascript("window.__tubeWavePlay && window.__tubeWavePlay();", null)
      }
    }
  }

  fun pause() {
    mainHandler.post {
      val wv = currentWebView ?: return@post
      if (!wv.isDestroyed) {
        wv.evaluateJavascript("window.__tubeWavePause && window.__tubeWavePause();", null)
      }
    }
  }

  fun togglePlayPause() {
    mainHandler.post {
      val wv = currentWebView ?: return@post
      if (!wv.isDestroyed) {
        wv.evaluateJavascript(
          "window.__tubeWaveTogglePlayPause && window.__tubeWaveTogglePlayPause();",
          null,
        )
      }
    }
  }

  fun next() {
    mainHandler.post {
      val wv = currentWebView ?: return@post
      if (wv.isDestroyed) return@post
      wv.evaluateJavascript("window.__tubeWaveNext && window.__tubeWaveNext();") { result ->
        val cleaned = result?.trim('"') ?: "none"
        if (cleaned == "none" && !wv.isDestroyed && wv.canGoForward()) {
          wv.goForward()
        }
      }
    }
  }

  fun previous() {
    mainHandler.post {
      val wv = currentWebView ?: return@post
      if (wv.isDestroyed) return@post
      wv.evaluateJavascript("window.__tubeWavePrevious && window.__tubeWavePrevious();") { result ->
        val cleaned = result?.trim('"') ?: "fallback_back"
        if (cleaned == "fallback_back" && !wv.isDestroyed) {
          if (wv.canGoBack()) {
            wv.goBack()
          } else {
            wv.evaluateJavascript("window.__tubeWaveSeekTo && window.__tubeWaveSeekTo(0);", null)
          }
        }
      }
    }
  }

  fun seekTo(positionMs: Long) {
    mainHandler.post {
      val wv = currentWebView ?: return@post
      if (!wv.isDestroyed) {
        wv.evaluateJavascript("window.__tubeWaveSeekTo && window.__tubeWaveSeekTo($positionMs);", null)
      }
    }
  }

  fun setBackgroundPlayEnabled(enabled: Boolean) {
    scope.launch { preferences.setBackgroundPlayEnabled(enabled) }
    applyBackgroundPlaySetting(enabled)
    if (enabled) {
      ensureServiceStarted()
    } else {
      val stopIntent =
        Intent(appContext, MediaPlaybackService::class.java).apply {
          action = MediaPlaybackService.ACTION_STOP
        }
      appContext.startService(stopIntent)
    }
  }

  private fun applyBackgroundPlaySetting(enabled: Boolean) {
    mainHandler.post {
      val wv = currentWebView ?: return@post
      if (!wv.isDestroyed) {
        wv.allowBackgroundPlayback = enabled
        wv.evaluateJavascript(
          "window.__tubeWaveSetBgEnabled && window.__tubeWaveSetBgEnabled($enabled);",
          null,
        )
      }
    }
  }

  fun setAdBlockEnabled(enabled: Boolean) {
    scope.launch { preferences.setAdBlockEnabled(enabled) }
    applyAdBlockSetting(enabled)
    mainHandler.post {
      val wv = currentWebView ?: return@post
      if (hasLoadedInitialUrl && !wv.isDestroyed) {
        wv.reload()
      }
    }
  }

  private fun applyAdBlockSetting(enabled: Boolean) {
    mainHandler.post {
      val wv = currentWebView ?: return@post
      if (!wv.isDestroyed) {
        wv.evaluateJavascript(
          "window.__tubeWaveSetAdBlockEnabled && window.__tubeWaveSetAdBlockEnabled($enabled);",
          null,
        )
      }
    }
  }

  fun setDesktopMode(enabled: Boolean) {
    scope.launch { preferences.setDesktopMode(enabled) }
    applyDesktopModeSetting(enabled, reloadAfter = true)
  }

  private fun applyDesktopModeSetting(enabled: Boolean, reloadAfter: Boolean = false) {
    mainHandler.post {
      val wv = currentWebView ?: return@post
      if (wv.isDestroyed) return@post
      val targetUa = if (enabled) DESKTOP_USER_AGENT else mobileChromeUserAgent
      if (targetUa.isNotBlank() && wv.settings.userAgentString != targetUa) {
        wv.settings.userAgentString = targetUa
        wv.settings.useWideViewPort = true
        wv.settings.loadWithOverviewMode = true
        if (reloadAfter && hasLoadedInitialUrl) {
          val current = wv.url ?: MediaPlaybackState.DEFAULT_HOME_URL
          val adjusted =
            if (enabled && current.contains("://m.youtube.com")) {
              current.replace("://m.youtube.com", "://www.youtube.com")
            } else if (!enabled && current.contains("://www.youtube.com")) {
              current.replace("://www.youtube.com", "://m.youtube.com")
            } else {
              current
            }
          wv.loadUrl(adjusted)
        }
      }
    }
  }

  fun setKeepScreenOn(enabled: Boolean) {
    scope.launch { preferences.setKeepScreenOn(enabled) }
  }

  fun dismissJsDialog(confirmed: Boolean, promptInput: String = "") {
    val dialog = _jsDialog.value ?: return
    if (dialog.isPrompt) {
      if (confirmed) dialog.jsPromptResult?.confirm(promptInput) else dialog.jsPromptResult?.cancel()
    } else {
      if (confirmed) dialog.jsResult?.confirm() else dialog.jsResult?.cancel()
    }
    _jsDialog.value = null
  }

  private inner class AndroidMediaBridge {
    @JavascriptInterface
    fun onMediaStateChanged(
      isPlaying: Boolean,
      hasMedia: Boolean,
      title: String?,
      artist: String?,
      artworkUrl: String?,
      positionMs: Long,
      durationMs: Long,
      url: String?,
    ) {
      mainHandler.post {
        val wv = currentWebView
        val currentState = _state.value
        val wasPlaying = currentState.isPlaying
        _state.update {
          it.copy(
            isPlaying = isPlaying,
            hasVideo = hasMedia,
            title = title?.takeIf { t -> t.isNotBlank() } ?: it.title,
            artist = artist?.takeIf { a -> a.isNotBlank() } ?: it.artist,
            artworkUrl = artworkUrl ?: it.artworkUrl,
            currentPositionMs = positionMs.coerceAtLeast(0L),
            durationMs = durationMs.coerceAtLeast(0L),
            currentUrl = url?.takeIf { u -> u.isNotBlank() } ?: it.currentUrl,
            canGoBack = wv?.takeIf { !it.isDestroyed }?.canGoBack() ?: false,
            canGoForward = wv?.takeIf { !it.isDestroyed }?.canGoForward() ?: false,
          )
        }
        if (isPlaying && !wasPlaying && _state.value.backgroundPlayEnabled) {
          ensureServiceStarted()
        }
      }
    }

    @JavascriptInterface
    fun onBotCheckDetected(videoId: String?) {
      val cleanId = videoId?.trim() ?: return
      if (cleanId.length < 6) return
      mainHandler.post {
        val wv = currentWebView ?: return@post
        if (wv.isDestroyed) return@post
        val currentUrl = wv.url ?: ""
        if (currentUrl.contains("youtube-nocookie.com/embed/") || lastRecoveredBotVideoId == cleanId) {
          _state.update { it.copy(botCheckNoticeVisible = true) }
          return@post
        }
        lastRecoveredBotVideoId = cleanId
        val embedUrl =
          "https://www.youtube-nocookie.com/embed/$cleanId?autoplay=1&playsinline=1&rel=0"
        wv.loadUrl(
          embedUrl,
          mapOf("Referer" to "https://www.youtube.com/"),
        )
      }
    }
  }

  companion object {
    private const val MAX_RENDERER_RECOVERIES = 3
    private const val DESKTOP_USER_AGENT =
      "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private fun isEmulatorEnvironment(): Boolean {
      val fingerprint = Build.FINGERPRINT.lowercase()
      val hardware = Build.HARDWARE.lowercase()
      val product = Build.PRODUCT.lowercase()
      val model = Build.MODEL.lowercase()
      return fingerprint.contains("generic") ||
        fingerprint.contains("emulator") ||
        hardware.contains("ranchu") ||
        hardware.contains("goldfish") ||
        hardware.contains("cutf") ||
        product.contains("sdk") ||
        product.contains("emulator") ||
        model.contains("emulator") ||
        model.contains("android sdk")
    }

    @Volatile private var instance: BrowserSessionManager? = null

    fun getInstance(context: Context): BrowserSessionManager {
      return instance
        ?: synchronized(this) {
          instance ?: BrowserSessionManager(context).also { instance = it }
        }
    }

    fun normalizeUrlOrSearch(input: String): String {
      val trimmed = input.trim()
      if (
        trimmed.startsWith("http://", ignoreCase = true) ||
          trimmed.startsWith("https://", ignoreCase = true)
      ) {
        return trimmed
      }
      val looksLikeDomain =
        !trimmed.contains(' ') &&
          trimmed.contains('.') &&
          !trimmed.startsWith('.') &&
          !trimmed.endsWith('.')
      return if (looksLikeDomain) {
        "https://$trimmed"
      } else {
        val encoded = Uri.encode(trimmed)
        "https://m.youtube.com/results?search_query=$encoded"
      }
    }
  }
}
