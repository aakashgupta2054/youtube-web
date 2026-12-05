package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.browser.BrowserSessionManager
import com.example.ui.components.AdaptiveControlRail
import com.example.ui.components.BotCheckNoticeBanner
import com.example.ui.components.BottomControlDock
import com.example.ui.components.BrowserOptionsSheetContent
import com.example.ui.components.JsBridgeDialog
import com.example.ui.components.NotificationPermissionBanner
import com.example.ui.components.TopBrowserBar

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

  var hasNotificationPermission by remember {
    mutableStateOf(
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      } else {
        true
      },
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

  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .imePadding(),
  ) {
    val useSideRail = maxWidth >= 600.dp
    val isExpandedTablet = maxWidth >= 840.dp
    val isUltraCompact = maxWidth < 360.dp

    if (useSideRail) {
      // Medium / Expanded / Landscape Layout — Side Control Rail + Full-Height Web Viewport
      Row(modifier = Modifier.fillMaxSize()) {
        AdaptiveControlRail(
          state = state,
          isExpandedTablet = isExpandedTablet,
          onHomeClick = { browserManager.goHome() },
          onYouTubeMusicClick = { browserManager.openYouTubeMusic() },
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

        Column(
          modifier =
            Modifier
              .weight(1f)
              .fillMaxHeight()
              .background(MaterialTheme.colorScheme.surface)
              .windowInsetsPadding(
                WindowInsets.safeDrawing.only(
                  WindowInsetsSides.Top + WindowInsetsSides.End + WindowInsetsSides.Bottom,
                ),
              ),
        ) {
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

          Box(
            modifier =
              Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(if (state.darkMode) Color.Black else Color.White),
          ) {
            WebViewHost(
              browserManager = browserManager,
              keepScreenOn = state.keepScreenOn,
              modifier = Modifier.fillMaxSize(),
            )
          }
        }
      }
    } else {
      // Compact Portrait Layout — Top Bar + Edge-to-Edge Viewport + Bottom Control Dock
      Column(modifier = Modifier.fillMaxSize()) {
        TopBrowserBar(
          state = state,
          isUltraCompact = isUltraCompact,
          onHomeClick = { browserManager.goHome() },
          onYouTubeMusicClick = { browserManager.openYouTubeMusic() },
          onOpenOptions = { showOptionsSheet = true },
        )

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

        Box(
          modifier =
            Modifier
              .weight(1f)
              .fillMaxWidth()
              .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
              )
              .background(if (state.darkMode) Color.Black else Color.White),
        ) {
          WebViewHost(
            browserManager = browserManager,
            keepScreenOn = state.keepScreenOn,
            modifier = Modifier.fillMaxSize(),
          )
        }

        BottomControlDock(
          state = state,
          isUltraCompact = isUltraCompact,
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

    // Responsive Settings Modal Sheet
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
          onSelectThemeMode = { browserManager.setThemeMode(it) },
          onToggleAdBlock = { browserManager.setAdBlockEnabled(it) },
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
