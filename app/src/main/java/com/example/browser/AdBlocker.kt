package com.example.browser

import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream

object AdBlocker {

  private val blockedHostSuffixes =
    listOf(
      "doubleclick.net",
      "googlesyndication.com",
      "googleadservices.com",
      "adservice.google.com",
      "imasdk.googleapis.com",
      "2mdn.net",
      "ads.youtube.com",
      "adnxs.com",
      "adsrvr.org",
      "taboola.com",
      "outbrain.com",
      "amazon-adsystem.com",
      "criteo.com",
      "pubmatic.com",
      "rubiconproject.com",
      "openx.net",
      "moatads.com",
      "scorecardresearch.com",
      "quantserve.com",
      "chartbeat.com",
      "adsafeprotected.com",
      "casalemedia.com",
      "advertising.com",
      "fundingchoicesmessages.google.com",
    )

  private val youtubeAdPathFragments =
    listOf(
      "/api/stats/ads",
      "/pagead/",
      "/ptracking",
      "/get_midroll_",
      "/pcs/activeview",
      "/youtubei/v1/log_event",
      "/youtubei/v1/player/ad_break",
    )

  fun shouldBlock(request: WebResourceRequest): Boolean {
    val uri = request.url ?: return false
    val scheme = uri.scheme?.lowercase() ?: return false
    if (scheme != "http" && scheme != "https") return false

    val host = uri.host?.lowercase() ?: return false
    val path = uri.path?.lowercase() ?: ""
    val fullUrl = uri.toString().lowercase()

    for (suffix in blockedHostSuffixes) {
      if (host == suffix || host.endsWith(".$suffix")) {
        return true
      }
    }

    if (host.endsWith("youtube.com") || host.endsWith("youtube-nocookie.com")) {
      for (fragment in youtubeAdPathFragments) {
        if (path.contains(fragment)) {
          return true
        }
      }
      if (path == "/api/stats/qoe" && fullUrl.contains("adformat=")) {
        return true
      }
    }

    return false
  }

  fun responseForBlocked(request: WebResourceRequest): WebResourceResponse {
    val path = request.url?.path?.lowercase() ?: ""
    if (path.contains("/youtubei/v1/player/ad_break") || path.contains("/get_midroll_")) {
      return WebResourceResponse(
        "application/json",
        "utf-8",
        200,
        "OK",
        mapOf("Access-Control-Allow-Origin" to "*"),
        ByteArrayInputStream("{}".toByteArray(Charsets.UTF_8)),
      )
    }
    return emptyResponse()
  }

  fun emptyResponse(): WebResourceResponse {
    return WebResourceResponse(
      "text/plain",
      "utf-8",
      200,
      "OK",
      mapOf("Access-Control-Allow-Origin" to "*"),
      ByteArrayInputStream(ByteArray(0)),
    )
  }

  fun extractYouTubeVideoId(urlStr: String?): String? {
    if (urlStr.isNullOrBlank()) return null
    return try {
      val uri = Uri.parse(urlStr)
      val host = uri.host?.lowercase() ?: return null
      if (!host.contains("youtube.com") && !host.contains("youtu.be")) return null
      if (host == "youtu.be") {
        return uri.lastPathSegment?.takeIf { it.length >= 6 }
      }
      uri.getQueryParameter("v")?.takeIf { it.length >= 6 }
        ?: run {
          val segments = uri.pathSegments
          if (segments.size >= 2 && (segments[0] == "shorts" || segments[0] == "live")) {
            segments[1].takeIf { it.length >= 6 }
          } else {
            null
          }
        }
    } catch (_: Exception) {
      null
    }
  }
}
