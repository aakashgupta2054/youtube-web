package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SmartDisplay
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
              horizontal = if (isUltraCompact) 8.dp else 12.dp,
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
          horizontalArrangement = Arrangement.spacedBy(if (isUltraCompact) 4.dp else 8.dp),
        ) {
          PlatformSwitchChip(
            isMusicMode = isMusicMode,
            isUltraCompact = isUltraCompact,
            onSwitchToYouTube = onHomeClick,
            onSwitchToYouTubeMusic = onYouTubeMusicClick,
          )

          IconButton(
            onClick = onOpenOptions,
            modifier =
              Modifier
                .size(if (isUltraCompact) 40.dp else 44.dp)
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
fun BottomControlDock(
  state: MediaPlaybackState,
  isUltraCompact: Boolean,
  onBack: () -> Unit,
  onForward: () -> Unit,
  onReloadOrStop: () -> Unit,
  onPrevious: () -> Unit,
  onPlayPause: () -> Unit,
  onNext: () -> Unit,
) {
  val playbackFraction by animateFloatAsState(
    targetValue =
      if (state.hasVideo && state.durationMs > 0) {
        (state.currentPositionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
      } else {
        0f
      },
    label = "playback_progress",
  )

  Surface(
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 6.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier =
        Modifier.windowInsetsPadding(
          WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
        ),
    ) {
      if (state.hasVideo && state.durationMs > 0) {
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .height(2.5.dp)
              .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        ) {
          Box(
            modifier =
              Modifier
                .fillMaxWidth(playbackFraction)
                .height(2.5.dp)
                .background(CrimsonPrimary),
          )
        }
      } else {
        HorizontalDivider(
          thickness = 0.75.dp,
          color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
        )
      }

      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val narrow = isUltraCompact || maxWidth < 360.dp
        val veryNarrow = maxWidth < 310.dp
        val navSlotWidth =
          when {
            veryNarrow -> 34.dp
            narrow -> 40.dp
            else -> 44.dp
          }
        val mediaSlotWidth =
          when {
            veryNarrow -> 34.dp
            narrow -> 38.dp
            else -> 44.dp
          }
        val playButtonSize =
          when {
            veryNarrow -> 34.dp
            narrow -> 38.dp
            else -> 42.dp
          }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier =
            Modifier
              .fillMaxWidth()
              .padding(
                horizontal = if (narrow) 4.dp else 10.dp,
                vertical = if (narrow) 4.dp else 6.dp,
              ),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            AdaptiveIconAction(
              onClick = onBack,
              enabled = state.canGoBack,
              width = navSlotWidth,
              testTag = "nav_back_button",
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
                tint =
                  if (state.canGoBack) MaterialTheme.colorScheme.onSurface
                  else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.size(if (veryNarrow) 20.dp else 22.dp),
              )
            }

            AdaptiveIconAction(
              onClick = onForward,
              enabled = state.canGoForward,
              width = navSlotWidth,
              testTag = "nav_forward_button",
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = stringResource(R.string.cd_forward),
                tint =
                  if (state.canGoForward) MaterialTheme.colorScheme.onSurface
                  else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.size(if (veryNarrow) 20.dp else 22.dp),
              )
            }

            AdaptiveIconAction(
              onClick = onReloadOrStop,
              enabled = true,
              width = navSlotWidth,
              testTag = "reload_button",
            ) {
              Icon(
                imageVector = if (state.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                contentDescription =
                  if (state.isLoading) stringResource(R.string.cd_stop_loading)
                  else stringResource(R.string.cd_reload),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(if (veryNarrow) 20.dp else 22.dp),
              )
            }
          }

          Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier =
              Modifier.border(
                width = 0.75.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                shape = RoundedCornerShape(26.dp),
              ),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(if (narrow) 2.dp else 4.dp),
              modifier = Modifier.padding(horizontal = if (narrow) 4.dp else 6.dp, vertical = 3.dp),
            ) {
              AdaptiveIconAction(
                onClick = onPrevious,
                enabled = true,
                width = mediaSlotWidth,
                testTag = "media_prev_button",
              ) {
                Icon(
                  imageVector = Icons.Rounded.SkipPrevious,
                  contentDescription = stringResource(R.string.cd_previous_track),
                  tint = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.size(if (veryNarrow) 20.dp else 22.dp),
                )
              }

              Box(
                contentAlignment = Alignment.Center,
                modifier =
                  Modifier
                    .size(playButtonSize)
                    .heightIn(min = 44.dp)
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
                  modifier = Modifier.size(if (veryNarrow) 20.dp else 22.dp),
                )
              }

              AdaptiveIconAction(
                onClick = onNext,
                enabled = true,
                width = mediaSlotWidth,
                testTag = "media_next_button",
              ) {
                Icon(
                  imageVector = Icons.Rounded.SkipNext,
                  contentDescription = stringResource(R.string.cd_next_track),
                  tint = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.size(if (veryNarrow) 20.dp else 22.dp),
                )
              }
            }
          }
        }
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
  onBack: () -> Unit,
  onForward: () -> Unit,
  onReloadOrStop: () -> Unit,
  onPrevious: () -> Unit,
  onPlayPause: () -> Unit,
  onNext: () -> Unit,
  onOpenOptions: () -> Unit,
) {
  val isMusicMode = state.currentUrl.contains("music.youtube.com", ignoreCase = true)
  val railWidth = if (isExpandedTablet) 88.dp else 76.dp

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
        val compactHeight = maxHeight < 480.dp
        val outerVerticalPadding = if (compactHeight) 6.dp else 10.dp
        val sectionSpacing = if (compactHeight) 4.dp else 10.dp
        val mediaSlotHeight = if (compactHeight) 34.dp else 40.dp
        val playSize = if (compactHeight) 36.dp else 42.dp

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
          // Top Brand + Opposite Platform Switcher
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compactHeight) 6.dp else 10.dp),
          ) {
            BrandHomeButton(
              isMusicMode = isMusicMode,
              size = if (compactHeight) 36.dp else 40.dp,
              onHomeClick = onHomeClick,
              onYouTubeMusicClick = onYouTubeMusicClick,
            )

            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .border(
                    width = 0.75.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(14.dp),
                  )
                  .clickable {
                    if (isMusicMode) onHomeClick() else onYouTubeMusicClick()
                  }
                  .testTag(if (isMusicMode) "tab_youtube" else "tab_yt_music"),
            ) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = if (compactHeight) 5.dp else 7.dp),
              ) {
                Icon(
                  imageVector =
                    if (isMusicMode) Icons.Rounded.SmartDisplay else Icons.Rounded.LibraryMusic,
                  contentDescription = if (isMusicMode) "YouTube" else "YT Music",
                  tint = CrimsonPrimary,
                  modifier = Modifier.size(17.dp),
                )
                Text(
                  text = if (isMusicMode) "YouTube" else "Music",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }

          // Center Media Capsule + Browser Navigation
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(sectionSpacing),
            modifier = Modifier.padding(vertical = if (compactHeight) 4.dp else 8.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(24.dp),
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
              modifier =
                Modifier.border(
                  width = 0.75.dp,
                  color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                  shape = RoundedCornerShape(24.dp),
                ),
            ) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.padding(vertical = if (compactHeight) 4.dp else 6.dp, horizontal = 5.dp),
              ) {
                AdaptiveRailAction(
                  onClick = onPrevious,
                  enabled = true,
                  size = mediaSlotHeight,
                  testTag = "media_prev_button",
                ) {
                  Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = stringResource(R.string.cd_previous_track),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                  )
                }

                Box(
                  contentAlignment = Alignment.Center,
                  modifier =
                    Modifier
                      .size(playSize)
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
                    modifier = Modifier.size(if (compactHeight) 20.dp else 22.dp),
                  )
                }

                AdaptiveRailAction(
                  onClick = onNext,
                  enabled = true,
                  size = mediaSlotHeight,
                  testTag = "media_next_button",
                ) {
                  Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = stringResource(R.string.cd_next_track),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
            }

            Row(
              horizontalArrangement = Arrangement.spacedBy(2.dp),
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.fillMaxWidth(),
            ) {
              AdaptiveRailAction(
                onClick = onBack,
                enabled = state.canGoBack,
                size = 36.dp,
                modifier = Modifier.weight(1f),
                testTag = "nav_back_button",
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                  contentDescription = stringResource(R.string.cd_back),
                  tint =
                    if (state.canGoBack) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                  modifier = Modifier.size(18.dp),
                )
              }

              AdaptiveRailAction(
                onClick = onForward,
                enabled = state.canGoForward,
                size = 36.dp,
                modifier = Modifier.weight(1f),
                testTag = "nav_forward_button",
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                  contentDescription = stringResource(R.string.cd_forward),
                  tint =
                    if (state.canGoForward) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                  modifier = Modifier.size(18.dp),
                )
              }
            }

            AdaptiveRailAction(
              onClick = onReloadOrStop,
              enabled = true,
              size = if (compactHeight) 34.dp else 38.dp,
              testTag = "reload_button",
            ) {
              Icon(
                imageVector = if (state.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                contentDescription =
                  if (state.isLoading) stringResource(R.string.cd_stop_loading)
                  else stringResource(R.string.cd_reload),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp),
              )
            }
          }

          // Bottom Settings Action
          AdaptiveRailAction(
            onClick = onOpenOptions,
            enabled = true,
            size = if (compactHeight) 38.dp else 44.dp,
            testTag = "options_button",
          ) {
            Icon(
              imageVector = Icons.Rounded.Tune,
              contentDescription = stringResource(R.string.cd_more_options),
              tint = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.size(21.dp),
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
private fun AdaptiveIconAction(
  onClick: () -> Unit,
  enabled: Boolean,
  width: Dp,
  testTag: String,
  content: @Composable () -> Unit,
) {
  Box(
    contentAlignment = Alignment.Center,
    modifier =
      Modifier
        .width(width)
        .height(44.dp)
        .clip(CircleShape)
        .clickable(enabled = enabled, onClick = onClick)
        .testTag(testTag),
  ) {
    content()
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
private fun PlatformSwitchChip(
  isMusicMode: Boolean,
  isUltraCompact: Boolean,
  onSwitchToYouTube: () -> Unit,
  onSwitchToYouTubeMusic: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    modifier =
      Modifier
        .clip(RoundedCornerShape(20.dp))
        .border(
          width = 0.9.dp,
          color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
          shape = RoundedCornerShape(20.dp),
        )
        .clickable {
          if (isMusicMode) onSwitchToYouTube() else onSwitchToYouTubeMusic()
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
        horizontalArrangement = Arrangement.spacedBy(if (isUltraCompact) 4.dp else 6.dp),
        modifier =
          Modifier.padding(
            start = if (isUltraCompact) 10.dp else 12.dp,
            end = if (isUltraCompact) 11.dp else 14.dp,
            top = if (isUltraCompact) 7.dp else 8.dp,
            bottom = if (isUltraCompact) 7.dp else 8.dp,
          ),
      ) {
        Icon(
          imageVector =
            if (music) Icons.Rounded.SmartDisplay else Icons.Rounded.LibraryMusic,
          contentDescription = null,
          tint = CrimsonPrimary,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = if (music) "YouTube" else "YT Music",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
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

