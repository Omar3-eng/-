package com.example.ui.components

import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas as UiCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.DeepSapphire
import com.example.ui.theme.GlassBorderEdge
import com.example.ui.theme.GlassBorderHighlight
import com.example.ui.theme.GlassBorderMid
import com.example.ui.theme.GlassOverlayDark
import com.example.ui.theme.GlassSurfaceDark
import com.example.ui.theme.GlassWhiteHigh
import com.example.ui.theme.GlassWhiteMuted
import com.example.ui.theme.LiquidAmber
import com.example.ui.theme.LiquidCyan
import com.example.ui.theme.LiquidCyanBright
import com.example.ui.theme.LiquidEmerald
import com.example.ui.theme.LiquidIndigo
import com.example.ui.theme.LiquidRose
import com.example.ui.theme.LiquidViolet
import com.example.ui.theme.MidnightIndigo
import com.example.ui.theme.ObsidianNavy
import kotlin.math.roundToInt

private val BackdropBgBrush = Brush.verticalGradient(
  colors = listOf(
    Color(0xFF020612),
    DeepSapphire,
    Color(0xFF060E24),
  )
)

private val Orb1Stops = arrayOf(
  0.0f to LiquidCyan.copy(alpha = 0.24f),
  0.38f to LiquidCyan.copy(alpha = 0.11f),
  0.72f to LiquidCyan.copy(alpha = 0.03f),
  1.0f to Color.Transparent,
)

private val Orb2Stops = arrayOf(
  0.0f to LiquidViolet.copy(alpha = 0.22f),
  0.40f to LiquidIndigo.copy(alpha = 0.11f),
  0.75f to LiquidViolet.copy(alpha = 0.02f),
  1.0f to Color.Transparent,
)

private val Orb3Stops = arrayOf(
  0.0f to LiquidIndigo.copy(alpha = 0.22f),
  0.42f to LiquidEmerald.copy(alpha = 0.08f),
  0.78f to LiquidIndigo.copy(alpha = 0.02f),
  1.0f to Color.Transparent,
)

private val Orb4Stops = arrayOf(
  0.0f to LiquidCyanBright.copy(alpha = 0.18f),
  0.48f to LiquidCyan.copy(alpha = 0.04f),
  1.0f to Color.Transparent,
)

private val Wave1Colors = listOf(
  Color.Transparent,
  LiquidCyan.copy(alpha = 0.14f),
  LiquidViolet.copy(alpha = 0.16f),
  Color.Transparent,
)

private val Wave2Colors = listOf(
  Color.Transparent,
  LiquidIndigo.copy(alpha = 0.12f),
  LiquidCyanBright.copy(alpha = 0.12f),
  Color.Transparent,
)

private val TopLensColors = listOf(
  Color.White.copy(alpha = 0.18f),
  Color.White.copy(alpha = 0.03f),
  Color.Transparent,
)

private val HeroPrismColors = listOf(
  Color.Transparent,
  Color.White.copy(alpha = 0.05f),
  Color.Transparent,
)

private val NavPillBrush = Brush.linearGradient(
  colors = listOf(
    LiquidCyan.copy(alpha = 0.36f),
    LiquidIndigo.copy(alpha = 0.28f),
  )
)

private val NavBottomFadeBrush = Brush.verticalGradient(
  colors = listOf(
    Color.Transparent,
    ObsidianNavy.copy(alpha = 0.72f),
    ObsidianNavy.copy(alpha = 0.96f),
  )
)

/**
 * Single-pass cached Liquid Aurora backdrop.
 * Renders the 4 radial orbs and 2 fluid curves once per viewport size into a half-resolution
 * ImageBitmap (hardware-bilinearly upscaled), reducing backdrop GPU cost to a single texture blit
 * with zero per-frame shader churn or VSYNC wakeups.
 */
