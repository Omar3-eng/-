package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.AcademicInsights
import com.example.data.StudyAlertSeverity
import com.example.data.model.Course
import com.example.ui.components.InteractiveCourseGlassBarChart
import com.example.ui.components.InteractiveStudyDonutChart
import com.example.ui.components.InteractiveTrajectoryAreaChart
import com.example.ui.components.LiquidGlassAttributionBanner
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassEmptyState
import com.example.ui.components.LiquidGlassErrorCard
import com.example.ui.components.LiquidGlassIconCircleButton
import com.example.ui.components.LiquidGlassProgressRing
import com.example.ui.theme.CourseTint
import com.example.ui.theme.GlassBorderMid
import com.example.ui.theme.GlassWhiteHigh
import com.example.ui.theme.GlassWhiteMuted
import com.example.ui.theme.GlassWhiteSubtle
import com.example.ui.theme.LiquidAmber
import com.example.ui.theme.LiquidCyan
import com.example.ui.theme.LiquidEmerald
import com.example.ui.theme.LiquidIndigo
import com.example.ui.theme.LiquidRose
import com.example.ui.theme.LiquidViolet
import com.example.ui.viewmodel.AcademicDashboardSummary
import com.example.ui.viewmodel.UiState
import java.util.Locale

private val SimulatorGrades = listOf("A+", "A", "A-", "B+", "B", "B-", "C+", "C", "D+", "D", "F")

