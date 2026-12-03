package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.localization.AppLanguage
import com.example.localization.LocalAppStrings
import com.example.ui.components.CyberBackground
import com.example.ui.components.CyberTopBar
import com.example.ui.components.GlassCard
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.CyanSoft
import com.example.ui.theme.CyberError
import com.example.ui.theme.CyberSuccess
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassBorderBlue
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.SettingsViewModel

@Composable
fun SettingsScreen(
  viewModel: SettingsViewModel,
  isFirebaseConfigured: Boolean,
  appCheckProviderName: String,
  onNavigateBack: () -> Unit,
  onOpenApiKeyManagement: () -> Unit,
  onOpenAbout: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val selectedLang by viewModel.selectedLanguage.collectAsStateWithLifecycle()
  val maskedKey by viewModel.maskedApiKey.collectAsStateWithLifecycle()
  val context = LocalContext.current
  var showClearDialog by remember { mutableStateOf(false) }

  CyberBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        CyberTopBar(
          title = strings.settingsTitle,
          onNavigationClick = onNavigateBack,
        )
      },
    ) { innerPadding ->
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
          .navigationBarsPadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 16.dp)
          .widthIn(max = 640.dp)
          .align(Alignment.TopCenter)
          .testTag("settings_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // 1. API Key Management
        GlassCard(
          onClick = onOpenApiKeyManagement,
          glowBorder = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_api_key_item"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Icon(Icons.Default.Key, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(26.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(text = strings.apiKeySection, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
              Text(
                text = maskedKey ?: strings.manageApiKeySubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = CyanSoft,
              )
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextSecondary)
          }
        }

        // 2. Language Selection (English, Urdu, Roman Urdu)
        GlassCard(glowBorder = false) {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(Icons.Default.Language, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(22.dp))
              Text(text = strings.languageSection, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              AppLanguage.entries.forEach { lang ->
                val active = selectedLang == lang
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (active) ElectricBlue.copy(alpha = 0.28f) else SurfaceNavy)
                    .border(
                      width = 1.dp,
                      color = if (active) CyanNeon else GlassBorderBlue,
                      shape = RoundedCornerShape(12.dp),
                    )
                    .clickable { viewModel.setLanguage(lang) }
                    .padding(vertical = 12.dp, horizontal = 8.dp)
                    .testTag("language_option_${lang.code}"),
                  contentAlignment = Alignment.Center,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    if (active) {
                      Icon(Icons.Default.CheckCircle, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(15.dp))
                    }
                    Text(
                      text = lang.displayName,
                      style = MaterialTheme.typography.labelMedium,
                      color = if (active) CyanSoft else TextSecondary,
                    )
                  }
                }
              }
            }
          }
        }

        // 3. Clear Chat History
        GlassCard(
          onClick = { showClearDialog = true },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_clear_history_item"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = CyberError, modifier = Modifier.size(26.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(text = strings.clearAllHistory, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
              Text(text = strings.clearHistorySubtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
          }
        }

        // 4. About ZYNEX AI
        GlassCard(
          onClick = onOpenAbout,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_about_item"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Icon(Icons.Default.Info, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(26.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(text = strings.aboutTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
              Text(text = strings.developerName, style = MaterialTheme.typography.bodySmall, color = CyanSoft)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextSecondary)
          }
        }

        // 5. Firebase & App Check Status
        GlassCard {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = if (isFirebaseConfigured) Icons.Default.CloudQueue else Icons.Default.CloudOff,
                contentDescription = null,
                tint = if (isFirebaseConfigured) CyberSuccess else CyanSoft,
                modifier = Modifier.size(22.dp),
              )
              Text(text = strings.firebaseStatusTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }
            Text(
              text = if (isFirebaseConfigured) strings.firebaseConfigured else strings.firebaseNotConfigured,
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary,
            )
            Text(
              text = "${strings.appCheckStatusLabel}: $appCheckProviderName",
              style = MaterialTheme.typography.labelSmall,
              color = CyanSoft,
            )
          }
        }

        // 6. Privacy and Security Information
        GlassCard {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(Icons.Default.Security, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(22.dp))
              Text(text = strings.privacySecurityTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }
            Text(
              text = strings.privacySecurityBody,
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = strings.freeTierQuotaNotice,
              style = MaterialTheme.typography.bodySmall,
              color = TextMuted,
            )
          }
        }

        // 7. App Version
        GlassCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(Icons.Default.Verified, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(22.dp))
            Text(
              text = strings.appVersionLabel,
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
              modifier = Modifier.weight(1f),
            )
            Text(
              text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
              style = MaterialTheme.typography.labelMedium,
              color = CyanSoft,
            )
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
            viewModel.clearAllChatHistory()
            Toast.makeText(context, strings.clearAllHistory, Toast.LENGTH_SHORT).show()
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
