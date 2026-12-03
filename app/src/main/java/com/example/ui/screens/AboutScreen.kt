package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.localization.LocalAppStrings
import com.example.ui.components.CyberBackground
import com.example.ui.components.CyberOrb
import com.example.ui.components.CyberTopBar
import com.example.ui.components.GlassCard
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.CyanSoft
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AboutScreen(
  onNavigateBack: () -> Unit,
) {
  val strings = LocalAppStrings.current

  CyberBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        CyberTopBar(
          title = strings.aboutTitle,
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
          .testTag("about_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        GlassCard(glowBorder = true) {
          Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            CyberOrb(size = 96.dp, isActive = true)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text = strings.appName,
              style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
              color = TextPrimary,
            )
            Text(
              text = "${strings.appVersionLabel}: v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
              style = MaterialTheme.typography.labelMedium,
              color = CyanSoft,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text = strings.aboutIntro,
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
              textAlign = TextAlign.Center,
            )
          }
        }

        // Developer Info (strictly no invented email/website/phone)
        GlassCard {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(Icons.Default.Person, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(26.dp))
            Column {
              Text(text = strings.developerLabel, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
              Text(
                text = strings.developerName,
                style = MaterialTheme.typography.titleMedium,
                color = CyanSoft,
              )
            }
          }
        }

        // Features
        GlassCard {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(22.dp))
              Text(text = strings.aboutFeaturesTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }
            Text(text = strings.aboutFeaturesList, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
          }
        }

        // Free-Only Policy
        GlassCard {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(Icons.Default.Shield, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(22.dp))
              Text(text = strings.aboutFreePolicyTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }
            Text(text = strings.aboutFreePolicyBody, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
          }
        }

        // Privacy & Security
        GlassCard {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(Icons.Default.Security, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(22.dp))
              Text(text = strings.privacySecurityTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }
            Text(text = strings.privacySecurityBody, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
          }
        }
      }
    }
  }
}
