package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.localization.LocalAppStrings
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.CyanSoft
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueDark
import com.example.ui.theme.GlassBorderBlue
import com.example.ui.theme.GlassBorderCyan
import com.example.ui.theme.GlassCardBg
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun CyberBackground(
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .background(DeepNavy)
      .drawBehind {
        // Top-right electric blue atmospheric glow
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              ElectricBlue.copy(alpha = 0.22f),
              MidnightNavy.copy(alpha = 0.08f),
              Color.Transparent,
            ),
            center = Offset(size.width * 0.85f, size.height * 0.12f),
            radius = size.maxDimension * 0.55f,
          ),
          center = Offset(size.width * 0.85f, size.height * 0.12f),
          radius = size.maxDimension * 0.55f,
        )
        // Bottom-left cyan aura
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              CyanNeon.copy(alpha = 0.14f),
              Color.Transparent,
            ),
            center = Offset(size.width * 0.15f, size.height * 0.88f),
            radius = size.maxDimension * 0.45f,
          ),
          center = Offset(size.width * 0.15f, size.height * 0.88f),
          radius = size.maxDimension * 0.45f,
        )
        // Subtle cyber grid lines
        val step = 56.dp.toPx()
        val lineColor = ElectricBlue.copy(alpha = 0.05f)
        var x = 0f
        while (x < size.width) {
          drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
          x += step
        }
        var y = 0f
        while (y < size.height) {
          drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
          y += step
        }
      },
    content = content,
  )
}

@Composable
fun CyberOrb(
  modifier: Modifier = Modifier,
  size: Dp = 160.dp,
  isActive: Boolean = true,
) {
  val transition = rememberInfiniteTransition(label = "cyber_orb")
  val orbitAngle by transition.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = if (isActive) 4500 else 9000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "orbit_angle",
  )
  val reverseAngle by transition.animateFloat(
    initialValue = 360f,
    targetValue = 0f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = if (isActive) 6500 else 12000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "reverse_angle",
  )
  val pulse by transition.animateFloat(
    initialValue = 0.88f,
    targetValue = 1.08f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = if (isActive) 1400 else 2400, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "pulse",
  )

  Canvas(modifier = modifier.size(size)) {
    val center = Offset(this.size.width / 2f, this.size.height / 2f)
    val baseRadius = (this.size.minDimension / 2f) * 0.56f

    // Outer ambient neon halo
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(
          CyanNeon.copy(alpha = 0.36f * pulse.coerceAtMost(1f)),
          ElectricBlue.copy(alpha = 0.22f),
          Color.Transparent,
        ),
        center = center,
        radius = (this.size.minDimension / 2f) * pulse,
      ),
      center = center,
      radius = (this.size.minDimension / 2f) * pulse,
    )

    // Rotating orbital energy ring 1
    rotate(degrees = orbitAngle, pivot = center) {
      drawArc(
        brush = Brush.sweepGradient(
          colors = listOf(
            Color.Transparent,
            CyanNeon.copy(alpha = 0.9f),
            ElectricBlueBright,
            Color.Transparent,
          ),
          center = center,
        ),
        startAngle = 0f,
        sweepAngle = 240f,
        useCenter = false,
        topLeft = Offset(center.x - baseRadius * 1.38f, center.y - baseRadius * 1.12f),
        size = androidx.compose.ui.geometry.Size(baseRadius * 2.76f, baseRadius * 2.24f),
        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
      )
    }

    // Rotating orbital energy ring 2
    rotate(degrees = reverseAngle + 45f, pivot = center) {
      drawArc(
        brush = Brush.sweepGradient(
          colors = listOf(
            Color.Transparent,
            ElectricBlue.copy(alpha = 0.85f),
            CyanSoft.copy(alpha = 0.7f),
            Color.Transparent,
          ),
          center = center,
        ),
        startAngle = 40f,
        sweepAngle = 210f,
        useCenter = false,
        topLeft = Offset(center.x - baseRadius * 1.14f, center.y - baseRadius * 1.38f),
        size = androidx.compose.ui.geometry.Size(baseRadius * 2.28f, baseRadius * 2.76f),
        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round),
      )
    }

    // 3D shaded core sphere
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(
          Color(0xFFE6FFFF),
          CyanNeon,
          ElectricBlue,
          ElectricBlueDark,
          DeepNavy,
        ),
        center = Offset(center.x - baseRadius * 0.28f, center.y - baseRadius * 0.28f),
        radius = baseRadius * 1.25f,
      ),
      center = center,
      radius = baseRadius,
    )

    // Inner specular highlight
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(
          Color.White.copy(alpha = 0.72f),
          Color.Transparent,
        ),
        center = Offset(center.x - baseRadius * 0.34f, center.y - baseRadius * 0.34f),
        radius = baseRadius * 0.48f,
      ),
      center = Offset(center.x - baseRadius * 0.34f, center.y - baseRadius * 0.34f),
      radius = baseRadius * 0.48f,
    )

    // Crisp rim highlight
    drawCircle(
      brush = Brush.linearGradient(
        colors = listOf(CyanNeon.copy(alpha = 0.85f), ElectricBlue.copy(alpha = 0.35f)),
      ),
      center = center,
      radius = baseRadius,
      style = Stroke(width = 1.5.dp.toPx()),
    )
  }
}

