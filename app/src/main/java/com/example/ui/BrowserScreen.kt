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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.browser.BrowserSessionManager
import com.example.ui.components.AdaptiveControlRail
import com.example.ui.components.BotCheckNoticeBanner
import com.example.ui.components.JsBridgeDialog
import com.example.ui.components.NotificationPermissionBanner
import com.example.ui.components.TopBrowserBar
import com.example.ui.theme.CrimsonPrimary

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

  var showInfoPopup by remember { mutableStateOf(false) }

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
      showInfoPopup -> showInfoPopup = false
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
          showInfoPopup = showInfoPopup,
          onHomeClick = { browserManager.goHome() },
          onYouTubeMusicClick = { browserManager.openYouTubeMusic() },
          onOpenInfo = { showInfoPopup = !showInfoPopup },
          onDismissInfo = { showInfoPopup = false },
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
                .background(Color.Black),
          ) {
            WebViewHost(
              browserManager = browserManager,
              keepScreenOn = state.keepScreenOn,
              modifier = Modifier.fillMaxSize(),
            )
            AdBlockStatusPill(
              message = state.adBlockStatusMessage,
              centerXFraction = state.adBlockCenterXFraction,
              centerYFraction = state.adBlockCenterYFraction,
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
          showInfoPopup = showInfoPopup,
          onHomeClick = { browserManager.goHome() },
          onYouTubeMusicClick = { browserManager.openYouTubeMusic() },
          onOpenInfo = { showInfoPopup = !showInfoPopup },
          onDismissInfo = { showInfoPopup = false },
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
                WindowInsets.safeDrawing.only(
                  WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal,
                ),
              )
              .background(Color.Black),
        ) {
          WebViewHost(
            browserManager = browserManager,
            keepScreenOn = state.keepScreenOn,
            modifier = Modifier.fillMaxSize(),
          )
          AdBlockStatusPill(
            message = state.adBlockStatusMessage,
            centerXFraction = state.adBlockCenterXFraction,
            centerYFraction = state.adBlockCenterYFraction,
          )
        }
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
        AdBlockStatusPill(
          message = state.adBlockStatusMessage,
          centerXFraction = 0.5f,
          centerYFraction = 0.5f,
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
private fun AdBlockStatusPill(
  message: String?,
  centerXFraction: Float,
  centerYFraction: Float,
  modifier: Modifier = Modifier,
) {
  AnimatedVisibility(
    visible = !message.isNullOrBlank(),
    enter = fadeIn(),
    exit = fadeOut(),
    modifier = modifier.fillMaxSize().zIndex(10f),
  ) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      var pillSize by remember { mutableStateOf(IntSize.Zero) }
      val maxW = constraints.maxWidth
      val maxH = constraints.maxHeight
      val x =
        ((maxW * centerXFraction.coerceIn(0.1f, 0.9f)) - pillSize.width / 2f)
          .toInt()
          .coerceIn(0, (maxW - pillSize.width).coerceAtLeast(0))
      val y =
        ((maxH * centerYFraction.coerceIn(0.08f, 0.92f)) - pillSize.height / 2f)
          .toInt()
          .coerceIn(0, (maxH - pillSize.height).coerceAtLeast(0))

      Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        tonalElevation = 6.dp,
        shadowElevation = 6.dp,
        modifier =
          Modifier
            .offset { IntOffset(x, y) }
            .onSizeChanged { pillSize = it }
            .border(
              width = 0.75.dp,
              color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
              shape = RoundedCornerShape(999.dp),
            )
            .testTag("ad_block_status_pill"),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Shield,
            contentDescription = null,
            tint = CrimsonPrimary,
            modifier = Modifier.size(15.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = message.orEmpty(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}