@Composable
fun LiquidAmbientBackdrop(
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .drawWithCache {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) {
          onDrawBehind { }
        } else {
          val bmpW = (w * 0.5f).roundToInt().coerceIn(64, 720)
          val bmpH = (h * 0.5f).roundToInt().coerceIn(64, 1440)
          val bw = bmpW.toFloat()
          val bh = bmpH.toFloat()
          val cachedBitmap = ImageBitmap(bmpW, bmpH, ImageBitmapConfig.Argb8888)
          val canvas = UiCanvas(cachedBitmap)
          val drawScope = CanvasDrawScope()

          drawScope.draw(
            density = this,
            layoutDirection = layoutDirection,
            canvas = canvas,
            size = Size(bw, bh),
          ) {
            drawRect(brush = BackdropBgBrush)

            val orb1Center = Offset(bw * 0.22f, bh * 0.16f)
            val r1 = (bw * 0.78f).coerceAtLeast(1f)
            drawCircle(
              brush = Brush.radialGradient(colorStops = Orb1Stops, center = orb1Center, radius = r1),
              radius = r1,
              center = orb1Center,
            )

            val orb2Center = Offset(bw * 0.86f, bh * 0.35f)
            val r2 = (bw * 0.80f).coerceAtLeast(1f)
            drawCircle(
              brush = Brush.radialGradient(colorStops = Orb2Stops, center = orb2Center, radius = r2),
              radius = r2,
              center = orb2Center,
            )

            val orb3Center = Offset(bw * 0.28f, bh * 0.76f)
            val r3 = (bw * 0.82f).coerceAtLeast(1f)
            drawCircle(
              brush = Brush.radialGradient(colorStops = Orb3Stops, center = orb3Center, radius = r3),
              radius = r3,
              center = orb3Center,
            )

            val orb4Center = Offset(bw * 0.82f, bh * 0.90f)
            val r4 = (bw * 0.56f).coerceAtLeast(1f)
            drawCircle(
              brush = Brush.radialGradient(colorStops = Orb4Stops, center = orb4Center, radius = r4),
              radius = r4,
              center = orb4Center,
            )

            val wave1 = Path().apply {
              moveTo(-20f, bh * 0.26f)
              cubicTo(bw * 0.28f, bh * 0.18f, bw * 0.65f, bh * 0.38f, bw + 20f, bh * 0.24f)
            }
            drawPath(
              path = wave1,
              brush = Brush.horizontalGradient(colors = Wave1Colors),
              style = Stroke(width = 1.4f, cap = StrokeCap.Round),
            )

            val wave2 = Path().apply {
              moveTo(-20f, bh * 0.68f)
              cubicTo(bw * 0.35f, bh * 0.76f, bw * 0.70f, bh * 0.58f, bw + 20f, bh * 0.72f)
            }
            drawPath(
              path = wave2,
              brush = Brush.horizontalGradient(colors = Wave2Colors),
              style = Stroke(width = 1.2f, cap = StrokeCap.Round),
            )
          }

          val dstSize = IntSize(w.roundToInt(), h.roundToInt())
          onDrawBehind {
            drawImage(
              image = cachedBitmap,
              dstSize = dstSize,
              filterQuality = FilterQuality.Low,
            )
          }
        }
      },
    content = content,
  )
}

/**
 * High-framerate Liquid Glass Card:
 * - Renders surface, top/bottom optical lenses, hero prism sheen, and specular border inside one
 *   drawWithCache pass without clip layers on static cards
 * - Skips press-state observers on non-clickable cards
 * - Reads press scale inside graphicsLayer so card content never recomposes on touch
 */