@Composable
fun GlassCard(
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
  glowBorder: Boolean = false,
  cornerRadius: Dp = 20.dp,
  contentPadding: PaddingValues = PaddingValues(16.dp),
  content: @Composable BoxScope.() -> Unit,
) {
  val shape = RoundedCornerShape(cornerRadius)
  val borderBrush = Brush.linearGradient(
    colors = if (glowBorder) {
      listOf(CyanNeon.copy(alpha = 0.75f), ElectricBlue.copy(alpha = 0.45f), CyanNeon.copy(alpha = 0.35f))
    } else {
      listOf(GlassBorderCyan, GlassBorderBlue, GlassBorderCyan.copy(alpha = 0.2f))
    },
  )

  val baseModifier = modifier
    .clip(shape)
    .background(
      brush = Brush.verticalGradient(
        colors = listOf(GlassCardBg, SurfaceNavy.copy(alpha = 0.92f)),
      ),
      shape = shape,
    )
    .border(width = 1.dp, brush = borderBrush, shape = shape)
    .let { mod ->
      if (onClick != null) {
        mod.clickable(onClick = onClick)
      } else {
        mod
      }
    }
    .padding(contentPadding)

  Box(modifier = baseModifier, content = content)
}

@Composable
fun CyberGradientButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  leadingIcon: (@Composable () -> Unit)? = null,
) {
  val shape = RoundedCornerShape(16.dp)
  val gradient = if (enabled) {
    Brush.horizontalGradient(colors = listOf(ElectricBlue, CyanNeon))
  } else {
    Brush.horizontalGradient(colors = listOf(ElectricBlueDark.copy(alpha = 0.4f), ElectricBlueDark.copy(alpha = 0.4f)))
  }

  Button(
    onClick = onClick,
    enabled = enabled,
    shape = shape,
    colors = ButtonDefaults.buttonColors(
      containerColor = Color.Transparent,
      contentColor = TextPrimary,
      disabledContainerColor = Color.Transparent,
      disabledContentColor = TextSecondary.copy(alpha = 0.5f),
    ),
    contentPadding = PaddingValues(0.dp),
    modifier = modifier
      .minimumInteractiveComponentSize()
      .height(52.dp)
      .clip(shape)
      .background(gradient),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 20.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      if (leadingIcon != null) {
        leadingIcon()
        Spacer(modifier = Modifier.width(8.dp))
      }
      Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = if (enabled) DeepNavy else TextSecondary.copy(alpha = 0.6f),
      )
    }
  }
}

@Composable
fun CyberOutlinedButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  borderColor: Color = CyanNeon.copy(alpha = 0.6f),
  contentColor: Color = CyanSoft,
  leadingIcon: (@Composable () -> Unit)? = null,
) {
  OutlinedButton(
    onClick = onClick,
    enabled = enabled,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, if (enabled) borderColor else borderColor.copy(alpha = 0.3f)),
    colors = ButtonDefaults.outlinedButtonColors(
      containerColor = SurfaceNavy.copy(alpha = 0.6f),
      contentColor = contentColor,
    ),
    modifier = modifier
      .minimumInteractiveComponentSize()
      .height(50.dp),
  ) {
    if (leadingIcon != null) {
      leadingIcon()
      Spacer(modifier = Modifier.width(8.dp))
    }
    Text(
      text = text,
      style = MaterialTheme.typography.labelLarge,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun CyberTopBar(
  title: String,
  isHome: Boolean = false,
  onNavigationClick: () -> Unit,
  actions: @Composable RowScope.() -> Unit = {},
) {
  val strings = LocalAppStrings.current
  Surface(
    color = MidnightNavy.copy(alpha = 0.85f),
    tonalElevation = 0.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .statusBarsPadding()
          .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onNavigationClick,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(if (isHome) "drawer_menu_button" else "top_bar_nav_button"),
        ) {
          Icon(
            imageVector = if (isHome) Icons.Default.Menu else Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = if (isHome) strings.openMenuDesc else strings.navigateBackDesc,
            tint = CyanNeon,
          )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = title,
          style = MaterialTheme.typography.titleLarge,
          color = TextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
      }
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(1.dp)
          .background(
            Brush.horizontalGradient(
              colors = listOf(Color.Transparent, ElectricBlue.copy(alpha = 0.6f), CyanNeon.copy(alpha = 0.7f), Color.Transparent),
            ),
          ),
      )
    }
  }
}

@Composable
fun NoInternetCard(
  onRetry: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  GlassCard(
    modifier = modifier.fillMaxWidth(),
    glowBorder = true,
    contentPadding = PaddingValues(24.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        modifier = Modifier
          .size(64.dp)
          .clip(CircleShape)
          .background(ElectricBlue.copy(alpha = 0.16f))
          .border(1.dp, CyanNeon.copy(alpha = 0.5f), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Default.WifiOff,
          contentDescription = strings.noInternetTitle,
          tint = CyanNeon,
          modifier = Modifier.size(32.dp),
        )
      }
      Spacer(modifier = Modifier.height(16.dp))
      Text(
        text = strings.noInternetTitle,
        style = MaterialTheme.typography.titleLarge,
        color = TextPrimary,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = strings.noInternetBody,
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(20.dp))
      CyberGradientButton(
        text = strings.retry,
        onClick = onRetry,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("retry_internet_button"),
      )
    }
  }
}
