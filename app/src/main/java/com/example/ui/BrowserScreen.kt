package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.browser.BrowserSessionManager
import com.example.browser.JsDialogRequest
import com.example.media.MediaPlaybackState
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.CrimsonPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserScreen(
  browserManager: BrowserSessionManager,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val activity = context as? Activity

  val state by browserManager.state.collectAsStateWithLifecycle()
  val fullscreenView by browserManager.customFullscreenView.collectAsStateWithLifecycle()
  val jsDialog by browserManager.jsDialog.collectAsStateWithLifecycle()

  var showOptionsSheet by remember { mutableStateOf(false) }

  // Notification permission handling for Android 13+
  var hasNotificationPermission by remember {
    mutableStateOf(
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      } else {
        true
      }
    )
  }
  var dismissedPermissionBanner by remember { mutableStateOf(false) }
  val notificationLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasNotificationPermission = granted
      if (granted) {
        browserManager.ensureServiceStarted()
      }
    }

  LaunchedEffect(Unit) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
      notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
  }

  // Manage fullscreen system bars cleanly
  DisposableEffect(fullscreenView) {
    val window = activity?.window
    if (window != null) {
      val controller = WindowCompat.getInsetsController(window, window.decorView)
      if (fullscreenView != null) {
        controller.systemBarsBehavior =
          WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
      } else {
        controller.show(WindowInsetsCompat.Type.systemBars())
      }
    }
    onDispose {
      if (window != null && fullscreenView != null) {
        WindowCompat.getInsetsController(window, window.decorView)
          .show(WindowInsetsCompat.Type.systemBars())
      }
    }
  }

  BackHandler(enabled = true) {
    when {
      fullscreenView != null -> browserManager.exitFullscreen()
      showOptionsSheet -> showOptionsSheet = false
      state.canGoBack -> browserManager.goBack()
      state.isPlaying -> activity?.moveTaskToBack(true)
      else -> activity?.finish()
    }
  }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .imePadding(),
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      // Minimal Top Header Bar
      TopBrowserBar(
        state = state,
        onHomeClick = { browserManager.goHome() },
        onYouTubeMusicClick = { browserManager.openYouTubeMusic() },
        onOpenOptions = { showOptionsSheet = true },
      )

      // Optional non-blocking banner if notification permission was denied
      AnimatedVisibility(
        visible =
          Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !hasNotificationPermission &&
            !dismissedPermissionBanner,
      ) {
        NotificationPermissionBanner(
          onAllowClick = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
          },
          onDismissClick = { dismissedPermissionBanner = true },
        )
      }

      AnimatedVisibility(visible = state.botCheckNoticeVisible) {
        BotCheckNoticeBanner(
          onSignInClick = { browserManager.openGoogleSignIn() },
          onDismissClick = { browserManager.dismissBotCheckNotice() },
        )
      }

      // Main WebView Viewport
      Box(
        modifier =
          Modifier
            .weight(1f)
            .fillMaxWidth()
            .background(Color.Black),
      ) {
        WebViewHost(
          browserManager = browserManager,
          keepScreenOn = state.keepScreenOn,
          modifier = Modifier.fillMaxSize(),
        )
      }

      // Bottom Navigation & Playback Bar
      BottomControlDock(
        state = state,
        onBack = { browserManager.goBack() },
        onForward = { browserManager.goForward() },
        onReloadOrStop = {
          if (state.isLoading) browserManager.stopLoading() else browserManager.reload()
        },
        onPrevious = { browserManager.previous() },
        onPlayPause = { browserManager.togglePlayPause() },
        onNext = { browserManager.next() },
      )
    }

    // Fullscreen Video Overlay
    fullscreenView?.let { customView ->
      Box(
        modifier =
          Modifier
            .fillMaxSize()
            .background(Color.Black),
      ) {
        AndroidView(
          factory = { ctx ->
            FrameLayout(ctx).apply {
              (customView.parent as? ViewGroup)?.removeView(customView)
              addView(
                customView,
                FrameLayout.LayoutParams(
                  ViewGroup.LayoutParams.MATCH_PARENT,
                  ViewGroup.LayoutParams.MATCH_PARENT,
                ),
              )
            }
          },
          modifier = Modifier.fillMaxSize(),
        )
      }
    }

    // Browser Settings Bottom Sheet
    if (showOptionsSheet) {
      val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
      ModalBottomSheet(
        onDismissRequest = { showOptionsSheet = false },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
      ) {
        BrowserOptionsSheetContent(
          state = state,
          onToggleDarkMode = { browserManager.setDarkMode(it) },
          onToggleAdBlock = { browserManager.setAdBlockEnabled(it) },
          onToggleKeepScreenOn = { browserManager.setKeepScreenOn(it) },
        )
      }
    }

    // JavaScript Alert / Confirm / Prompt Dialog
    jsDialog?.let { dialog ->
      JsBridgeDialog(
        request = dialog,
        onConfirm = { input -> browserManager.dismissJsDialog(confirmed = true, promptInput = input) },
        onDismiss = { browserManager.dismissJsDialog(confirmed = false) },
      )
    }
  }
}

