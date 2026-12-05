package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.browser.JsDialogRequest
import com.example.data.AppThemeMode
import com.example.media.MediaPlaybackState
import com.example.ui.theme.CrimsonPrimary

@Composable
fun BrowserOptionsSheetContent(
  state: MediaPlaybackState,
  onSelectThemeMode: (AppThemeMode) -> Unit,
  onToggleAdBlock: (Boolean) -> Unit,
) {
  val context = LocalContext.current

  Box(
    contentAlignment = Alignment.TopCenter,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier =
        Modifier
          .widthIn(max = 560.dp)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .windowInsetsPadding(
            WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
          )
          .padding(horizontal = 20.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = "Settings",
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(horizontal = 4.dp),
      )

      SectionMicroLabel(text = "THEME")

      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier =
          Modifier
            .fillMaxWidth()
            .border(
              width = 0.75.dp,
              color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
              shape = MaterialTheme.shapes.medium,
            ),
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth().padding(12.dp),
        ) {
          ThemeChoiceButton(
            label = "Light",
            icon = Icons.Rounded.LightMode,
            selected = state.themeMode == AppThemeMode.LIGHT,
            onClick = { onSelectThemeMode(AppThemeMode.LIGHT) },
            modifier = Modifier.weight(1f).testTag("theme_light_button"),
          )
          ThemeChoiceButton(
            label = "Dark",
            icon = Icons.Rounded.DarkMode,
            selected = state.themeMode == AppThemeMode.DARK,
            onClick = { onSelectThemeMode(AppThemeMode.DARK) },
            modifier = Modifier.weight(1f).testTag("theme_dark_button"),
          )
          ThemeChoiceButton(
            label = "System",
            icon = Icons.Rounded.BrightnessAuto,
            selected = state.themeMode == AppThemeMode.SYSTEM,
            onClick = { onSelectThemeMode(AppThemeMode.SYSTEM) },
            modifier = Modifier.weight(1f).testTag("theme_system_button"),
          )
        }
      }

      SectionMicroLabel(text = "PRIVACY")

      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier =
          Modifier
            .fillMaxWidth()
            .border(
              width = 0.75.dp,
              color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
              shape = MaterialTheme.shapes.medium,
            ),
      ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
          OptionSwitchRow(
            icon = Icons.Rounded.Shield,
            title = stringResource(R.string.ad_block_title),
            subtitle = stringResource(R.string.ad_block_subtitle),
            checked = state.adBlockEnabled,
            onCheckedChange = onToggleAdBlock,
            testTag = "switch_ad_block",
          )
        }
      }

      SectionMicroLabel(text = "DEVELOPER")

      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier =
          Modifier
            .fillMaxWidth()
            .border(
              width = 0.75.dp,
              color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
              shape = MaterialTheme.shapes.medium,
            )
            .testTag("developer_info_card"),
      ) {
        Column(
          verticalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier
                  .size(36.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(MaterialTheme.colorScheme.surface),
            ) {
              Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
            }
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
                .clip(RoundedCornerShape(10.dp))
                .clickable {
                  runCatching {
                    context.startActivity(
                      Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:aakashgupta2054@gmail.com")),
                    )
                  }
                }
                .padding(vertical = 2.dp),
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier
                  .size(36.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(MaterialTheme.colorScheme.surface),
            ) {
              Icon(
                imageVector = Icons.Rounded.Email,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Email",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "aakashgupta2054@gmail.com",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
              contentDescription = "Send email",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(17.dp),
            )
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable {
                  runCatching {
                    context.startActivity(
                      Intent(Intent.ACTION_VIEW, Uri.parse("https://www.instagram.com/subh_2054/")),
                    )
                  }
                }
                .padding(vertical = 2.dp)
                .testTag("developer_instagram_link"),
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier
                  .size(36.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(MaterialTheme.colorScheme.surface),
            ) {
              Image(
                painter = painterResource(R.drawable.ic_instagram_logo),
                contentDescription = "Instagram logo",
                modifier = Modifier.size(22.dp),
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Instagram",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "Follow on Instagram",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
              contentDescription = "Open Instagram",
              tint = CrimsonPrimary,
              modifier = Modifier.size(17.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))
    }
  }
}

@Composable
private fun SectionMicroLabel(text: String) {
  Text(
    text = text,
    style = MaterialTheme.typography.labelSmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = Modifier.padding(horizontal = 4.dp),
  )
}

@Composable
private fun ThemeChoiceButton(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val containerColor by animateColorAsState(
    targetValue = if (selected) CrimsonPrimary else MaterialTheme.colorScheme.surface,
    label = "theme_choice_bg",
  )
  val contentColor by animateColorAsState(
    targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
    label = "theme_choice_fg",
  )

  Surface(
    shape = RoundedCornerShape(12.dp),
    color = containerColor,
    modifier =
      modifier
        .clip(RoundedCornerShape(12.dp))
        .border(
          width = 1.dp,
          color =
            if (selected) CrimsonPrimary
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
          shape = RoundedCornerShape(12.dp),
        )
        .clickable(onClick = onClick),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(19.dp),
      )
      Spacer(modifier = Modifier.height(5.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        color = contentColor,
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
        .clip(RoundedCornerShape(12.dp))
        .clickable { onCheckedChange(!checked) }
        .padding(vertical = 10.dp),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier =
        Modifier
          .size(36.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(
            if (checked) CrimsonPrimary.copy(alpha = 0.14f)
            else MaterialTheme.colorScheme.surface,
          ),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (checked) CrimsonPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
    }
    Spacer(modifier = Modifier.width(12.dp))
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
    Spacer(modifier = Modifier.width(8.dp))
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
    )
  }
}

@Composable
fun JsBridgeDialog(
  request: JsDialogRequest,
  onConfirm: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var promptValue by remember(request) { mutableStateOf(request.defaultValue) }
  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(24.dp),
    containerColor = MaterialTheme.colorScheme.surface,
    title = {
      Text(
        text = request.title,
        style = MaterialTheme.typography.titleMedium,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (request.message.isNotBlank()) {
          Text(
            text = request.message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (request.isPrompt) {
          OutlinedTextField(
            value = promptValue,
            onValueChange = { promptValue = it },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    },
    confirmButton = {
      TextButton(onClick = { onConfirm(promptValue) }) {
        Text("OK", color = CrimsonPrimary)
      }
    },
    dismissButton =
      if (request.isConfirm || request.isPrompt) {
        { TextButton(onClick = onDismiss) { Text("Cancel") } }
      } else {
        null
      },
  )
}
