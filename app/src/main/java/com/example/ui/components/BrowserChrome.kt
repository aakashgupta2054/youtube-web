package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.media.MediaPlaybackState
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.CrimsonPrimary

@Composable
fun TopBrowserBar(
  state: MediaPlaybackState,
  isUltraCompact: Boolean,
  onHomeClick: () -> Unit,
  onYouTubeMusicClick: () -> Unit,
  onOpenOptions: () -> Unit,
) {
  val isMusicMode = state.currentUrl.contains("music.youtube.com", ignoreCase = true)
  val animatedProgress by animateFloatAsState(
    targetValue = if (state.isLoading && state.loadProgress in 1..99) state.loadProgress / 100f else 0f,
    label = "top_load_progress",
  )

  Surface(
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier =
        Modifier.windowInsetsPadding(
          WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        ),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier =
          Modifier
            .fillMaxWidth()
            .padding(
              horizontal = if (isUltraCompact) 10.dp else 14.dp,
              vertical = if (isUltraCompact) 5.dp else 7.dp,
            ),
      ) {
        BrandHomeButton(
          isMusicMode = isMusicMode,
          size = if (isUltraCompact) 36.dp else 40.dp,
          onHomeClick = onHomeClick,
          onYouTubeMusicClick = onYouTubeMusicClick,
        )

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(if (isUltraCompact) 6.dp else 10.dp),
        ) {
          PlatformLogoSwitcher(
            isMusicMode = isMusicMode,
            size = if (isUltraCompact) 42.dp else 46.dp,
            onSwitchToYouTube = onHomeClick,
            onSwitchToYouTubeMusic = onYouTubeMusicClick,
          )

          IconButton(
            onClick = onOpenOptions,
            modifier =
              Modifier
                .size(if (isUltraCompact) 42.dp else 44.dp)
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
          progress = { animatedProgress },
          color = CrimsonPrimary,
          trackColor = MaterialTheme.colorScheme.surfaceVariant,
          modifier = Modifier.fillMaxWidth().height(2.5.dp),
        )
      } else {
        HorizontalDivider(
          thickness = 0.75.dp,
          color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
        )
      }
    }
  }
}

@Composable
fun AdaptiveControlRail(
  state: MediaPlaybackState,
  isExpandedTablet: Boolean,
  onHomeClick: () -> Unit,
  onYouTubeMusicClick: () -> Unit,
  onOpenOptions: () -> Unit,
) {
  val isMusicMode = state.currentUrl.contains("music.youtube.com", ignoreCase = true)
  val railWidth = if (isExpandedTablet) 76.dp else 66.dp

  Surface(
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 4.dp,
    modifier = Modifier.fillMaxHeight(),
  ) {
    Row(modifier = Modifier.fillMaxHeight()) {
      BoxWithConstraints(
        modifier =
          Modifier
            .windowInsetsPadding(
              WindowInsets.safeDrawing.only(
                WindowInsetsSides.Start + WindowInsetsSides.Vertical,
              ),
            )
            .width(railWidth)
            .fillMaxHeight(),
      ) {
        val compactHeight = maxHeight < 420.dp
        val outerVerticalPadding = if (compactHeight) 8.dp else 14.dp

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.SpaceBetween,
          modifier =
            Modifier
              .fillMaxWidth()
              .heightIn(min = maxHeight)
              .verticalScroll(rememberScrollState())
              .padding(vertical = outerVerticalPadding, horizontal = 6.dp),
        ) {
          // Top Brand + Opposite Platform Original Logo Switcher
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compactHeight) 10.dp else 14.dp),
          ) {
            BrandHomeButton(
              isMusicMode = isMusicMode,
              size = if (compactHeight) 36.dp else 40.dp,
              onHomeClick = onHomeClick,
              onYouTubeMusicClick = onYouTubeMusicClick,
            )

            PlatformLogoSwitcher(
              isMusicMode = isMusicMode,
              size = if (compactHeight) 40.dp else 46.dp,
              onSwitchToYouTube = onHomeClick,
              onSwitchToYouTubeMusic = onYouTubeMusicClick,
            )
          }

          // Bottom Settings Action
          AdaptiveRailAction(
            onClick = onOpenOptions,
            enabled = true,
            size = if (compactHeight) 40.dp else 44.dp,
            testTag = "options_button",
          ) {
            Icon(
              imageVector = Icons.Rounded.Tune,
              contentDescription = stringResource(R.string.cd_more_options),
              tint = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.size(22.dp),
            )
          }
        }
      }

      VerticalDivider(
        thickness = 0.75.dp,
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
      )
    }
  }
}

