package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.media.app.NotificationCompat.MediaStyle
import androidx.media.session.MediaButtonReceiver
import com.example.MainActivity
import com.example.R
import com.example.browser.BrowserSessionManager
import com.example.media.MediaPlaybackState
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MediaPlaybackService : Service() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private lateinit var browserManager: BrowserSessionManager
  private lateinit var mediaSession: MediaSessionCompat
  private lateinit var audioManager: AudioManager
  private lateinit var notificationManager: NotificationManager

  private var wakeLock: PowerManager.WakeLock? = null
  private var audioFocusRequest: AudioFocusRequest? = null
  private var hasAudioFocus = false
  private var pausedByAudioFocusLoss = false

  private var lastArtworkUrl: String = ""
  private var cachedArtworkBitmap: Bitmap? = null
  private var artworkJob: Job? = null
  private var isForegroundActive = false

  private val audioFocusListener =
    AudioManager.OnAudioFocusChangeListener { focusChange ->
      when (focusChange) {
        AudioManager.AUDIOFOCUS_LOSS -> {
          hasAudioFocus = false
          pausedByAudioFocusLoss = false
          browserManager.pause()
        }
        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
          if (browserManager.state.value.isPlaying) {
            pausedByAudioFocusLoss = true
            browserManager.pause()
          }
        }
        AudioManager.AUDIOFOCUS_GAIN -> {
          hasAudioFocus = true
          if (pausedByAudioFocusLoss) {
            pausedByAudioFocusLoss = false
            browserManager.play()
          }
        }
      }
    }

  override fun onCreate() {
    super.onCreate()
    browserManager = BrowserSessionManager.getInstance(this)
    audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
    notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    createNotificationChannel()
    setupMediaSession()
    observeBrowserState()
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel =
        NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW,
          )
          .apply {
            description = getString(R.string.notification_channel_desc)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
          }
      notificationManager.createNotificationChannel(channel)
    }
  }

  private fun setupMediaSession() {
    mediaSession =
      MediaSessionCompat(this, "TubeWaveMediaSession").apply {
        setCallback(
          object : MediaSessionCompat.Callback() {
            override fun onPlay() {
              requestAudioFocus()
              browserManager.play()
            }

            override fun onPause() {
              pausedByAudioFocusLoss = false
              browserManager.pause()
            }

            override fun onSkipToPrevious() {
              browserManager.previous()
            }

            override fun onSkipToNext() {
              browserManager.next()
            }

            override fun onSeekTo(pos: Long) {
              browserManager.seekTo(pos)
            }

            override fun onStop() {
              browserManager.pause()
              stopMediaService()
            }
          }
        )
        isActive = true
      }
  }

  private fun observeBrowserState() {
    serviceScope.launch {
      browserManager.state.collectLatest { state ->
        updateAudioFocusAndWakeLock(state)
        fetchArtworkIfNeeded(state.artworkUrl)
        updateMediaSessionState(state)
        postNotification(state)
      }
    }
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    MediaButtonReceiver.handleIntent(mediaSession, intent)

    when (intent?.action) {
      ACTION_START -> {
        ensureForeground(browserManager.state.value)
      }
      ACTION_PREVIOUS -> {
        browserManager.previous()
      }
      ACTION_PLAY_PAUSE -> {
        if (!browserManager.state.value.isPlaying) {
          requestAudioFocus()
        } else {
          pausedByAudioFocusLoss = false
        }
        browserManager.togglePlayPause()
      }
      ACTION_PLAY -> {
        requestAudioFocus()
        browserManager.play()
      }
      ACTION_PAUSE -> {
        pausedByAudioFocusLoss = false
        browserManager.pause()
      }
      ACTION_NEXT -> {
        browserManager.next()
      }
      ACTION_STOP -> {
        browserManager.pause()
        stopMediaService()
        return START_NOT_STICKY
      }
      else -> {
        ensureForeground(browserManager.state.value)
      }
    }
    return START_STICKY
  }

  private fun ensureForeground(state: MediaPlaybackState) {
    val notification = buildNotification(state)
    if (!isForegroundActive) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        ServiceCompat.startForeground(
          this,
          NOTIFICATION_ID,
          notification,
          ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
        )
      } else {
        startForeground(NOTIFICATION_ID, notification)
      }
      isForegroundActive = true
    }
  }

  private fun postNotification(state: MediaPlaybackState) {
    if (!state.backgroundPlayEnabled) return
    val notification = buildNotification(state)
    if (!isForegroundActive) {
      ensureForeground(state)
    } else {
      notificationManager.notify(NOTIFICATION_ID, notification)
    }
  }

  private fun buildNotification(state: MediaPlaybackState): Notification {
    val contentIntent =
      PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val prevIntent = serviceActionPendingIntent(ACTION_PREVIOUS, 101)
    val playPauseIntent = serviceActionPendingIntent(ACTION_PLAY_PAUSE, 102)
    val nextIntent = serviceActionPendingIntent(ACTION_NEXT, 103)
    val stopIntent = serviceActionPendingIntent(ACTION_STOP, 104)

    val playPauseIcon =
      if (state.isPlaying) R.drawable.ic_notif_pause else R.drawable.ic_notif_play
    val playPauseLabel =
      if (state.isPlaying) getString(R.string.action_pause) else getString(R.string.action_play)

    val title = state.title.ifBlank { getString(R.string.default_media_title) }
    val subtitle =
      if (state.hasVideo) {
        state.artist.ifBlank { "YouTube" }
      } else {
        getString(R.string.default_media_subtitle)
      }

    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_stat_tubewave)
      .setContentTitle(title)
      .setContentText(subtitle)
      .setLargeIcon(cachedArtworkBitmap)
      .setContentIntent(contentIntent)
      .setDeleteIntent(stopIntent)
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .setOnlyAlertOnce(true)
      .setOngoing(state.isPlaying)
      .setShowWhen(false)
      .addAction(
        NotificationCompat.Action.Builder(
            R.drawable.ic_notif_prev,
            getString(R.string.action_previous),
            prevIntent,
          )
          .build()
      )
      .addAction(
        NotificationCompat.Action.Builder(
            playPauseIcon,
            playPauseLabel,
            playPauseIntent,
          )
          .build()
      )
      .addAction(
        NotificationCompat.Action.Builder(
            R.drawable.ic_notif_next,
            getString(R.string.action_next),
            nextIntent,
          )
          .build()
      )
      .setStyle(
        MediaStyle()
          .setMediaSession(mediaSession.sessionToken)
          .setShowActionsInCompactView(0, 1, 2)
          .setShowCancelButton(true)
          .setCancelButtonIntent(stopIntent)
      )
      .build()
  }

  private fun serviceActionPendingIntent(action: String, requestCode: Int): PendingIntent {
    val intent = Intent(this, MediaPlaybackService::class.java).apply { this.action = action }
    return PendingIntent.getService(
      this,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  private fun updateMediaSessionState(state: MediaPlaybackState) {
    val playbackStateCode =
      if (state.isPlaying) PlaybackStateCompat.STATE_PLAYING else PlaybackStateCompat.STATE_PAUSED

    val actions =
      PlaybackStateCompat.ACTION_PLAY or
        PlaybackStateCompat.ACTION_PAUSE or
        PlaybackStateCompat.ACTION_PLAY_PAUSE or
        PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
        PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
        PlaybackStateCompat.ACTION_SEEK_TO or
        PlaybackStateCompat.ACTION_STOP

    val playbackState =
      PlaybackStateCompat.Builder()
        .setActions(actions)
        .setState(playbackStateCode, state.currentPositionMs, if (state.isPlaying) 1.0f else 0.0f)
        .build()
    mediaSession.setPlaybackState(playbackState)

    val metadataBuilder =
      MediaMetadataCompat.Builder()
        .putString(
          MediaMetadataCompat.METADATA_KEY_TITLE,
          state.title.ifBlank { getString(R.string.default_media_title) },
        )
        .putString(
          MediaMetadataCompat.METADATA_KEY_ARTIST,
          if (state.hasVideo) state.artist.ifBlank { "YouTube" }
          else getString(R.string.default_media_subtitle),
        )
        .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, state.durationMs.coerceAtLeast(0L))

    cachedArtworkBitmap?.let { bmp ->
      metadataBuilder.putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, bmp)
    }
    mediaSession.setMetadata(metadataBuilder.build())
  }

  private fun fetchArtworkIfNeeded(artworkUrl: String) {
    if (artworkUrl.isBlank() || artworkUrl == lastArtworkUrl) return
    lastArtworkUrl = artworkUrl
    artworkJob?.cancel()
    artworkJob =
      serviceScope.launch {
        val bitmap = withContext(Dispatchers.IO) { downloadBitmap(artworkUrl) }
        if (bitmap != null && lastArtworkUrl == artworkUrl) {
          cachedArtworkBitmap = bitmap
          val current = browserManager.state.value
          updateMediaSessionState(current)
          postNotification(current)
        }
      }
  }

  private fun downloadBitmap(urlStr: String): Bitmap? {
    return try {
      val connection =
        (URL(urlStr).openConnection() as HttpURLConnection).apply {
          connectTimeout = 5000
          readTimeout = 5000
          doInput = true
        }
      connection.connect()
      connection.inputStream.use { stream -> BitmapFactory.decodeStream(stream) }
    } catch (_: Exception) {
      null
    }
  }

  private fun updateAudioFocusAndWakeLock(state: MediaPlaybackState) {
    if (state.isPlaying) {
      if (!hasAudioFocus) {
        requestAudioFocus()
      }
      acquireWakeLockIfNeeded(state.backgroundPlayEnabled)
    } else {
      releaseWakeLock()
    }
  }

  @Suppress("DEPRECATION")
  private fun requestAudioFocus() {
    if (hasAudioFocus) return
    val result =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val attrs =
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
            .build()
        val request =
          AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(attrs)
            .setAcceptsDelayedFocusGain(true)
            .setOnAudioFocusChangeListener(audioFocusListener)
            .build()
        audioFocusRequest = request
        audioManager.requestAudioFocus(request)
      } else {
        audioManager.requestAudioFocus(
          audioFocusListener,
          AudioManager.STREAM_MUSIC,
          AudioManager.AUDIOFOCUS_GAIN,
        )
      }
    hasAudioFocus = (result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
  }

  @Suppress("DEPRECATION")
  private fun abandonAudioFocus() {
    hasAudioFocus = false
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
    } else {
      audioManager.abandonAudioFocus(audioFocusListener)
    }
  }

  private fun acquireWakeLockIfNeeded(backgroundEnabled: Boolean) {
    if (!backgroundEnabled) {
      releaseWakeLock()
      return
    }
    if (wakeLock?.isHeld == true) return
    val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
    wakeLock =
      pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "TubeWave::MediaPlaybackWakeLock").apply {
        setReferenceCounted(false)
        acquire(4 * 60 * 60 * 1000L)
      }
  }

  private fun releaseWakeLock() {
    try {
      if (wakeLock?.isHeld == true) {
        wakeLock?.release()
      }
    } catch (_: Exception) {}
  }

  private fun stopMediaService() {
    releaseWakeLock()
    abandonAudioFocus()
    ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
    isForegroundActive = false
    stopSelf()
  }

  override fun onDestroy() {
    releaseWakeLock()
    abandonAudioFocus()
    mediaSession.isActive = false
    mediaSession.release()
    serviceScope.cancel()
    super.onDestroy()
  }

  override fun onBind(intent: Intent?): IBinder? = null

  companion object {
    const val CHANNEL_ID = "tubewave_media_playback"
    const val NOTIFICATION_ID = 7001

    const val ACTION_START = "com.example.action.START"
    const val ACTION_PREVIOUS = "com.example.action.PREVIOUS"
    const val ACTION_PLAY_PAUSE = "com.example.action.PLAY_PAUSE"
    const val ACTION_PLAY = "com.example.action.PLAY"
    const val ACTION_PAUSE = "com.example.action.PAUSE"
    const val ACTION_NEXT = "com.example.action.NEXT"
    const val ACTION_STOP = "com.example.action.STOP"
  }
}