@Composable
private fun WebViewHost(
  browserManager: BrowserSessionManager,
  keepScreenOn: Boolean,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val container = remember { FrameLayout(context) }

  LaunchedEffect(keepScreenOn) {
    container.keepScreenOn = keepScreenOn
  }

  DisposableEffect(browserManager) {
    browserManager.attachToHost(container, context)
    onDispose {
      browserManager.detachFromHost(container)
    }
  }

  AndroidView(
    factory = { container },
    update = { view -> view.keepScreenOn = keepScreenOn },
    modifier = modifier,
  )
}

@Composable
private fun TopBrowserBar(
  state: MediaPlaybackState,
  onHomeClick: () -> Unit,
  onYouTubeMusicClick: () -> Unit,
  onOpenOptions: () -> Unit,
) {
  val isMusicMode = state.currentUrl.contains("music.youtube.com", ignoreCase = true)

  Surface(
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.statusBarsPadding()) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
      ) {
        // Brand / Current Mode Home Button
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier
              .size(40.dp)
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(12.dp))
              .background(
                Brush.linearGradient(listOf(CrimsonPrimary, CoralSecondary)),
              )
              .clickable {
                if (isMusicMode) onYouTubeMusicClick() else onHomeClick()
              }
              .testTag("home_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Home,
            contentDescription = stringResource(R.string.cd_home),
            tint = Color.White,
            modifier = Modifier.size(20.dp),
          )
        }

        // Right Action Cluster: 1-Tap Opposite Platform Chip + Settings
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier =
              Modifier
                .clip(RoundedCornerShape(20.dp))
                .border(
                  width = 1.dp,
                  color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                  shape = RoundedCornerShape(20.dp),
                )
                .clickable {
                  if (isMusicMode) onHomeClick() else onYouTubeMusicClick()
                }
                .testTag(if (isMusicMode) "tab_youtube" else "tab_yt_music"),
          ) {
            AnimatedContent(
              targetState = isMusicMode,
              transitionSpec = { fadeIn() togetherWith fadeOut() },
              label = "quick_switch_chip",
            ) { music ->
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(start = 12.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
              ) {
                Icon(
                  imageVector =
                    if (music) Icons.Rounded.SmartDisplay else Icons.Rounded.LibraryMusic,
                  contentDescription = null,
                  tint = CrimsonPrimary,
                  modifier = Modifier.size(17.dp),
                )
                Text(
                  text = if (music) "YouTube" else "YT Music",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                )
              }
            }
          }

          // Options Menu Button (Settings & Developer Info)
          IconButton(
            onClick = onOpenOptions,
            modifier =
              Modifier
                .size(44.dp)
                .minimumInteractiveComponentSize()
                .testTag("options_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Tune,
              contentDescription = stringResource(R.string.cd_more_options),
              tint = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }

      if (state.isLoading && state.loadProgress in 1..99) {
        LinearProgressIndicator(
          progress = { state.loadProgress / 100f },
          color = CrimsonPrimary,
          trackColor = MaterialTheme.colorScheme.surfaceVariant,
          modifier =
            Modifier
              .fillMaxWidth()
              .height(2.5.dp),
        )
      } else {
        HorizontalDivider(
          thickness = 0.5.dp,
          color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
        )
      }
    }
  }
}

