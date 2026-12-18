package com.example.ui.auth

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.ui.components.LiquidAmbientBackdrop
import com.example.ui.components.LiquidGlassAttributionBanner
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.GlassBorderMid
import com.example.ui.theme.GlassWhiteHigh
import com.example.ui.theme.GlassWhiteMuted
import com.example.ui.theme.LiquidCyan
import com.example.ui.theme.LiquidEmerald
import com.example.ui.theme.LiquidIndigo
import com.example.ui.theme.LiquidRose
import com.example.ui.theme.LiquidViolet
import com.example.ui.theme.ObsidianNavy
import kotlinx.coroutines.Job

@Composable
fun AuthScreen(
  onAuthSuccess: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var isLoading by remember { mutableStateOf(false) }
  var isCheckingAutoSignIn by remember { mutableStateOf(true) }
  var autoSignInJob by remember { mutableStateOf<Job?>(null) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(Unit) {
    autoSignInJob = attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = {
        isCheckingAutoSignIn = false
        onAuthSuccess()
      },
      onUnauthenticated = {
        isCheckingAutoSignIn = false
      },
      scope = scope,
    )
  }

  LiquidAmbientBackdrop {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 24.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
      ) {
        LiquidGlassCard(
          modifier = Modifier.fillMaxWidth(),
          cornerRadius = 32.dp,
          tintColor = LiquidCyan,
          accentIntensity = 0.16f,
          isHero = true,
          contentPadding = PaddingValues(14.dp),
        ) {
          Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Image(
              painter = painterResource(id = R.drawable.img_glass_campus_hero_1797513229257),
              contentDescription = stringResource(id = R.string.auth_title),
              modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(22.dp))
                .border(1.dp, GlassBorderMid, RoundedCornerShape(22.dp)),
              contentScale = ContentScale.Crop,
            )

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = LiquidCyan,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = "تجربة Liquid Glass الجامعية",
                style = MaterialTheme.typography.labelLarge,
                color = LiquidCyan,
              )
            }

            Text(
              text = stringResource(id = R.string.app_name),
              style = MaterialTheme.typography.displayLarge,
              color = GlassWhiteHigh,
              textAlign = TextAlign.Center,
            )

            Text(
              text = stringResource(id = R.string.auth_subtitle),
              style = MaterialTheme.typography.bodyLarge,
              color = GlassWhiteMuted,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(horizontal = 8.dp),
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          AuthFeaturePill(
            icon = Icons.Rounded.School,
            label = "تتبع المواد",
            tint = LiquidCyan,
            modifier = Modifier.weight(1f),
          )
          AuthFeaturePill(
            icon = Icons.Rounded.Timer,
            label = "عدّ تنازلي",
            tint = LiquidViolet,
            modifier = Modifier.weight(1f),
          )
          AuthFeaturePill(
            icon = Icons.Rounded.CalendarMonth,
            label = "مزامنة سحابية",
            tint = LiquidEmerald,
            modifier = Modifier.weight(1f),
          )
        }

        LiquidGlassCard(
          modifier = Modifier.fillMaxWidth(),
          cornerRadius = 28.dp,
          tintColor = LiquidIndigo,
          accentIntensity = 0.14f,
          contentPadding = PaddingValues(20.dp),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            if (isCheckingAutoSignIn && !isLoading) {
              Text(
                text = "جارٍ التحقق من الجلسة السابقة...",
                style = MaterialTheme.typography.labelMedium,
                color = GlassWhiteMuted,
              )
            }

            if (errorMessage != null) {
              LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 16.dp,
                tintColor = LiquidRose,
                accentIntensity = 0.22f,
                contentPadding = PaddingValues(12.dp),
              ) {
                Text(
                  text = errorMessage ?: "",
                  style = MaterialTheme.typography.bodySmall,
                  color = GlassWhiteHigh,
                )
              }
            }

            Button(
              onClick = {
                autoSignInJob?.cancel()
                isCheckingAutoSignIn = false
                errorMessage = null
                isLoading = true
                onGoogleSignInClicked(
                  context = context,
                  credentialManager = credentialManager,
                  onAuthSuccess = {
                    isLoading = false
                    onAuthSuccess()
                  },
                  onAuthError = { msg ->
                    isLoading = false
                    errorMessage = msg
                  },
                  scope = scope,
                  onAuthCancelled = {
                    isLoading = false
                  },
                )
              },
              enabled = !isLoading,
              modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("google_sign_in_button"),
              shape = RoundedCornerShape(18.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = LiquidCyan,
                contentColor = ObsidianNavy,
                disabledContainerColor = LiquidCyan.copy(alpha = 0.45f),
                disabledContentColor = ObsidianNavy,
              ),
            ) {
              if (isLoading) {
                CircularProgressIndicator(
                  modifier = Modifier.size(22.dp),
                  color = ObsidianNavy,
                  strokeWidth = 2.5.dp,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                  text = "جارٍ تسجيل الدخول...",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )
              } else {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.Login,
                  contentDescription = null,
                  modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                  text = stringResource(id = R.string.auth_google_button),
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )
              }
            }
          }
        }

        LiquidGlassAttributionBanner()
      }
    }
  }
}

@Composable
private fun AuthFeaturePill(
  icon: ImageVector,
  label: String,
  tint: Color,
  modifier: Modifier = Modifier,
) {
  LiquidGlassCard(
    modifier = modifier,
    cornerRadius = 20.dp,
    tintColor = tint,
    accentIntensity = 0.14f,
    contentPadding = PaddingValues(vertical = 12.dp, horizontal = 8.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = tint,
        modifier = Modifier.size(22.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = GlassWhiteHigh,
        textAlign = TextAlign.Center,
      )
    }
  }
}
