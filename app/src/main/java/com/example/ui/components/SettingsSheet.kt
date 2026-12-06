package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.browser.JsDialogRequest
import com.example.ui.theme.CrimsonPrimary

@Composable
fun DeveloperInfoPopupMenu(
  expanded: Boolean,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val primaryTextColor = Color(0xFF18181C)
  val secondaryTextColor = Color(0xFF5F6368)
  val dividerColor = Color(0xFFEAECEF)

  DropdownMenu(
    expanded = expanded,
    onDismissRequest = onDismiss,
    containerColor = Color.White,
    shape = RoundedCornerShape(12.dp),
    tonalElevation = 0.dp,
    shadowElevation = 6.dp,
    modifier = Modifier.widthIn(min = 196.dp, max = 220.dp).testTag("developer_info_card"),
  ) {
    Column(
      verticalArrangement = Arrangement.spacedBy(4.dp),
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 2.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Person,
          contentDescription = null,
          tint = secondaryTextColor,
          modifier = Modifier.size(15.dp),
        )
        Spacer(modifier = Modifier.width(7.dp))
        Column {
          Text(
            text = "Aakash Gupta",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = primaryTextColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "Developer",
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            lineHeight = 12.sp,
            color = secondaryTextColor,
            maxLines = 1,
          )
        }
      }

      HorizontalDivider(color = dividerColor, thickness = 0.75.dp)

      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .clickable {
              onDismiss()
              runCatching {
                context.startActivity(
                  Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:aakashgupta2054@gmail.com")),
                )
              }
            }
            .padding(vertical = 3.dp)
            .testTag("developer_email_link"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Email,
          contentDescription = null,
          tint = secondaryTextColor,
          modifier = Modifier.size(15.dp),
        )
        Spacer(modifier = Modifier.width(7.dp))
        Text(
          text = "aakashgupta2054@gmail.com",
          style = MaterialTheme.typography.labelSmall,
          color = primaryTextColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
      }

      HorizontalDivider(color = dividerColor, thickness = 0.75.dp)

      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .clickable {
              onDismiss()
              runCatching {
                context.startActivity(
                  Intent(Intent.ACTION_VIEW, Uri.parse("https://www.instagram.com/subh_2054/")),
                )
              }
            }
            .padding(vertical = 3.dp)
            .testTag("developer_instagram_link"),
      ) {
        Image(
          painter = painterResource(R.drawable.ic_instagram_logo),
          contentDescription = "Instagram logo",
          modifier = Modifier.size(15.dp),
        )
        Spacer(modifier = Modifier.width(7.dp))
        Text(
          text = "Follow on Instagram",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Medium,
          color = primaryTextColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
          contentDescription = "Open Instagram",
          tint = CrimsonPrimary,
          modifier = Modifier.size(13.dp),
        )
      }
    }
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
