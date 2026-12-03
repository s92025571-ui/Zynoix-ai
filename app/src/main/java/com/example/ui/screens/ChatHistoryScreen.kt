package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.localization.LocalAppStrings
import com.example.ui.components.CyberBackground
import com.example.ui.components.CyberTopBar
import com.example.ui.components.GlassCard
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.CyanSoft
import com.example.ui.theme.CyberError
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.ChatViewModel
import java.text.DateFormat
import java.util.Date

@Composable
fun ChatHistoryScreen(
  viewModel: ChatViewModel,
  onNavigateBack: () -> Unit,
  onOpenConversation: (Long) -> Unit,
) {
  val strings = LocalAppStrings.current
  val conversations by viewModel.conversations.collectAsStateWithLifecycle()
  var showClearDialog by remember { mutableStateOf(false) }

  CyberBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        CyberTopBar(
          title = strings.chatHistoryTitle,
          onNavigationClick = onNavigateBack,
          actions = {
            if (conversations.isNotEmpty()) {
              IconButton(
                onClick = { showClearDialog = true },
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("clear_all_history_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.DeleteSweep,
                  contentDescription = strings.clearAllHistory,
                  tint = CyberError,
                )
              }
            }
          },
        )
      },
    ) { innerPadding ->
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
          .navigationBarsPadding()
          .testTag("chat_history_screen"),
      ) {
        GlassCard(
          cornerRadius = 14.dp,
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Default.Lock, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(16.dp))
            Text(
              text = strings.localOnlyHistoryNotice,
              style = MaterialTheme.typography.bodySmall,
              color = CyanSoft,
            )
          }
        }

        if (conversations.isEmpty()) {
          Column(
            modifier = Modifier
              .fillMaxSize()
              .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = Icons.Default.History,
              contentDescription = null,
              tint = CyanNeon.copy(alpha = 0.6f),
              modifier = Modifier.size(64.dp),
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
              text = strings.noChatHistoryTitle,
              style = MaterialTheme.typography.titleLarge,
              color = TextPrimary,
              textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = strings.noChatHistoryDesc,
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
              textAlign = TextAlign.Center,
            )
          }
        } else {
          LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
          ) {
            items(conversations, key = { it.id }) { conv ->
              val formattedDate = remember(conv.updatedAt) {
                DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                  .format(Date(conv.updatedAt))
              }
              GlassCard(
                onClick = { onOpenConversation(conv.id) },
                glowBorder = false,
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("history_item_${conv.id}"),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.Chat,
                    contentDescription = null,
                    tint = CyanNeon,
                    modifier = Modifier.size(24.dp),
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = conv.title,
                      style = MaterialTheme.typography.titleMedium,
                      color = TextPrimary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    if (conv.preview.isNotBlank()) {
                      Text(
                        text = conv.preview,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                      text = "$formattedDate • ${conv.messageCount} ${strings.messagesCountSuffix}",
                      style = MaterialTheme.typography.labelSmall,
                      color = TextMuted,
                    )
                  }
                  IconButton(
                    onClick = { viewModel.deleteConversation(conv.id) },
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .testTag("delete_history_${conv.id}"),
                  ) {
                    Icon(
                      imageVector = Icons.Default.Delete,
                      contentDescription = strings.deleteConversation,
                      tint = CyberError,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showClearDialog) {
    AlertDialog(
      onDismissRequest = { showClearDialog = false },
      containerColor = SurfaceNavy,
      titleContentColor = TextPrimary,
      textContentColor = TextSecondary,
      title = { Text(strings.clearHistoryConfirmTitle) },
      text = { Text(strings.clearHistoryConfirmBody) },
      confirmButton = {
        TextButton(
          onClick = {
            showClearDialog = false
            viewModel.clearAllHistory()
          },
        ) {
          Text(strings.confirm, color = CyberError)
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearDialog = false }) {
          Text(strings.cancel, color = CyanSoft)
        }
      },
    )
  }
}