@Composable
private fun AdaptiveRailAction(
  onClick: () -> Unit,
  enabled: Boolean,
  size: Dp,
  testTag: String,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  Box(
    contentAlignment = Alignment.Center,
    modifier =
      modifier
        .height(size)
        .widthIn(min = size)
        .clip(CircleShape)
        .clickable(enabled = enabled, onClick = onClick)
        .testTag(testTag),
  ) {
    content()
  }
}

@Composable
private fun BrandHomeButton(
  isMusicMode: Boolean,
  size: Dp,
  onHomeClick: () -> Unit,
  onYouTubeMusicClick: () -> Unit,
) {
  Box(
    contentAlignment = Alignment.Center,
    modifier =
      Modifier
        .size(size)
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(12.dp))
        .background(
          Brush.linearGradient(listOf(CrimsonPrimary, CoralSecondary)),
        )
        .border(
          width = 0.75.dp,
          color = Color.White.copy(alpha = 0.22f),
          shape = RoundedCornerShape(12.dp),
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
      modifier = Modifier.size(if (size < 38.dp) 18.dp else 20.dp),
    )
  }
}

@Composable
private fun PlatformLogoSwitcher(
  isMusicMode: Boolean,
  size: Dp,
  onSwitchToYouTube: () -> Unit,
  onSwitchToYouTubeMusic: () -> Unit,
) {
  Box(
    contentAlignment = Alignment.Center,
    modifier =
      Modifier
        .size(size)
        .minimumInteractiveComponentSize()
        .clip(CircleShape)
        .clickable {
          if (isMusicMode) onSwitchToYouTube() else onSwitchToYouTubeMusic()
        }
        .testTag(if (isMusicMode) "tab_youtube" else "tab_yt_music"),
  ) {
    AnimatedContent(
      targetState = isMusicMode,
      transitionSpec = { fadeIn() togetherWith fadeOut() },
      label = "platform_logo_switch",
    ) { music ->
      if (music) {
        Image(
          painter = painterResource(R.drawable.ic_youtube_logo),
          contentDescription = "Switch to YouTube",
          contentScale = ContentScale.Fit,
          modifier = Modifier.width(34.dp).height(24.dp),
        )
      } else {
        Image(
          painter = painterResource(R.drawable.ic_youtube_music_logo),
          contentDescription = "Switch to YouTube Music",
          contentScale = ContentScale.Fit,
          modifier = Modifier.size(28.dp),
        )
      }
    }
  }
}

@Composable
fun NotificationPermissionBanner(
  onAllowClick: () -> Unit,
  onDismissClick: () -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.primaryContainer,
    modifier = Modifier.fillMaxWidth(),
  ) {
    BoxWithConstraints(
      contentAlignment = Alignment.Center,
      modifier = Modifier.fillMaxWidth(),
    ) {
      val wideBanner = maxWidth >= 520.dp
      if (wideBanner) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier =
            Modifier
              .widthIn(max = 820.dp)
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
          BannerMessageBlock(
            icon = Icons.Rounded.NotificationsActive,
            iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
            title = stringResource(R.string.notif_permission_title),
            description = stringResource(R.string.notif_permission_desc),
            titleColor = MaterialTheme.colorScheme.onPrimaryContainer,
            descriptionColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f),
            modifier = Modifier.weight(1f).padding(end = 12.dp),
          )
          BannerActionButtons(
            dismissText = stringResource(R.string.notif_permission_dismiss),
            dismissColor = MaterialTheme.colorScheme.onPrimaryContainer,
            confirmText = stringResource(R.string.notif_permission_allow),
            confirmTestTag = "allow_notifications_button",
            onDismissClick = onDismissClick,
            onConfirmClick = onAllowClick,
          )
        }
      } else {
        Column(
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
          BannerMessageBlock(
            icon = Icons.Rounded.NotificationsActive,
            iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
            title = stringResource(R.string.notif_permission_title),
            description = stringResource(R.string.notif_permission_desc),
            titleColor = MaterialTheme.colorScheme.onPrimaryContainer,
            descriptionColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f),
            modifier = Modifier.fillMaxWidth(),
          )
          Row(
            horizontalArrangement = Arrangement.End,
            modifier = Modifier.fillMaxWidth(),
          ) {
            BannerActionButtons(
              dismissText = stringResource(R.string.notif_permission_dismiss),
              dismissColor = MaterialTheme.colorScheme.onPrimaryContainer,
              confirmText = stringResource(R.string.notif_permission_allow),
              confirmTestTag = "allow_notifications_button",
              onDismissClick = onDismissClick,
              onConfirmClick = onAllowClick,
            )
          }
        }
      }
    }
  }
}

