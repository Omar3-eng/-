package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val MawadiColorScheme = darkColorScheme(
  primary = LiquidCyan,
  onPrimary = ObsidianNavy,
  primaryContainer = Color(0xFF133359),
  onPrimaryContainer = LiquidCyanBright,
  secondary = LiquidIndigo,
  onSecondary = ObsidianNavy,
  secondaryContainer = Color(0xFF22275A),
  onSecondaryContainer = Color(0xFFE0E7FF),
  tertiary = LiquidViolet,
  onTertiary = ObsidianNavy,
  tertiaryContainer = Color(0xFF361D59),
  onTertiaryContainer = Color(0xFFF3E8FF),
  background = ObsidianNavy,
  onBackground = GlassWhiteHigh,
  surface = DeepSapphire,
  onSurface = GlassWhiteHigh,
  surfaceVariant = MidnightIndigo,
  onSurfaceVariant = GlassWhiteMuted,
  outline = GlassBorderMid,
  outlineVariant = GlassBorderEdge,
  error = LiquidRose,
  onError = ObsidianNavy,
)

private val MawadiShapes = Shapes(
  extraSmall = RoundedCornerShape(12.dp),
  small = RoundedCornerShape(16.dp),
  medium = RoundedCornerShape(24.dp),
  large = RoundedCornerShape(28.dp),
  extraLarge = RoundedCornerShape(34.dp),
)

@Composable
fun MawadiTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = MawadiColorScheme,
    typography = MawadiTypography,
    shapes = MawadiShapes,
    content = content,
  )
}
