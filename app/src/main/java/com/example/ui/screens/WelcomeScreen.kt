package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.localization.LocalAppStrings
import com.example.ui.components.CyberBackground
import com.example.ui.components.CyberGradientButton
import com.example.ui.components.CyberOrb
import com.example.ui.components.GlassCard
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.CyanSoft
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun WelcomeScreen(
  onGetStarted: () -> Unit,
) {
  val strings = LocalAppStrings.current
  CyberBackground {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .safeDrawingPadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 28.dp)
        .widthIn(max = 560.dp)
        .align(Alignment.Center)
        .testTag("welcome_screen"),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Spacer(modifier = Modifier.height(16.dp))

      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center) {
          CyberOrb(size = 180.dp, isActive = true)
          Image(
            painter = painterResource(id = R.drawable.ic_launcher_fg_art_1796305538674),
            contentDescription = strings.appName,
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .size(86.dp)
              .clip(RoundedCornerShape(22.dp))
              .border(1.5.dp, CyanNeon.copy(alpha = 0.75f), RoundedCornerShape(22.dp)),
          )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
          text = strings.appName,
          style = MaterialTheme.typography.displaySmall.copy(
            letterSpacing = 3.sp,
            fontWeight = FontWeight.Bold,
          ),
          color = CyanSoft,
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
          text = strings.welcomeTitle,
          style = MaterialTheme.typography.headlineMedium,
          color = TextPrimary,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
          text = strings.welcomeSubtitle,
          style = MaterialTheme.typography.bodyLarge,
          color = TextSecondary,
          textAlign = TextAlign.Center,
        )
      }

      Spacer(modifier = Modifier.height(28.dp))

      GlassCard(
        glowBorder = true,
        contentPadding = PaddingValues(16.dp),
      ) {
        Row(
          verticalAlignment = Alignment.Top,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Shield,
            contentDescription = null,
            tint = CyanNeon,
            modifier = Modifier.size(22.dp),
          )
          Text(
            text = strings.welcomeFreeNotice,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
          )
        }
      }

      Spacer(modifier = Modifier.height(28.dp))

      CyberGradientButton(
        text = strings.getStarted,
        onClick = onGetStarted,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("get_started_button"),
        leadingIcon = {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondary,
            modifier = Modifier.size(20.dp),
          )
        },
      )

      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}
