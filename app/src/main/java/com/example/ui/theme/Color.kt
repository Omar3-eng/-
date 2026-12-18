package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Deep Cosmic Midnight Canvas for Liquid Glass refraction
val ObsidianNavy = Color(0xFF030816)
val DeepSapphire = Color(0xFF09132B)
val MidnightIndigo = Color(0xFF101D3D)

// Frosted Glass Backing Layers (prevent background text bleed-through)
val GlassSurfaceDark = Color(0xD8081228)
val GlassOverlayDark = Color(0xEE060D21)
val GlassSheetScrim = Color(0xCC020510)

// Luminous Aurora & Refraction Accents
val LiquidCyan = Color(0xFF22D3EE)
val LiquidCyanBright = Color(0xFF67E8F9)
val LiquidIndigo = Color(0xFF818CF8)
val LiquidViolet = Color(0xFFC084FC)
val LiquidEmerald = Color(0xFF2DD4BF)
val LiquidAmber = Color(0xFFFBBF24)
val LiquidRose = Color(0xFFFB7185)
val LiquidBlue = Color(0xFF60A5FA)

// Glass Surface Opacities & Rim Highlights
val GlassWhiteHigh = Color(0xFFF8FAFC)
val GlassWhiteMuted = Color(0xFFCBD5E1)
val GlassWhiteSubtle = Color(0xFF94A3B8)
val GlassSurfaceFill = Color(0x28FFFFFF)
val GlassSurfaceFillSoft = Color(0x16FFFFFF)
val GlassBorderHighlight = Color(0x90FFFFFF)
val GlassBorderMid = Color(0x42FFFFFF)
val GlassBorderEdge = Color(0x64FFFFFF)
val GlassDarkScrim = Color(0xD8060E22)

enum class CourseTint(
  val key: String,
  val labelAr: String,
  val primary: Color,
  val glow: Color,
) {
  CYAN("cyan", "سماوي", LiquidCyan, Color(0x4D22D3EE)),
  VIOLET("violet", "بنفسجي", LiquidViolet, Color(0x4DC084FC)),
  EMERALD("emerald", "زمردي", LiquidEmerald, Color(0x4D2DD4BF)),
  AMBER("amber", "كهرماني", LiquidAmber, Color(0x4DFBBF24)),
  ROSE("rose", "وردي", LiquidRose, Color(0x4DFB7185)),
  BLUE("blue", "أزرق", LiquidBlue, Color(0x4D60A5FA));

  companion object {
    fun fromKey(key: String): CourseTint =
      entries.firstOrNull { it.key == key } ?: CYAN
  }
}
