package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.AcademicInsights
import com.example.ui.components.LiquidGlassAttributionBanner
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassConfirmDialog
import com.example.ui.components.LiquidGlassErrorCard
import com.example.ui.components.LiquidGlassPrimaryButton
import com.example.ui.components.LiquidGlassProgressRing
import com.example.ui.theme.CourseTint
import com.example.ui.theme.GlassWhiteHigh
import com.example.ui.theme.GlassWhiteMuted
import com.example.ui.theme.LiquidAmber
import com.example.ui.theme.LiquidCyan
import com.example.ui.theme.LiquidEmerald
import com.example.ui.theme.LiquidIndigo
import com.example.ui.theme.LiquidRose
import com.example.ui.theme.LiquidViolet
import com.example.ui.viewmodel.AcademicDashboardSummary
import com.example.ui.viewmodel.UiState
import java.util.Locale

@Composable
fun OverviewScreen(
  userDisplayName: String,
  userEmail: String,
  dashboardState: UiState<AcademicDashboardSummary>,
  onRetry: () -> Unit,
  onSignOutClick: () -> Unit,
  onOpenAnalyticsClick: () -> Unit = {},
  contentBottomPadding: Dp,
  listState: LazyListState = rememberLazyListState(),
) {
  var showSignOutConfirm by remember { mutableStateOf(false) }

  if (showSignOutConfirm) {
    LiquidGlassConfirmDialog(
      title = "تسجيل الخروج",
      message = "هل تريد تسجيل الخروج من حسابك؟ ستبقى جميع موادك وامتحاناتك محفوظة بأمان في السحابة.",
      confirmLabel = "خروج",
      onConfirm = {
        showSignOutConfirm = false
        onSignOutClick()
      },
      onDismiss = { showSignOutConfirm = false },
    )
  }

  LazyColumn(
    state = listState,
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      start = 18.dp,
      end = 18.dp,
      top = 12.dp,
      bottom = contentBottomPadding,
    ),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item(key = "overview_header", contentType = "header") {
      Text(
        text = "حسابي والإحصائيات",
        style = MaterialTheme.typography.headlineMedium,
        color = GlassWhiteHigh,
      )
    }

    item(key = "overview_account", contentType = "account") {
      LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 28.dp,
        tintColor = LiquidCyan,
        accentIntensity = 0.16f,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Box(
              modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(LiquidCyan.copy(alpha = 0.2f))
                .border(1.5.dp, LiquidCyan.copy(alpha = 0.7f), CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.AccountCircle,
                contentDescription = "صورة الحساب",
                tint = LiquidCyan,
                modifier = Modifier.size(34.dp),
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = userDisplayName.ifBlank { "حساب Google الجامعي" },
                style = MaterialTheme.typography.titleLarge,
                color = GlassWhiteHigh,
              )
              if (userEmail.isNotBlank()) {
                Text(
                  text = userEmail,
                  style = MaterialTheme.typography.bodySmall,
                  color = GlassWhiteMuted,
                )
              }
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(top = 4.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.CloudDone,
                  contentDescription = null,
                  tint = LiquidEmerald,
                  modifier = Modifier.size(14.dp),
                )
                Text(
                  text = "مزامنة سحابية نشطة",
                  style = MaterialTheme.typography.labelMedium,
                  color = LiquidEmerald,
                )
              }
            }
          }

          OutlinedButton(
            onClick = { showSignOutConfirm = true },
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button"),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, LiquidRose.copy(alpha = 0.55f)),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.Logout,
              contentDescription = null,
              tint = LiquidRose,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "تسجيل الخروج",
              color = LiquidRose,
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            )
          }
        }
      }
    }

    item(key = "overview_stats", contentType = "stats") {
      when (dashboardState) {
        is UiState.Loading -> {
          Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = LiquidCyan)
          }
        }
        is UiState.Error -> {
          LiquidGlassErrorCard(
            message = dashboardState.message,
            onRetry = onRetry,
          )
        }
        is UiState.Success -> {
          val summary = dashboardState.data
          val completedExams = summary.exams.filter { it.completed }
          val insight = remember(summary.courses, summary.exams) {
            AcademicInsights.computeInsights(summary.courses, summary.exams)
          }
          val avgScorePercent = insight.completedExamAveragePercent

          Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (summary.courses.isNotEmpty()) {
              LiquidGlassCard(
                modifier = Modifier.fillMaxWidth().testTag("overview_gpa_card"),
                cornerRadius = 28.dp,
                tintColor = LiquidAmber,
                accentIntensity = 0.14f,
              ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(
                      modifier = Modifier.weight(1f),
                      verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        Icon(Icons.Rounded.AutoGraph, contentDescription = null, tint = LiquidAmber, modifier = Modifier.size(18.dp))
                        Text("المعدل التقديري والمسار الأكاديمي", style = MaterialTheme.typography.titleMedium, color = GlassWhiteHigh)
                      }
                      Text(
                        text = "الساعات المعتمدة: ${insight.totalCredits} ساعة • جاهزية الامتحانات: ${insight.readinessWeightedPercent}%",
                        style = MaterialTheme.typography.bodySmall,
                        color = GlassWhiteMuted,
                      )
                      insight.topCourseName?.let { topName ->
                        Text(
                          text = "أعلى مادة إنجازاً: $topName",
                          style = MaterialTheme.typography.labelLarge,
                          color = LiquidEmerald,
                        )
                      }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    LiquidGlassProgressRing(
                      progress = (insight.estimatedGpa4 / 4.0).toFloat().coerceIn(0f, 1f),
                      accentColor = LiquidAmber,
                      size = 72.dp,
                      strokeWidth = 7.dp,
                      centerLabel = String.format(Locale.US, "%.2f", insight.estimatedGpa4),
                    )
                  }
                  LiquidGlassPrimaryButton(
                    text = "فتح شاشة الإحصائيات وتوقّع GPA التفاعلية",
                    icon = Icons.Rounded.AutoGraph,
                    accentColor = LiquidAmber,
                    onClick = onOpenAnalyticsClick,
                    modifier = Modifier.fillMaxWidth().testTag("overview_open_analytics_button"),
                  )
                }
              }
            }

            LiquidGlassCard(
              modifier = Modifier.fillMaxWidth(),
              cornerRadius = 28.dp,
              tintColor = LiquidViolet,
              accentIntensity = 0.14f,
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(
                  modifier = Modifier.weight(1f),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(Icons.Rounded.School, contentDescription = null, tint = LiquidViolet, modifier = Modifier.size(18.dp))
                    Text("مؤشر الاستعداد العام", style = MaterialTheme.typography.titleMedium, color = GlassWhiteHigh)
                  }
                  Text(
                    text = "متوسط إنجاز المواد: ${summary.averageCourseProgressPercent}%",
                    style = MaterialTheme.typography.bodyMedium,
                    color = GlassWhiteMuted,
                  )
                  Text(
                    text = "متوسط جاهزية الامتحانات: ${summary.averageReadinessPercent}%",
                    style = MaterialTheme.typography.bodyMedium,
                    color = GlassWhiteMuted,
                  )
                  Text(
                    text = "الامتحانات المكتملة: ${completedExams.size} من ${summary.exams.size}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = GlassWhiteMuted,
                  )
                  if (avgScorePercent != null) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = LiquidEmerald, modifier = Modifier.size(16.dp))
                      Text(
                        text = "متوسط درجاتك المسجلة: $avgScorePercent%",
                        style = MaterialTheme.typography.labelLarge,
                        color = LiquidEmerald,
                      )
                    }
                  }
                }
                Spacer(modifier = Modifier.width(10.dp))
                LiquidGlassProgressRing(
                  progress = summary.averageCourseProgressPercent / 100f,
                  accentColor = LiquidViolet,
                  size = 72.dp,
                  strokeWidth = 7.dp,
                  centerLabel = "${summary.averageCourseProgressPercent}%",
                )
              }
            }

            if (summary.courses.isNotEmpty()) {
              LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 26.dp,
                tintColor = LiquidIndigo,
                accentIntensity = 0.12f,
              ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                  Text(
                    text = "تفصيل إنجاز المواد",
                    style = MaterialTheme.typography.titleLarge,
                    color = GlassWhiteHigh,
                  )
                  summary.courses.forEach { course ->
                    val tint = CourseTint.fromKey(course.colorKey).primary
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                      ) {
                        Text(
                          text = course.name,
                          style = MaterialTheme.typography.bodyMedium,
                          color = GlassWhiteHigh,
                          modifier = Modifier.weight(1f),
                        )
                        Text(
                          text = "${course.completedTopics}/${course.totalTopics} (${course.progressPercent}%)",
                          style = MaterialTheme.typography.labelMedium,
                          color = tint,
                        )
                      }
                      LinearProgressIndicator(
                        progress = { course.progressFraction },
                        modifier = Modifier
                          .fillMaxWidth()
                          .height(6.dp)
                          .clip(RoundedCornerShape(50)),
                        color = tint,
                        trackColor = Color.White.copy(alpha = 0.14f),
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    }

    item(key = "overview_attribution", contentType = "attribution") {
      LiquidGlassAttributionBanner()
    }
  }
}