@Composable
fun BotCheckNoticeBanner(
  onSignInClick: () -> Unit,
  onDismissClick: () -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    modifier = Modifier.fillMaxWidth(),
  ) {
    BoxWithConstraints(
      contentAlignment = Alignment.Center,
      modifier = Modifier.fillMaxWidth(),
    ) {
      val wideBanner = maxWidth >= 520.dp
      if (wideBanner) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier =
            Modifier
              .widthIn(max = 820.dp)
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
          BannerMessageBlock(
            icon = Icons.Rounded.Security,
            iconTint = CrimsonPrimary,
            title = stringResource(R.string.bot_check_title),
            description = stringResource(R.string.bot_check_desc),
            titleColor = MaterialTheme.colorScheme.onSurface,
            descriptionColor = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f).padding(end = 12.dp),
          )
          BannerActionButtons(
            dismissText = stringResource(R.string.notif_permission_dismiss),
            dismissColor = MaterialTheme.colorScheme.onSurfaceVariant,
            confirmText = stringResource(R.string.bot_check_sign_in),
            confirmTestTag = "bot_check_sign_in_button",
            onDismissClick = onDismissClick,
            onConfirmClick = onSignInClick,
          )
        }
      } else {
        Column(
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
          BannerMessageBlock(
            icon = Icons.Rounded.Security,
            iconTint = CrimsonPrimary,
            title = stringResource(R.string.bot_check_title),
            description = stringResource(R.string.bot_check_desc),
            titleColor = MaterialTheme.colorScheme.onSurface,
            descriptionColor = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
          )
          Row(
            horizontalArrangement = Arrangement.End,
            modifier = Modifier.fillMaxWidth(),
          ) {
            BannerActionButtons(
              dismissText = stringResource(R.string.notif_permission_dismiss),
              dismissColor = MaterialTheme.colorScheme.onSurfaceVariant,
              confirmText = stringResource(R.string.bot_check_sign_in),
              confirmTestTag = "bot_check_sign_in_button",
              onDismissClick = onDismissClick,
              onConfirmClick = onSignInClick,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun BannerMessageBlock(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  iconTint: Color,
  title: String,
  description: String,
  titleColor: Color,
  descriptionColor: Color,
  modifier: Modifier = Modifier,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = modifier,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = iconTint,
      modifier = Modifier.size(20.dp),
    )
    Spacer(modifier = Modifier.width(10.dp))
    Column {
      Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = titleColor,
      )
      Text(
        text = description,
        style = MaterialTheme.typography.bodySmall,
        color = descriptionColor,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun BannerActionButtons(
  dismissText: String,
  dismissColor: Color,
  confirmText: String,
  confirmTestTag: String,
  onDismissClick: () -> Unit,
  onConfirmClick: () -> Unit,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    TextButton(onClick = onDismissClick) {
      Text(text = dismissText, color = dismissColor)
    }
    Button(
      onClick = onConfirmClick,
      colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
      modifier = Modifier.testTag(confirmTestTag),
    ) {
      Text(text = confirmText)
    }
  }
}