@Composable
fun LiquidGlassCard(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 26.dp,
  tintColor: Color = LiquidCyan,
  accentIntensity: Float = 0.13f,
  isHero: Boolean = false,
  frosted: Boolean = false,
  contentPadding: PaddingValues = PaddingValues(18.dp),
  onClick: (() -> Unit)? = null,
  content: @Composable BoxScope.() -> Unit,
) {
  val safeAccent = accentIntensity.coerceIn(0f, 0.5f)
  val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
  val baseDark = if (frosted) GlassOverlayDark else GlassSurfaceDark

  val surfaceBrush = remember(tintColor, safeAccent, frosted) {
    Brush.linearGradient(
      colors = listOf(
        tintColor.copy(alpha = (safeAccent + 0.08f).coerceIn(0f, 0.45f)),
        baseDark,
        MidnightIndigo.copy(alpha = if (frosted) 0.94f else 0.84f),
        tintColor.copy(alpha = (safeAccent * 0.72f).coerceIn(0f, 0.35f)),
      ),
      start = Offset(0f, 0f),
      end = Offset(900f, 900f),
    )
  }

  val specularBorderBrush = remember(tintColor, frosted) {
    Brush.linearGradient(
      colors = listOf(
        Color.White.copy(alpha = if (frosted) 0.62f else 0.56f),
        tintColor.copy(alpha = 0.50f),
        Color.White.copy(alpha = 0.16f),
        LiquidIndigo.copy(alpha = 0.28f),
        GlassBorderEdge,
      ),
      start = Offset(0f, 0f),
      end = Offset(800f, 800f),
    )
  }

  val interactiveModifier = if (onClick != null) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressedState = interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
      targetValue = if (isPressedState.value) 0.98f else 1f,
      animationSpec = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessHigh,
      ),
      label = "glass_press_scale",
    )
    Modifier
      .graphicsLayer {
        val s = scaleState.value
        scaleX = s
        scaleY = s
      }
      .clip(shape)
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(color = tintColor.copy(alpha = 0.35f)),
        onClick = onClick,
      )
  } else {
    Modifier
  }

  Box(
    modifier = modifier
      .drawWithCache {
        val w = size.width
        val h = size.height
        val rPx = cornerRadius.toPx()
        val strokePx = 1.2.dp.toPx()
        val halfStroke = strokePx * 0.5f
        val corner = CornerRadius(rPx, rPx)
        val innerW = (w - 4f).coerceAtLeast(0f)
        val topLensH = (h * 0.34f).coerceAtLeast(0f)
        val bottomBounceY = h * 0.74f
        val bottomBounceH = (h * 0.26f).coerceAtLeast(0f)

        val topLensBrush = Brush.verticalGradient(
          colors = TopLensColors,
          startY = 0f,
          endY = topLensH.coerceAtLeast(1f),
        )
        val bottomLensBrush = Brush.verticalGradient(
          colors = listOf(Color.Transparent, tintColor.copy(alpha = 0.13f)),
          startY = bottomBounceY,
          endY = h.coerceAtLeast(bottomBounceY + 1f),
        )
        val heroPrismBrush = if (isHero) {
          Brush.linearGradient(
            colors = HeroPrismColors,
            start = Offset(w * 0.12f, 0f),
            end = Offset(w * 0.72f, h),
          )
        } else {
          null
        }
        val borderStroke = Stroke(width = strokePx)

        onDrawBehind {
          if (w <= 4f || h <= 4f) return@onDrawBehind

          drawRoundRect(
            brush = surfaceBrush,
            cornerRadius = corner,
          )
          drawRoundRect(
            brush = topLensBrush,
            topLeft = Offset(2f, 2f),
            size = Size(innerW, topLensH),
            cornerRadius = corner,
          )
          drawRoundRect(
            brush = bottomLensBrush,
            topLeft = Offset(2f, bottomBounceY),
            size = Size(innerW, bottomBounceH),
            cornerRadius = corner,
          )
          if (heroPrismBrush != null) {
            drawRoundRect(
              brush = heroPrismBrush,
              cornerRadius = corner,
            )
          }
          drawRoundRect(
            brush = specularBorderBrush,
            topLeft = Offset(halfStroke, halfStroke),
            size = Size((w - strokePx).coerceAtLeast(0f), (h - strokePx).coerceAtLeast(0f)),
            cornerRadius = corner,
            style = borderStroke,
          )
        }
      }
      .then(interactiveModifier)
      .padding(contentPadding),
    content = content,
  )
}