@Composable
fun AnalyticsScreen(
  dashboardState: UiState<AcademicDashboardSummary>,
  onBack: () -> Unit,
  onRetry: () -> Unit,
  onAddCourseClick: () -> Unit,
  onIncrementCourseTopic: (Course, Long) -> Unit,
  onMarkCourseCompleted: (Course) -> Unit,
  onManageCourseLectures: (Course) -> Unit = {},
  onSaveTargetGrade: (Course, String) -> Unit,
  contentBottomPadding: Dp,
) {
  BackHandler(onBack = onBack)

  var priorGpaInput by remember { mutableStateOf("3.20") }
  var priorCreditsInput by remember { mutableStateOf("45") }
  val gradeOverrides = remember { mutableStateMapOf<String, String>() }

  val priorGpa = priorGpaInput.toDoubleOrNull()?.coerceIn(0.0, 4.0) ?: 0.0
  val priorCredits = priorCreditsInput.toLongOrNull()?.coerceIn(0L, 300L) ?: 0L

  when (dashboardState) {
    is UiState.Loading -> {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = LiquidCyan)
      }
    }
    is UiState.Error -> {
      Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        LiquidGlassErrorCard(message = dashboardState.message, onRetry = onRetry)
      }
    }
    is UiState.Success -> {
      val summary = dashboardState.data
      val courses = summary.courses
      val exams = summary.exams

      val simulation = remember(courses, gradeOverrides.toMap(), priorGpa, priorCredits) {
        AcademicInsights.simulateCumulativeGpa(
          courses = courses,
          gradeOverrides = gradeOverrides,
          priorGpa = priorGpa,
          priorCredits = priorCredits,
        )
      }

      val studySummary = remember(courses, exams) {
        AcademicInsights.auditCourseStudyProgress(courses, exams)
      }

      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
        contentPadding = PaddingValues(
          start = 18.dp,
          end = 18.dp,
          top = 12.dp,
          bottom = contentBottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        item(key = "analytics_top_bar", contentType = "header") {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            LiquidGlassIconCircleButton(
              icon = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = "العودة",
              tint = LiquidCyan,
              onClick = onBack,
              modifier = Modifier.testTag("analytics_back_button"),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "تحليلات وتوقّع المعدل (GPA)",
                style = MaterialTheme.typography.headlineSmall,
                color = GlassWhiteHigh,
              )
              Text(
                text = "رسوم بيانية تفاعلية ومحاكاة المعدل التراكمي ومتابعة إنهاء المواد",
                style = MaterialTheme.typography.bodySmall,
                color = GlassWhiteMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        if (courses.isEmpty()) {
          item(key = "analytics_empty", contentType = "empty") {
            LiquidGlassEmptyState(
              title = "أضف موادك لتفعيل التحليلات وتوقّع GPA",
              subtitle = "بمجرد إضافة موادك وساعاتها المعتمدة ستظهر الرسوم البيانية التفاعلية ومُتوقِّع المعدل التراكمي.",
              actionLabel = "إضافة أول مادة",
              onAction = onAddCourseClick,
              actionTestTag = "analytics_empty_add_course",
            )
          }
        } else {
          // 1. Cumulative GPA Forecast Hero Card
          item(key = "analytics_gpa_hero", contentType = "gpa_hero") {
            val gpaTint = when {
              simulation.cumulativeGpa >= 3.5 -> LiquidEmerald
              simulation.cumulativeGpa >= 2.7 -> LiquidCyan
              simulation.cumulativeGpa >= 2.0 -> LiquidAmber
              else -> LiquidRose
            }
            LiquidGlassCard(
              modifier = Modifier.fillMaxWidth().testTag("analytics_gpa_hero_card"),
              cornerRadius = 30.dp,
              tintColor = gpaTint,
              accentIntensity = 0.18f,
              isHero = true,
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Icon(Icons.Rounded.AutoGraph, contentDescription = null, tint = gpaTint, modifier = Modifier.size(18.dp))
                      Text(
                        text = "المعدل التراكمي المتوقع",
                        style = MaterialTheme.typography.titleMedium,
                        color = GlassWhiteHigh,
                      )
                    }
                    Text(
                      text = simulation.tierLabelAr,
                      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                      color = gpaTint,
                    )
                    Text(
                      text = "الفصلي المتوقع: ${String.format(Locale.US, "%.2f", simulation.semesterGpa)} (${simulation.semesterCredits} س) • الإجمالي: ${simulation.totalCredits} س",
                      style = MaterialTheme.typography.bodySmall,
                      color = GlassWhiteMuted,
                    )
                    if (priorCredits > 0L) {
                      val isUp = simulation.deltaFromPrior >= 0.0
                      val deltaColor = if (isUp) LiquidEmerald else LiquidRose
                      val sign = if (isUp) "+" else ""
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                      ) {
                        Icon(
                          imageVector = if (isUp) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown,
                          contentDescription = null,
                          tint = deltaColor,
                          modifier = Modifier.size(16.dp),
                        )
                        Text(
                          text = "التغير عن السابق: $sign${String.format(Locale.US, "%.2f", simulation.deltaFromPrior)}",
                          style = MaterialTheme.typography.labelLarge,
                          color = deltaColor,
                        )
                      }
                    }
                  }
                  Spacer(modifier = Modifier.width(10.dp))
                  LiquidGlassProgressRing(
                    progress = (simulation.cumulativeGpa / 4.0).toFloat().coerceIn(0f, 1f),
                    accentColor = gpaTint,
                    size = 86.dp,
                    strokeWidth = 8.dp,
                    centerLabel = String.format(Locale.US, "%.2f", simulation.cumulativeGpa),
                  )
                }

                // Prior GPA & Credits Inputs
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  OutlinedTextField(
                    value = priorGpaInput,
                    onValueChange = { raw ->
                      if (raw.length <= 4 && raw.all { it.isDigit() || it == '.' }) {
                        priorGpaInput = raw
                      }
                    },
                    label = { Text("التراكمي السابق (من 4)", color = GlassWhiteMuted) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).testTag("analytics_prior_gpa_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                      focusedBorderColor = gpaTint,
                      unfocusedBorderColor = GlassBorderMid,
                      focusedContainerColor = Color.White.copy(alpha = 0.06f),
                      unfocusedContainerColor = Color.White.copy(alpha = 0.04f),
                      focusedTextColor = GlassWhiteHigh,
                      unfocusedTextColor = GlassWhiteHigh,
                      cursorColor = gpaTint,
                    ),
                  )
                  OutlinedTextField(
                    value = priorCreditsInput,
                    onValueChange = { raw ->
                      if (raw.length <= 3 && raw.all { it.isDigit() }) {
                        priorCreditsInput = raw
                      }
                    },
                    label = { Text("الساعات السابقة", color = GlassWhiteMuted) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).testTag("analytics_prior_credits_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                      focusedBorderColor = gpaTint,
                      unfocusedBorderColor = GlassBorderMid,
                      focusedContainerColor = Color.White.copy(alpha = 0.06f),
                      unfocusedContainerColor = Color.White.copy(alpha = 0.04f),
                      focusedTextColor = GlassWhiteHigh,
                      unfocusedTextColor = GlassWhiteHigh,
                      cursorColor = gpaTint,
                    ),
                  )
                }
              }
            }
          }

          // 2. Interactive Bar Chart
          item(key = "analytics_bar_chart", contentType = "chart_bar") {
            InteractiveCourseGlassBarChart(
              courses = courses,
              gradeOverrides = gradeOverrides,
            )
          }

          // 3. Interactive Trajectory Curve Chart
          item(key = "analytics_trajectory_chart", contentType = "chart_trajectory") {
            InteractiveTrajectoryAreaChart(
              priorGpa = priorGpa,
              semesterGpa = simulation.semesterGpa,
              cumulativeGpa = simulation.cumulativeGpa,
              exams = exams,
            )
          }

          // 4. Interactive Study Readiness Donut Chart
          item(key = "analytics_donut_chart", contentType = "chart_donut") {
            InteractiveStudyDonutChart(audits = studySummary.audits)
          }

          // 5. Smart Course & Lecture Completion Audit Header
          item(key = "analytics_study_audit_header", contentType = "section_header") {
            LiquidGlassCard(
              modifier = Modifier.fillMaxWidth().testTag("analytics_study_audit_summary"),
              cornerRadius = 24.dp,
              tintColor = if (studySummary.criticalAlertCourse != null) LiquidRose else LiquidEmerald,
              accentIntensity = 0.15f,
              contentPadding = PaddingValues(16.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Icon(
                  imageVector = if (studySummary.criticalAlertCourse != null) {
                    Icons.Rounded.NotificationsActive
                  } else if (studySummary.pendingCoursesCount == 0) {
                    Icons.Rounded.CheckCircle
                  } else {
                    Icons.Rounded.WarningAmber
                  },
                  contentDescription = null,
                  tint = if (studySummary.criticalAlertCourse != null) LiquidRose else if (studySummary.pendingCoursesCount == 0) LiquidEmerald else LiquidAmber,
                  modifier = Modifier.size(26.dp),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = "التحقق من إنهاء مذاكرة المواد والمحاضرات",
                    style = MaterialTheme.typography.titleMedium,
                    color = GlassWhiteHigh,
                  )
                  Text(
                    text = if (studySummary.pendingCoursesCount == 0) {
                      "رائع! تم تأكيد إنهاء مذاكرة جميع المواد (${studySummary.completedCoursesCount}/${courses.size})."
                    } else {
                      "مكتمل: ${studySummary.completedCoursesCount} مادة • قيد المذاكرة: ${studySummary.pendingCoursesCount} (متبقي ${studySummary.totalRemainingLectures} محاضرة)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = GlassWhiteMuted,
                  )
                }
              }
            }
          }

          items(
            items = studySummary.audits,
            key = { "audit_${it.course.id}" },
            contentType = { "audit_row" },
          ) { audit ->
            val tint = when (audit.severity) {
              StudyAlertSeverity.CRITICAL -> LiquidRose
              StudyAlertSeverity.WARNING -> LiquidAmber
              StudyAlertSeverity.COMPLETED -> LiquidEmerald
            }
            LiquidGlassCard(
              modifier = Modifier.fillMaxWidth().testTag("audit_course_card_${audit.course.id}"),
              cornerRadius = 22.dp,
              tintColor = tint,
              accentIntensity = 0.13f,
              contentPadding = PaddingValues(14.dp),
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                      text = audit.course.name,
                      style = MaterialTheme.typography.titleSmall,
                      color = GlassWhiteHigh,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = audit.messageAr,
                      style = MaterialTheme.typography.bodySmall,
                      color = tint,
                    )
                  }
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "${audit.course.completedTopics}/${audit.course.totalTopics}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = GlassWhiteHigh,
                  )
                }

                LinearProgressIndicator(
                  progress = { audit.course.progressFraction },
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                  color = tint,
                  trackColor = Color.White.copy(alpha = 0.14f),
                )

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  LiquidGlassChip(
                    text = "المحاضرات",
                    selected = false,
                    accentColor = CourseTint.fromKey(audit.course.colorKey).primary,
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    onClick = { onManageCourseLectures(audit.course) },
                    modifier = Modifier.weight(1f).testTag("audit_lectures_course_${audit.course.id}"),
                  )
                  if (!audit.isCompleted) {
                    LiquidGlassChip(
                      text = "+1",
                      selected = false,
                      accentColor = LiquidCyan,
                      onClick = { onIncrementCourseTopic(audit.course, 1L) },
                      modifier = Modifier.weight(0.7f),
                    )
                    LiquidGlassChip(
                      text = "إنهاء الكل ✓",
                      selected = true,
                      accentColor = LiquidEmerald,
                      onClick = { onMarkCourseCompleted(audit.course) },
                      modifier = Modifier.weight(1.25f).testTag("audit_complete_course_${audit.course.id}"),
                    )
                  }
                }
              }
            }
          }

          // 6. Interactive "What-If" Grade Simulator Per Course
          item(key = "analytics_simulator_header", contentType = "sim_header") {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "محاكاة تقديرات المواد (ماذا لو؟)",
                  style = MaterialTheme.typography.titleLarge,
                  color = GlassWhiteHigh,
                )
                Text(
                  text = "جرّب تغيير تقدير أي مادة لمشاهدة أثره الفوري على المعدل التراكمي",
                  style = MaterialTheme.typography.bodySmall,
                  color = GlassWhiteMuted,
                )
              }
              if (gradeOverrides.isNotEmpty()) {
                LiquidGlassIconCircleButton(
                  icon = Icons.Rounded.Refresh,
                  contentDescription = "إعادة تعيين المحاكاة",
                  tint = LiquidViolet,
                  onClick = { gradeOverrides.clear() },
                )
              }
            }
          }

          items(
            items = courses,
            key = { "sim_${it.id}" },
            contentType = { "sim_course" },
          ) { course ->
            val currentSimGrade = gradeOverrides[course.id] ?: course.targetGrade.ifBlank { "A" }
            val tint = CourseTint.fromKey(course.colorKey).primary
            val isChanged = gradeOverrides.containsKey(course.id) && gradeOverrides[course.id] != course.targetGrade

            LiquidGlassCard(
              modifier = Modifier.fillMaxWidth(),
              cornerRadius = 22.dp,
              tintColor = tint,
              accentIntensity = 0.12f,
              contentPadding = PaddingValues(14.dp),
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(Icons.Rounded.School, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                    Text(
                      text = "${course.name} (${course.creditHours} س)",
                      style = MaterialTheme.typography.titleSmall,
                      color = GlassWhiteHigh,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  if (isChanged) {
                    LiquidGlassChip(
                      text = "اعتماد $currentSimGrade",
                      selected = true,
                      accentColor = LiquidIndigo,
                      onClick = { onSaveTargetGrade(course, currentSimGrade) },
                    )
                  }
                }

                Row(
                  modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  SimulatorGrades.forEach { g ->
                    LiquidGlassChip(
                      text = g,
                      selected = currentSimGrade.equals(g, ignoreCase = true),
                      accentColor = tint,
                      onClick = { gradeOverrides[course.id] = g },
                    )
                  }
                }
              }
            }
          }
        }

        item(key = "analytics_attribution", contentType = "attribution") {
          LiquidGlassAttributionBanner()
        }
      }
    }
  }
}