@Composable
private fun BottomControlDock(
  state: MediaPlaybackState,
  onBack: () -> Unit,
  onForward: () -> Unit,
  onReloadOrStop: () -> Unit,
  onPrevious: () -> Unit,
  onPlayPause: () -> Unit,
  onNext: () -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 6.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.navigationBarsPadding()) {
      if (state.hasVideo && state.durationMs > 0) {
        val fraction =
          (state.currentPositionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .height(2.dp)
              .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        ) {
          Box(
            modifier =
              Modifier
                .fillMaxWidth(fraction)
                .height(2.dp)
                .background(CrimsonPrimary),
          )
        }
      } else {
        HorizontalDivider(
          thickness = 0.5.dp,
          color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
        )
      }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 4.dp),
      ) {
        // Browser Nav Cluster
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onBack,
            enabled = state.canGoBack,
            modifier =
              Modifier
                .size(48.dp)
                .testTag("nav_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = stringResource(R.string.cd_back),
              tint =
                if (state.canGoBack) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
            )
          }

          IconButton(
            onClick = onForward,
            enabled = state.canGoForward,
            modifier =
              Modifier
                .size(48.dp)
                .testTag("nav_forward_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
              contentDescription = stringResource(R.string.cd_forward),
              tint =
                if (state.canGoForward) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
            )
          }

          IconButton(
            onClick = onReloadOrStop,
            modifier =
              Modifier
                .size(48.dp)
                .testTag("reload_button"),
          ) {
            Icon(
              imageVector = if (state.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
              contentDescription =
                if (state.isLoading) stringResource(R.string.cd_stop_loading)
                else stringResource(R.string.cd_reload),
              tint = MaterialTheme.colorScheme.onSurface,
            )
          }
        }

        // Media Playback Capsule (Previous, Play/Pause, Next)
        Surface(
          shape = RoundedCornerShape(24.dp),
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          modifier =
            Modifier.border(
              width = 0.75.dp,
              color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
              shape = RoundedCornerShape(24.dp),
            ),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
          ) {
            IconButton(
              onClick = onPrevious,
              modifier =
                Modifier
                  .size(44.dp)
                  .minimumInteractiveComponentSize()
                  .testTag("media_prev_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = stringResource(R.string.cd_previous_track),
                tint = MaterialTheme.colorScheme.onSurface,
              )
            }

            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier
                  .size(42.dp)
                  .minimumInteractiveComponentSize()
                  .clip(CircleShape)
                  .background(
                    if (state.isPlaying) CrimsonPrimary
                    else MaterialTheme.colorScheme.primaryContainer,
                  )
                  .clickable(onClick = onPlayPause)
                  .testTag("media_play_pause_button"),
            ) {
              Icon(
                imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = stringResource(R.string.cd_play_pause),
                tint =
                  if (state.isPlaying) Color.White
                  else MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(22.dp),
              )
            }

            IconButton(
              onClick = onNext,
              modifier =
                Modifier
                  .size(44.dp)
                  .minimumInteractiveComponentSize()
                  .testTag("media_next_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = stringResource(R.string.cd_next_track),
                tint = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun NotificationPermissionBanner(
  onAllowClick: () -> Unit,
  onDismissClick: () -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.primaryContainer,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.NotificationsActive,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.size(20.dp),
      )
      Spacer(modifier = Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(R.string.notif_permission_title),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = stringResource(R.string.notif_permission_desc),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f),
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      TextButton(onClick = onDismissClick) {
        Text(
          text = stringResource(R.string.notif_permission_dismiss),
          color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
      }
      Button(
        onClick = onAllowClick,
        modifier = Modifier.testTag("allow_notifications_button"),
      ) {
        Text(text = stringResource(R.string.notif_permission_allow))
      }
    }
  }
}

@Composable
private fun BotCheckNoticeBanner(
  onSignInClick: () -> Unit,
  onDismissClick: () -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier =
        Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.Security,
        contentDescription = null,
        tint = CrimsonPrimary,
        modifier = Modifier.size(20.dp),
      )
      Spacer(modifier = Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(R.string.bot_check_title),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurface,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = stringResource(R.string.bot_check_desc),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      TextButton(onClick = onDismissClick) {
        Text(
          text = stringResource(R.string.notif_permission_dismiss),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Button(
        onClick = onSignInClick,
        modifier = Modifier.testTag("bot_check_sign_in_button"),
      ) {
        Text(text = stringResource(R.string.bot_check_sign_in))
      }
    }
  }
}

