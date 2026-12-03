package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.localization.LocalAppStrings
import com.example.ui.components.CyberBackground
import com.example.ui.components.CyberOrb
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.CyanSoft
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.SurfaceNavyElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
  hasSavedKey: Boolean?,
  onNavigateToWelcome: () -> Unit,
  onNavigateToHome: () -> Unit,
) {
  val strings = LocalAppStrings.current
  var showBranding by remember { mutableStateOf(false) }
  var targetProgress by remember { mutableFloatStateOf(0.15f) }
  val animatedProgress by animateFloatAsState(
    targetValue = targetProgress,
    animationSpec = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
    label = "splash_progress",
  )

  LaunchedEffect(Unit) {
    delay(200)
    showBranding = true
    targetProgress = 1f
  }

  LaunchedEffect(hasSavedKey) {
    if (hasSavedKey != null) {
      delay(2100)
      if (hasSavedKey) {
        onNavigateToHome()
      } else {
        onNavigateToWelcome()
      }
    }
  }

  CyberBackground {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .safeDrawingPadding()
        .padding(horizontal = 32.dp)
        .testTag("splash_screen"),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      CyberOrb(size = 210.dp, isActive = true)

      Spacer(modifier = Modifier.height(28.dp))

      AnimatedVisibility(
        visible = showBranding,
        enter = fadeIn(tween(600)) + slideInVertically(tween(600)) { it / 3 },
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = strings.appName,
            style = MaterialTheme.typography.displayLarge.copy(
              letterSpacing = 4.sp,
              fontWeight = FontWeight.Bold,
            ),
            color = TextPrimary,
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = strings.tagline,
            style = MaterialTheme.typography.bodyMedium,
            color = CyanSoft,
            textAlign = TextAlign.Center,
          )
        }
      }

      Spacer(modifier = Modifier.height(48.dp))

      Box(
        modifier = Modifier
          .width(220.dp)
          .height(6.dp)
          .clip(RoundedCornerShape(3.dp))
          .background(SurfaceNavyElevated),
      ) {
        Box(
          modifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth(animatedProgress)
            .clip(RoundedCornerShape(3.dp))
            .background(
              Brush.horizontalGradient(colors = listOf(ElectricBlue, CyanNeon)),
            ),
        )
      }

      Spacer(modifier = Modifier.height(14.dp))

      Text(
        text = strings.initializingCore,
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
      )
    }
  }
}
