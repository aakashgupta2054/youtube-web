package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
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
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.EmeraldContainer

private data class QuickDestination(
  val label: String,
  val url: String,
  val icon: ImageVector,
)

private val QuickDestinations =
  listOf(
    QuickDestination("YouTube", "https://m.youtube.com", Icons.Rounded.Home),
    QuickDestination("YT Music", "https://music.youtube.com", Icons.Rounded.MusicNote),
    QuickDestination("Trending", "https://m.youtube.com/feed/trending", Icons.Rounded.Whatshot),
    QuickDestination("Subscriptions", "https://m.youtube.com/feed/subscriptions", Icons.Rounded.Subscriptions),
    QuickDestination("History", "https://m.youtube.com/feed/history", Icons.Rounded.History),
    QuickDestination("Google", "https://www.google.com", Icons.Rounded.Explore),
  )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserScreen(
  browserManager: BrowserSessionManager,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val activity = context as? Activity
  val focusManager = LocalFocusManager.current

  val state by browserManager.state.collectAsStateWithLifecycle()
  val fullscreenView by browserManager.customFullscreenView.collectAsStateWithLifecycle()
  val jsDialog by browserManager.jsDialog.collectAsStateWithLifecycle()

  var showOptionsSheet by remember { mutableStateOf(false) }
  var showMiniPlayerStrip by remember { mutableStateOf(true) }
  var urlFocused by remember { mutableStateOf(false) }
  var urlInputText by remember { mutableStateOf(state.currentUrl) }

  LaunchedEffect(state.currentUrl, urlFocused) {
    if (!urlFocused) {
      urlInputText = state.currentUrl
    }
  }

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
      if (granted && state.backgroundPlayEnabled) {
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
      urlFocused -> focusManager.clearFocus()
      state.canGoBack -> browserManager.goBack()
      state.backgroundPlayEnabled && state.isPlaying -> activity?.moveTaskToBack(true)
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
      // Top Omnibox & Status Bar
      TopBrowserBar(
        state = state,
        urlText = urlInputText,
        urlFocused = urlFocused,
        onUrlChange = { urlInputText = it },
        onUrlFocusChange = { focused ->
          urlFocused = focused
          if (focused) {
            urlInputText = state.currentUrl
          }
        },
        onSubmitUrl = {
          focusManager.clearFocus()
          browserManager.loadInput(urlInputText)
        },
        onHomeClick = {
          focusManager.clearFocus()
          browserManager.goHome()
        },
        onBackgroundToggle = {
          browserManager.setBackgroundPlayEnabled(!state.backgroundPlayEnabled)
        },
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

      // Live Mini Now-Playing Strip (collapsible when video detected)
      AnimatedVisibility(
        visible = state.hasVideo && showMiniPlayerStrip,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
      ) {
        NowPlayingMiniStrip(
          state = state,
          onPrevious = { browserManager.previous() },
          onPlayPause = { browserManager.togglePlayPause() },
          onNext = { browserManager.next() },
          onCollapse = { showMiniPlayerStrip = false },
        )
      }

      // Bottom Navigation & Quick Controls Bar
      BottomControlDock(
        state = state,
        showMiniStripToggle = state.hasVideo && !showMiniPlayerStrip,
        onExpandMiniStrip = { showMiniPlayerStrip = true },
        onBack = { browserManager.goBack() },
        onForward = { browserManager.goForward() },
        onReloadOrStop = {
          if (state.isLoading) browserManager.stopLoading() else browserManager.reload()
        },
        onPrevious = { browserManager.previous() },
        onPlayPause = { browserManager.togglePlayPause() },
        onNext = { browserManager.next() },
        onOpenOptions = { showOptionsSheet = true },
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

    // Options & Quick Destinations Bottom Sheet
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
          onToggleBackgroundPlay = { browserManager.setBackgroundPlayEnabled(it) },
          onToggleAdBlock = { browserManager.setAdBlockEnabled(it) },
          onToggleDesktopMode = { browserManager.setDesktopMode(it) },
          onToggleKeepScreenOn = { browserManager.setKeepScreenOn(it) },
          onNavigateUrl = { url ->
            showOptionsSheet = false
            browserManager.loadUrl(url)
          },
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
  urlText: String,
  urlFocused: Boolean,
  onUrlChange: (String) -> Unit,
  onUrlFocusChange: (Boolean) -> Unit,
  onSubmitUrl: () -> Unit,
  onHomeClick: () -> Unit,
  onBackgroundToggle: () -> Unit,
  onOpenOptions: () -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.statusBarsPadding()) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
      ) {
        // Brand / YouTube Home Button
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier
              .size(44.dp)
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(14.dp))
              .background(
                Brush.linearGradient(listOf(CrimsonPrimary, CoralSecondary)),
              )
              .clickable(onClick = onHomeClick)
              .testTag("home_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Home,
            contentDescription = stringResource(R.string.cd_home),
            tint = Color.White,
            modifier = Modifier.size(22.dp),
          )
        }

        // Address & Search Omnibox
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          modifier =
            Modifier
              .weight(1f)
              .height(44.dp)
              .border(
                width = 1.dp,
                color =
                  if (urlFocused) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                shape = RoundedCornerShape(14.dp),
              ),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp),
          ) {
            Icon(
              imageVector =
                if (state.currentUrl.startsWith("https://")) Icons.Rounded.Lock
                else Icons.Rounded.Public,
              contentDescription = null,
              tint =
                if (state.currentUrl.startsWith("https://")) EmeraldActive
                else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
              contentAlignment = Alignment.CenterStart,
              modifier = Modifier.weight(1f),
            ) {
              if (urlText.isEmpty()) {
                Text(
                  text = stringResource(R.string.url_bar_placeholder),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              BasicTextField(
                value = if (urlFocused) urlText else formatDisplayHost(state.currentUrl),
                onValueChange = onUrlChange,
                singleLine = true,
                textStyle =
                  MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                  ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions =
                  KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Go,
                  ),
                keyboardActions = KeyboardActions(onGo = { onSubmitUrl() }),
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .onFocusChanged { onUrlFocusChange(it.isFocused) }
                    .testTag("url_input"),
              )
            }
            if (urlFocused && urlText.isNotEmpty()) {
              IconButton(
                onClick = { onUrlChange("") },
                modifier = Modifier.size(32.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = stringResource(R.string.cd_clear_url),
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }
        }

        // Background Play Pill Toggle
        Surface(
          shape = RoundedCornerShape(14.dp),
          color =
            if (state.backgroundPlayEnabled) EmeraldContainer
            else MaterialTheme.colorScheme.surfaceContainerHigh,
          modifier =
            Modifier
              .height(44.dp)
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(14.dp))
              .border(
                width = 1.dp,
                color =
                  if (state.backgroundPlayEnabled) EmeraldActive.copy(alpha = 0.55f)
                  else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                shape = RoundedCornerShape(14.dp),
              )
              .clickable(onClick = onBackgroundToggle)
              .testTag("background_play_chip"),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 10.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Headphones,
              contentDescription = stringResource(R.string.cd_background_mode),
              tint =
                if (state.backgroundPlayEnabled) EmeraldActive
                else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(17.dp),
            )
            Text(
              text = if (state.backgroundPlayEnabled) "BG" else "OFF",
              style = MaterialTheme.typography.labelMedium,
              color =
                if (state.backgroundPlayEnabled) EmeraldActive
                else MaterialTheme.colorScheme.onSurfaceVariant,
              fontWeight = FontWeight.Bold,
            )
          }
        }

        // Options Menu Button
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
private fun NowPlayingMiniStrip(
  state: MediaPlaybackState,
  onPrevious: () -> Unit,
  onPlayPause: () -> Unit,
  onNext: () -> Unit,
  onCollapse: () -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    tonalElevation = 4.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column {
      val fraction =
        if (state.durationMs > 0) {
          (state.currentPositionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
          0f
        }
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

      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier
              .size(34.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(
                if (state.isPlaying) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerHighest,
              ),
        ) {
          Icon(
            imageVector = Icons.Rounded.GraphicEq,
            contentDescription = null,
            tint =
              if (state.isPlaying) CrimsonPrimary
              else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = state.title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text =
              if (state.backgroundPlayEnabled) "${state.artist} • Background ON"
              else state.artist,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        IconButton(
          onClick = onPrevious,
          modifier = Modifier.size(40.dp).minimumInteractiveComponentSize(),
        ) {
          Icon(
            imageVector = Icons.Rounded.SkipPrevious,
            contentDescription = stringResource(R.string.cd_previous_track),
            tint = MaterialTheme.colorScheme.onSurface,
          )
        }

        IconButton(
          onClick = onPlayPause,
          modifier = Modifier.size(42.dp).minimumInteractiveComponentSize(),
        ) {
          Icon(
            imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = stringResource(R.string.cd_play_pause),
            tint = CrimsonPrimary,
          )
        }

        IconButton(
          onClick = onNext,
          modifier = Modifier.size(40.dp).minimumInteractiveComponentSize(),
        ) {
          Icon(
            imageVector = Icons.Rounded.SkipNext,
            contentDescription = stringResource(R.string.cd_next_track),
            tint = MaterialTheme.colorScheme.onSurface,
          )
        }

        IconButton(
          onClick = onCollapse,
          modifier = Modifier.size(34.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = "Minimize player strip",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun BottomControlDock(
  state: MediaPlaybackState,
  showMiniStripToggle: Boolean,
  onExpandMiniStrip: () -> Unit,
  onBack: () -> Unit,
  onForward: () -> Unit,
  onReloadOrStop: () -> Unit,
  onPrevious: () -> Unit,
  onPlayPause: () -> Unit,
  onNext: () -> Unit,
  onOpenOptions: () -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 6.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.navigationBarsPadding()) {
      HorizontalDivider(
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
      )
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

        // Media Playback Cluster (Previous, Play/Pause, Next)
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          IconButton(
            onClick = onPrevious,
            modifier =
              Modifier
                .size(48.dp)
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
                .size(44.dp)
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
              modifier = Modifier.size(24.dp),
            )
          }

          IconButton(
            onClick = onNext,
            modifier =
              Modifier
                .size(48.dp)
                .testTag("media_next_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.SkipNext,
              contentDescription = stringResource(R.string.cd_next_track),
              tint = MaterialTheme.colorScheme.onSurface,
            )
          }

          IconButton(
            onClick = if (showMiniStripToggle) onExpandMiniStrip else onOpenOptions,
            modifier =
              Modifier
                .size(48.dp)
                .testTag("quick_sites_button"),
          ) {
            Icon(
              imageVector =
                if (showMiniStripToggle) Icons.Rounded.KeyboardArrowUp
                else Icons.Rounded.Explore,
              contentDescription = stringResource(R.string.cd_bookmarks),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BrowserOptionsSheetContent(
  state: MediaPlaybackState,
  onToggleBackgroundPlay: (Boolean) -> Unit,
  onToggleAdBlock: (Boolean) -> Unit,
  onToggleDesktopMode: (Boolean) -> Unit,
  onToggleKeepScreenOn: (Boolean) -> Unit,
  onNavigateUrl: (String) -> Unit,
) {
  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .widthIn(max = 600.dp)
        .navigationBarsPadding()
        .padding(horizontal = 20.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Text(
      text = "TubeWave Controls",
      style = MaterialTheme.typography.titleLarge,
      color = MaterialTheme.colorScheme.onSurface,
    )

    // Playback & Browser Toggles
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        OptionSwitchRow(
          icon = Icons.Rounded.Headphones,
          title = stringResource(R.string.background_playback),
          subtitle = "Keep YouTube playing when minimized or locked",
          checked = state.backgroundPlayEnabled,
          onCheckedChange = onToggleBackgroundPlay,
          testTag = "switch_background_play",
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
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
          icon = Icons.Rounded.Computer,
          title = stringResource(R.string.desktop_mode),
          subtitle = "Load full desktop YouTube layout & controls",
          checked = state.desktopMode,
          onCheckedChange = onToggleDesktopMode,
          testTag = "switch_desktop_mode",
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
      text = "Quick Destinations",
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )

    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      QuickDestinations.forEach { dest ->
        AssistChip(
          onClick = { onNavigateUrl(dest.url) },
          label = { Text(dest.label) },
          leadingIcon = {
            Icon(
              imageVector = dest.icon,
              contentDescription = null,
              tint = CrimsonPrimary,
              modifier = Modifier.size(18.dp),
            )
          },
          modifier = Modifier.testTag("quick_dest_${dest.label.lowercase().replace(" ", "_")}"),
        )
      }
    }

    Spacer(modifier = Modifier.height(8.dp))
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

private fun formatDisplayHost(url: String): String {
  return try {
    val host = android.net.Uri.parse(url).host ?: url
    host.removePrefix("www.")
  } catch (_: Exception) {
    url
  }
}