@Composable
private fun BrowserOptionsSheetContent(
  state: MediaPlaybackState,
  onToggleDarkMode: (Boolean) -> Unit,
  onToggleAdBlock: (Boolean) -> Unit,
  onToggleKeepScreenOn: (Boolean) -> Unit,
) {
  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .widthIn(max = 600.dp)
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .padding(horizontal = 20.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Text(
      text = "YouTube Web Settings",
      style = MaterialTheme.typography.titleLarge,
      color = MaterialTheme.colorScheme.onSurface,
    )

    // Appearance (Light / Dark Mode)
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
      ) {
        Text(
          text = "Appearance",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Row(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          ThemeChoiceButton(
            label = "Light",
            icon = Icons.Rounded.LightMode,
            selected = !state.darkMode,
            onClick = { onToggleDarkMode(false) },
            modifier = Modifier.weight(1f).testTag("theme_light_button"),
          )
          ThemeChoiceButton(
            label = "Dark",
            icon = Icons.Rounded.DarkMode,
            selected = state.darkMode,
            onClick = { onToggleDarkMode(true) },
            modifier = Modifier.weight(1f).testTag("theme_dark_button"),
          )
        }
      }
    }

    // Playback & Browser Toggles
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        OptionSwitchRow(
          icon = Icons.Rounded.Shield,
          title = stringResource(R.string.ad_block_title),
          subtitle = stringResource(R.string.ad_block_subtitle),
          checked = state.adBlockEnabled,
          onCheckedChange = onToggleAdBlock,
          testTag = "switch_ad_block",
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
        OptionSwitchRow(
          icon = Icons.Rounded.WbSunny,
          title = stringResource(R.string.keep_screen_on),
          subtitle = "Prevent screen sleep while browser is visible",
          checked = state.keepScreenOn,
          onCheckedChange = onToggleKeepScreenOn,
          testTag = "switch_keep_screen_on",
        )
      }
    }

    Text(
      text = "Developer Info",
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )

    val context = LocalContext.current
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
      modifier = Modifier.fillMaxWidth().testTag("developer_info_card"),
    ) {
      Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Code,
            contentDescription = null,
            tint = CrimsonPrimary,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(12.dp))
          Column {
            Text(
              text = stringResource(R.string.app_name),
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "Version 1.0 • Ad-Free & Background Audio",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Person,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(12.dp))
          Column {
            Text(
              text = "Aakash Gupta",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "Developer",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier =
            Modifier
              .fillMaxWidth()
              .clickable {
                runCatching {
                  context.startActivity(
                    Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:aakashgupta2054@gmail.com")),
                  )
                }
              }
              .padding(vertical = 2.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Email,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(12.dp))
          Column {
            Text(
              text = "Email",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = "aakashgupta2054@gmail.com",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier =
            Modifier
              .fillMaxWidth()
              .clickable {
                runCatching {
                  context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://www.instagram.com/subh_2054/")),
                  )
                }
              }
              .padding(vertical = 2.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.AlternateEmail,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(12.dp))
          Column {
            Text(
              text = "Instagram",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = "subh_2054",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(8.dp))
  }
}

@Composable
private fun ThemeChoiceButton(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = if (selected) CrimsonPrimary else MaterialTheme.colorScheme.surface,
    modifier =
      modifier
        .clip(RoundedCornerShape(12.dp))
        .border(
          width = 1.dp,
          color =
            if (selected) CrimsonPrimary
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
          shape = RoundedCornerShape(12.dp),
        )
        .clickable(onClick = onClick),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      modifier = Modifier.padding(vertical = 11.dp, horizontal = 12.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@Composable
private fun OptionSwitchRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier =
      Modifier
        .fillMaxWidth()
        .clickable { onCheckedChange(!checked) }
        .padding(vertical = 10.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = if (checked) CrimsonPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.size(22.dp),
    )
    Spacer(modifier = Modifier.width(14.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
    )
  }
}

@Composable
private fun JsBridgeDialog(
  request: JsDialogRequest,
  onConfirm: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var promptValue by remember(request) { mutableStateOf(request.defaultValue) }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(request.title) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (request.message.isNotBlank()) {
          Text(request.message, style = MaterialTheme.typography.bodyMedium)
        }
        if (request.isPrompt) {
          OutlinedTextField(
            value = promptValue,
            onValueChange = { promptValue = it },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    },
    confirmButton = {
      TextButton(onClick = { onConfirm(promptValue) }) { Text("OK") }
    },
    dismissButton =
      if (request.isConfirm || request.isPrompt) {
        { TextButton(onClick = onDismiss) { Text("Cancel") } }
      } else {
        null
      },
  )
}
