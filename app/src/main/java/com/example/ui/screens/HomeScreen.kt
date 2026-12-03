package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.localization.LocalAppStrings
import com.example.ui.components.CyberBackground
import com.example.ui.components.CyberOrb
import com.example.ui.components.CyberTopBar
import com.example.ui.components.GlassCard
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.CyanSoft
import com.example.ui.theme.CyberError
import com.example.ui.theme.CyberSuccess
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.SurfaceNavyElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HomeScreen(
  hasApiKey: Boolean,
  activeModel: String,
  onOpenDrawer: () -> Unit,
  onOpenChat: () -> Unit,
  onOpenImageGenerator: () -> Unit,
  onOpenImageUpload: () -> Unit,
  onOpenApiKeyManagement: () -> Unit,
) {
  val strings = LocalAppStrings.current

  CyberBackground {
    Scaffold(
      containerColor = Color.Transparent,
      topBar = {
        CyberTopBar(
          title = strings.appName,
          isHome = true,
          onNavigationClick = onOpenDrawer,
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
          .testTag("home_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Futuristic Hero Welcome Header
        GlassCard(
          glowBorder = true,
          contentPadding = PaddingValues(18.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            CyberOrb(size = 76.dp, isActive = hasApiKey)
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = strings.homeWelcomeTitle,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = strings.homeWelcomeSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
              )
              Spacer(modifier = Modifier.height(10.dp))
              Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                StatusChip(
                  icon = if (hasApiKey) Icons.Default.Lock else Icons.Default.Key,
                  text = if (hasApiKey) activeModel else strings.noKeyConfigured,
                  accent = if (hasApiKey) CyberSuccess else CyberError,
                  onClick = onOpenApiKeyManagement,
                )
              }
            }
          }
        }

        // Three Large Feature Cards
        FeatureDashboardCard(
          title = strings.cardChatTitle,
          description = strings.cardChatDesc,
          icon = Icons.AutoMirrored.Filled.Chat,
          accentGradient = listOf(ElectricBlue, CyanNeon),
          onClick = onOpenChat,
          testTag = "feature_card_ai_chat",
        )

        FeatureDashboardCard(
          title = strings.cardImageGenTitle,
          description = strings.cardImageGenDesc,
          icon = Icons.Default.AutoAwesome,
          accentGradient = listOf(CyanNeon, ElectricBlue),
          onClick = onOpenImageGenerator,
          testTag = "feature_card_image_generator",
        )

        FeatureDashboardCard(
          title = strings.cardImageUploadTitle,
          description = strings.cardImageUploadDesc,
          icon = Icons.Default.ImageSearch,
          accentGradient = listOf(ElectricBlue, Color(0xFF00B8D4)),
          onClick = onOpenImageUpload,
          testTag = "feature_card_image_upload",
        )

        Spacer(modifier = Modifier.height(8.dp))
      }
    }
  }
}

@Composable
private fun StatusChip(
  icon: ImageVector,
  text: String,
  accent: Color,
  onClick: () -> Unit,
) {
  GlassCard(
    onClick = onClick,
    cornerRadius = 12.dp,
    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = accent,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = CyanSoft,
      )
    }
  }
}

@Composable
private fun FeatureDashboardCard(
  title: String,
  description: String,
  icon: ImageVector,
  accentGradient: List<Color>,
  onClick: () -> Unit,
  testTag: String,
) {
  GlassCard(
    onClick = onClick,
    glowBorder = true,
    cornerRadius = 22.dp,
    contentPadding = PaddingValues(20.dp),
    modifier = Modifier
      .fillMaxWidth()
      .testTag(testTag),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Box(
        modifier = Modifier
          .size(62.dp)
          .clip(RoundedCornerShape(18.dp))
          .background(Brush.linearGradient(accentGradient.map { it.copy(alpha = 0.22f) }))
          .border(1.5.dp, Brush.linearGradient(accentGradient), RoundedCornerShape(18.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = CyanNeon,
          modifier = Modifier.size(30.dp),
        )
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          color = TextPrimary,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = description,
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary,
        )
      }

      Box(
        modifier = Modifier
          .size(36.dp)
          .clip(CircleShape)
          .background(SurfaceNavyElevated)
          .border(1.dp, CyanNeon.copy(alpha = 0.45f), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowForward,
          contentDescription = title,
          tint = CyanNeon,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}