@Composable
fun LiquidGlassIconCircleButton(
  icon: ImageVector,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  tint: Color = LiquidCyan,
  visualSize: Dp = 34.dp,
) {
  val bgBrush = remember(tint) {
    Brush.linearGradient(
      colors = listOf(
        tint.copy(alpha = 0.28f),
        Color.White.copy(alpha = 0.08f),
      )
    )
  }
  IconButton(
    onClick = onClick,
    modifier = modifier,
  ) {
    Box(
      modifier = Modifier
        .size(visualSize)
        .clip(CircleShape)
        .background(bgBrush)
        .border(1.dp, tint.copy(alpha = 0.58f), CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = tint,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@Composable
fun LiquidGlassChip(
  text: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  accentColor: Color = LiquidCyan,
  icon: ImageVector? = null,
) {
  val bgColor = remember(selected, accentColor) {
    if (selected) accentColor.copy(alpha = 0.28f) else MidnightIndigo.copy(alpha = 0.72f)
  }
  val borderColor = remember(selected, accentColor) {
    if (selected) accentColor.copy(alpha = 0.85f) else GlassBorderMid
  }
  val contentColor = if (selected) GlassWhiteHigh else GlassWhiteMuted

  Surface(
    onClick = onClick,
    modifier = modifier.minimumInteractiveComponentSize(),
    shape = RoundedCornerShape(50),
    color = bgColor,
    border = BorderStroke(1.dp, borderColor),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = if (selected) accentColor else contentColor,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
      }
      Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = contentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun LiquidGlassPrimaryButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  accentColor: Color = LiquidCyan,
  enabled: Boolean = true,
) {
  Button(
    onClick = onClick,
    enabled = enabled,
    modifier = modifier.height(52.dp),
    shape = RoundedCornerShape(18.dp),
    colors = ButtonDefaults.buttonColors(
      containerColor = accentColor,
      contentColor = ObsidianNavy,
      disabledContainerColor = accentColor.copy(alpha = 0.3f),
      disabledContentColor = ObsidianNavy.copy(alpha = 0.6f),
    ),
    contentPadding = PaddingValues(horizontal = 20.dp),
  ) {
    if (icon != null) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        modifier = Modifier.size(20.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
    }
    Text(
      text = text,
      style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun LiquidGlassProgressRing(
  progress: Float,
  accentColor: Color,
  modifier: Modifier = Modifier,
  size: Dp = 64.dp,
  strokeWidth: Dp = 6.dp,
  centerLabel: String? = null,
) {
  val clamped = progress.coerceIn(0f, 1f)
  val animatedProgress = animateFloatAsState(
    targetValue = clamped,
    animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
    label = "ring_progress",
  )
  val sweepBrush = remember(accentColor) {
    Brush.sweepGradient(
      colors = listOf(
        accentColor,
        Color.White.copy(alpha = 0.92f),
        accentColor,
      )
    )
  }

  Box(
    modifier = modifier.size(size),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val strokePx = strokeWidth.toPx()
      drawArc(
        color = Color.White.copy(alpha = 0.14f),
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
      )
      drawArc(
        brush = sweepBrush,
        startAngle = -90f,
        sweepAngle = (360f * animatedProgress.value).coerceIn(0f, 360f),
        useCenter = false,
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
      )
    }
    if (centerLabel != null) {
      Text(
        text = centerLabel,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = GlassWhiteHigh,
        textAlign = TextAlign.Center,
      )
    }
  }
}

data class NavTabItem(
  val id: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

@Composable
fun LiquidGlassFloatingNavBar(
  tabs: List<NavTabItem>,
  selectedTabId: String,
  onSelectTab: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .fillMaxWidth()
      .background(NavBottomFadeBrush)
      .navigationBarsPadding()
      .padding(horizontal = 16.dp, vertical = 10.dp),
    contentAlignment = Alignment.Center,
  ) {
    val dockShape = remember { RoundedCornerShape(32.dp) }
    Box(
      modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
      contentAlignment = Alignment.Center,
    ) {
      // Isolated frosted backing layer (blurred softly on Android 12+ so foreground text remains razor sharp)
      Box(
        modifier = Modifier
          .matchParentSize()
          .clip(dockShape)
          .then(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
              Modifier.blur(16.dp)
            } else {
              Modifier
            }
          )
          .background(GlassOverlayDark),
      )

      LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 32.dp,
        tintColor = LiquidCyan,
        accentIntensity = 0.12f,
        frosted = true,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically,
        ) {
        tabs.forEach { tab ->
          val selected = tab.id == selectedTabId
          val pillAlphaState = animateFloatAsState(
            targetValue = if (selected) 1f else 0f,
            animationSpec = tween(durationMillis = 110),
            label = "nav_pill_alpha",
          )

          Box(
            modifier = Modifier
              .weight(1f)
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(24.dp))
              .drawWithCache {
                val r = 24.dp.toPx()
                val corner = CornerRadius(r, r)
                val borderStroke = Stroke(width = 1.dp.toPx())
                onDrawBehind {
                  val a = pillAlphaState.value.coerceIn(0f, 1f)
                  if (a > 0.01f) {
                    drawRoundRect(
                      brush = NavPillBrush,
                      cornerRadius = corner,
                      alpha = a,
                    )
                    drawRoundRect(
                      color = Color.White.copy(alpha = 0.45f * a),
                      cornerRadius = corner,
                      style = borderStroke,
                    )
                  }
                }
              }
              .clickable(onClick = { onSelectTab(tab.id) })
              .padding(vertical = 8.dp, horizontal = 4.dp)
              .testTag(tab.testTag),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Icon(
                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                contentDescription = tab.label,
                tint = if (selected) LiquidCyanBright else GlassWhiteMuted,
                modifier = Modifier.size(22.dp),
              )
              Text(
                text = tab.label,
                style = MaterialTheme.typography.labelSmall.copy(
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) GlassWhiteHigh else GlassWhiteMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
  }
}

@Composable
fun LiquidGlassNavRail(
  tabs: List<NavTabItem>,
  selectedTabId: String,
  onSelectTab: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .fillMaxHeight()
      .statusBarsPadding()
      .navigationBarsPadding()
      .padding(start = 14.dp, top = 16.dp, bottom = 16.dp),
  ) {
    LiquidGlassCard(
      modifier = Modifier.fillMaxHeight().width(94.dp),
      cornerRadius = 32.dp,
      tintColor = LiquidCyan,
      accentIntensity = 0.12f,
      frosted = true,
      contentPadding = PaddingValues(vertical = 16.dp, horizontal = 8.dp),
    ) {
      Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        tabs.forEach { tab ->
          val selected = tab.id == selectedTabId
          val pillAlphaState = animateFloatAsState(
            targetValue = if (selected) 1f else 0f,
            animationSpec = tween(durationMillis = 110),
            label = "rail_pill_alpha",
          )
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(22.dp))
              .drawWithCache {
                val r = 22.dp.toPx()
                val corner = CornerRadius(r, r)
                val borderStroke = Stroke(width = 1.dp.toPx())
                onDrawBehind {
                  val a = pillAlphaState.value.coerceIn(0f, 1f)
                  if (a > 0.01f) {
                    drawRoundRect(
                      color = LiquidCyan.copy(alpha = 0.28f * a),
                      cornerRadius = corner,
                    )
                    drawRoundRect(
                      color = Color.White.copy(alpha = 0.45f * a),
                      cornerRadius = corner,
                      style = borderStroke,
                    )
                  }
                }
              }
              .clickable { onSelectTab(tab.id) }
              .padding(vertical = 10.dp)
              .testTag(tab.testTag),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                contentDescription = tab.label,
                tint = if (selected) LiquidCyanBright else GlassWhiteMuted,
                modifier = Modifier.size(22.dp),
              )
              Text(
                text = tab.label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) GlassWhiteHigh else GlassWhiteMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun LiquidGlassEmptyState(
  title: String,
  subtitle: String,
  actionLabel: String,
  onAction: () -> Unit,
  modifier: Modifier = Modifier,
  actionTestTag: String = "empty_action_button",
) {
  LiquidGlassCard(
    modifier = modifier.fillMaxWidth(),
    cornerRadius = 30.dp,
    tintColor = LiquidIndigo,
    accentIntensity = 0.16f,
    isHero = true,
    contentPadding = PaddingValues(24.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_glass_empty_prism_1797513229506),
        contentDescription = title,
        modifier = Modifier
          .size(136.dp)
          .clip(RoundedCornerShape(26.dp))
          .border(1.2.dp, GlassBorderHighlight, RoundedCornerShape(26.dp)),
        contentScale = ContentScale.Crop,
      )
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = GlassWhiteHigh,
        textAlign = TextAlign.Center,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = GlassWhiteMuted,
        textAlign = TextAlign.Center,
      )
      LiquidGlassPrimaryButton(
        text = actionLabel,
        onClick = onAction,
        modifier = Modifier
          .fillMaxWidth()
          .testTag(actionTestTag),
      )
    }
  }
}

@Composable
fun LiquidGlassErrorCard(
  message: String,
  onRetry: () -> Unit,
  modifier: Modifier = Modifier,
) {
  LiquidGlassCard(
    modifier = modifier.fillMaxWidth(),
    cornerRadius = 26.dp,
    tintColor = LiquidRose,
    accentIntensity = 0.18f,
    contentPadding = PaddingValues(20.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = message,
        style = MaterialTheme.typography.bodyLarge,
        color = GlassWhiteHigh,
        textAlign = TextAlign.Center,
      )
      LiquidGlassPrimaryButton(
        text = "إعادة المحاولة",
        accentColor = LiquidRose,
        onClick = onRetry,
        modifier = Modifier.fillMaxWidth().testTag("error_retry_button"),
      )
    }
  }
}

@Composable
fun LiquidGlassConfirmDialog(
  title: String,
  message: String,
  confirmLabel: String,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
  confirmColor: Color = LiquidRose,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = DeepSapphire,
    titleContentColor = GlassWhiteHigh,
    textContentColor = GlassWhiteMuted,
    title = {
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
      )
    },
    confirmButton = {
      TextButton(onClick = onConfirm) {
        Text(
          text = confirmLabel,
          color = confirmColor,
          fontWeight = FontWeight.Bold,
        )
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(
          text = "إلغاء",
          color = GlassWhiteMuted,
        )
      }
    },
  )
}

fun urgencyColorForExam(examDateMillis: Long, completed: Boolean, nowMillis: Long): Color {
  if (completed) return LiquidEmerald
  val diffDays = (examDateMillis - nowMillis) / (1000L * 60 * 60 * 24)
  return when {
    examDateMillis < nowMillis -> LiquidRose
    diffDays <= 2 -> LiquidRose
    diffDays <= 7 -> LiquidAmber
    else -> LiquidCyan
  }
}

@Composable
fun LiquidGlassAttributionBanner(
  modifier: Modifier = Modifier,
) {
  LiquidGlassCard(
    modifier = modifier.fillMaxWidth().testTag("credits_attribution_banner"),
    cornerRadius = 22.dp,
    tintColor = LiquidIndigo,
    accentIntensity = 0.14f,
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = Icons.Rounded.AutoAwesome,
        contentDescription = null,
        tint = LiquidCyanBright,
        modifier = Modifier.size(16.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = stringResource(id = R.string.credits_prepared_by),
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = GlassWhiteHigh,
        textAlign = TextAlign.Center,
      )
    }
  }
}
