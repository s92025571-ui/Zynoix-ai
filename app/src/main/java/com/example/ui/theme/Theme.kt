package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CyberBlueColorScheme = darkColorScheme(
  primary = ElectricBlue,
  onPrimary = TextPrimary,
  primaryContainer = ElectricBlueDark,
  onPrimaryContainer = CyanSoft,
  secondary = CyanNeon,
  onSecondary = DeepNavy,
  secondaryContainer = CyanMuted,
  onSecondaryContainer = CyanSoft,
  tertiary = ElectricBlueBright,
  onTertiary = DeepNavy,
  background = DeepNavy,
  onBackground = TextPrimary,
  surface = SurfaceNavy,
  onSurface = TextPrimary,
  surfaceVariant = SurfaceNavyElevated,
  onSurfaceVariant = TextSecondary,
  outline = GlassBorderBlue,
  outlineVariant = GlassBorderCyan,
  error = CyberError,
  onError = TextPrimary,
  errorContainer = CyberErrorContainer,
  onErrorContainer = CyberError,
)

val ZynexShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ZynexTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = CyberBlueColorScheme,
    typography = ZynexTypography,
    shapes = ZynexShapes,
    content = content,
  )
}
