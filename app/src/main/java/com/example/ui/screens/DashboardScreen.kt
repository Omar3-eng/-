package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.AcademicInsights
import com.example.data.StudyAlertSeverity
import com.example.data.model.Course
import com.example.data.model.Exam
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassEmptyState
import com.example.ui.components.LiquidGlassErrorCard
import com.example.ui.components.LiquidGlassIconCircleButton
import com.example.ui.components.LiquidGlassProgressRing
import com.example.ui.components.computeCountdown
import com.example.ui.components.formatExamDateAr
import com.example.ui.components.formatExamTimeAr
import com.example.ui.components.formatShortCountdownAr
import com.example.ui.components.greetingArForHour
import com.example.ui.components.urgencyColorForExam
import com.example.ui.theme.CourseTint
import com.example.ui.theme.GlassBorderHighlight
import com.example.ui.theme.GlassBorderMid
import com.example.ui.theme.GlassWhiteHigh
import com.example.ui.theme.GlassWhiteMuted
import com.example.ui.theme.LiquidAmber
import com.example.ui.theme.LiquidCyan
import com.example.ui.theme.LiquidCyanBright
import com.example.ui.theme.LiquidEmerald
import com.example.ui.theme.LiquidIndigo
import com.example.ui.theme.LiquidRose
import com.example.ui.theme.LiquidViolet
import com.example.ui.viewmodel.AcademicDashboardSummary
import com.example.ui.viewmodel.StudyPlanWithTasks
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.delay

@Composable
fun DashboardScreen(
  userDisplayName: String,
  dashboardState: UiState<AcademicDashboardSummary>,
  onRetry: () -> Unit,
  onAddCourseClick: () -> Unit,
  onAddExamClick: () -> Unit,
  onCourseClick: (Course) -> Unit,
  onIncrementCourseTopic: (Course, Long) -> Unit,
  onExamClick: (Exam) -> Unit,
  onAdjustReadiness: (Exam, Long) -> Unit,
  onNavigateToCourses: () -> Unit,
  onNavigateToExams: () -> Unit,
  onCreatePlanClick: () -> Unit = {},
  onNavigateToPlans: () -> Unit = {},
  onExportScheduleClick: () -> Unit = {},
  onOpenFocusTimerClick: () -> Unit = {},
  onOpenAnalyticsClick: () -> Unit = {},
  onOpenExamAlarmClick: () -> Unit = {},
  activeAlarmsCount: Int = 0,
  onMarkCourseCompleted: (Course) -> Unit = {},
  onManageCourseLectures: (Course) -> Unit = {},
  activePlan: StudyPlanWithTasks? = null,
  contentBottomPadding: Dp,
  listState: LazyListState = rememberLazyListState(),
) {
  when (dashboardState) {
    is UiState.Loading -> {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = LiquidCyan)
      }
    }
    is UiState.Error -> {
      Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        LiquidGlassErrorCard(
          message = dashboardState.message,
          onRetry = onRetry,
        )
      }
    }
    is UiState.Success -> {
      val summary = dashboardState.data
      val urgentExamsCount = remember(summary.exams) {
        val now = System.currentTimeMillis()
        val twoDaysCutoff = now + 48L * 60L * 60L * 1000L
        summary.exams.count { !it.completed && it.examDateMillis in now..twoDaysCutoff }
      }
      val upcomingList = remember(summary.exams) {
        summary.exams.filter { !it.completed }.take(3)
      }
      val previewCourses = remember(summary.courses) {
        summary.courses.take(4)
      }
      val studySummary = remember(summary.courses, summary.exams) {
        AcademicInsights.auditCourseStudyProgress(summary.courses, summary.exams)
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
        item(key = "dash_header", contentType = "header") {
          LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 26.dp,
            tintColor = LiquidCyan,
            accentIntensity = 0.11f,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = LiquidCyanBright,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = "${greetingArForHour()} • موادي",
                    style = MaterialTheme.typography.labelLarge,
                    color = LiquidCyanBright,
                  )
                }
                Text(
                  text = "أهلاً، ${userDisplayName.ifBlank { "طالبنا المجتهد" }}",
                  style = MaterialTheme.typography.headlineSmall,
                  color = GlassWhiteHigh,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              val avatarBrush = remember {
                Brush.linearGradient(
                  colors = listOf(LiquidCyan.copy(alpha = 0.35f), LiquidViolet.copy(alpha = 0.25f))
                )
              }
              Box(
                modifier = Modifier
                  .size(44.dp)
                  .clip(CircleShape)
                  .background(avatarBrush)
                  .border(1.2.dp, GlassBorderHighlight, CircleShape),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.School,
                  contentDescription = "الملخص الأكاديمي",
                  tint = GlassWhiteHigh,
                  modifier = Modifier.size(22.dp),
                )
              }
            }
          }
        }

        if (urgentExamsCount > 0) {
          item(key = "dash_urgent_banner", contentType = "alert") {
            LiquidGlassCard(
              modifier = Modifier.fillMaxWidth(),
              cornerRadius = 20.dp,
              tintColor = LiquidRose,
              accentIntensity = 0.18f,
              contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
              onClick = onNavigateToExams,
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.NotificationsActive,
                  contentDescription = null,
                  tint = LiquidRose,
                  modifier = Modifier.size(20.dp),
                )
                Text(
                  text = "تنبيه: لديك $urgentExamsCount امتحان خلال أقل من 48 ساعة",
                  style = MaterialTheme.typography.labelLarge,
                  color = GlassWhiteHigh,
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }

        item(key = "dash_quick_actions", contentType = "chips") {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              LiquidGlassChip(
                text = "+ إضافة مادة",
                selected = true,
                accentColor = LiquidCyan,
                icon = Icons.Rounded.Book,
                onClick = onAddCourseClick,
                modifier = Modifier.weight(1f).testTag("dashboard_add_course_chip"),
              )
              LiquidGlassChip(
                text = "+ جدولة امتحان",
                selected = summary.courses.isNotEmpty(),
                accentColor = LiquidViolet,
                icon = Icons.Rounded.Timer,
                onClick = {
                  if (summary.courses.isEmpty()) onAddCourseClick() else onAddExamClick()
                },
                modifier = Modifier.weight(1f).testTag("dashboard_add_exam_chip"),
              )
            }
            LiquidGlassChip(
              text = "+ عمل خطة دراسية",
              selected = true,
              accentColor = LiquidEmerald,
              icon = Icons.AutoMirrored.Rounded.EventNote,
              onClick = onCreatePlanClick,
              modifier = Modifier.fillMaxWidth().testTag("dashboard_create_plan_chip"),
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              LiquidGlassChip(
                text = "تصدير الامتحانات",
                selected = summary.exams.isNotEmpty(),
                accentColor = LiquidAmber,
                icon = Icons.Rounded.PictureAsPdf,
                onClick = onExportScheduleClick,
                modifier = Modifier.weight(1f).testTag("dashboard_export_exams_chip"),
              )
              LiquidGlassChip(
                text = "مؤقت التركيز",
                selected = true,
                accentColor = LiquidIndigo,
                icon = Icons.Rounded.HourglassBottom,
                onClick = onOpenFocusTimerClick,
                modifier = Modifier.weight(1f).testTag("dashboard_focus_timer_chip"),
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              LiquidGlassChip(
                text = if (activeAlarmsCount > 0) "منبه الامتحانات ($activeAlarmsCount)" else "منبه الامتحانات",
                selected = activeAlarmsCount > 0,
                accentColor = LiquidAmber,
                icon = Icons.Rounded.AlarmOn,
                onClick = onOpenExamAlarmClick,
                modifier = Modifier.weight(1f).testTag("dashboard_exam_alarm_chip"),
              )
              LiquidGlassChip(
                text = "تحليلات GPA",
                selected = true,
                accentColor = LiquidCyanBright,
                icon = Icons.Rounded.AutoGraph,
                onClick = onOpenAnalyticsClick,
                modifier = Modifier.weight(1f).testTag("dashboard_analytics_chip"),
              )
            }
          }
        }

        if (summary.courses.isNotEmpty()) {
          item(key = "dash_smart_study_alert", contentType = "study_alert") {
            val alertAudit = studySummary.criticalAlertCourse ?: studySummary.topPendingCourse
            val alertTint = when {
              studySummary.criticalAlertCourse != null -> LiquidRose
              alertAudit != null -> LiquidAmber
              else -> LiquidEmerald
            }
            LiquidGlassCard(
              modifier = Modifier.fillMaxWidth().testTag("dashboard_smart_study_alert_card"),
              cornerRadius = 24.dp,
              tintColor = alertTint,
              accentIntensity = 0.16f,
              contentPadding = PaddingValues(14.dp),
              onClick = onOpenAnalyticsClick,
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(
                    imageVector = when {
                      studySummary.criticalAlertCourse != null -> Icons.Rounded.NotificationsActive
                      alertAudit != null -> Icons.Rounded.WarningAmber
                      else -> Icons.Rounded.CheckCircle
                    },
                    contentDescription = null,
                    tint = alertTint,
                    modifier = Modifier.size(22.dp),
                  )
                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                      text = when {
                        studySummary.criticalAlertCourse != null -> "تنبيه ذكي: مذاكرة قبل الامتحان"
                        alertAudit != null -> "متابعة إنهاء محاضرات المواد"
                        else -> "تمت مذاكرة جميع المحاضرات ✓"
                      },
                      style = MaterialTheme.typography.titleSmall,
                      color = GlassWhiteHigh,
                    )
                    Text(
                      text = alertAudit?.let { "${it.course.name} — ${it.messageAr}" }
                        ?: "أتممت جميع محاضرات موادك الحالية (${studySummary.completedCoursesCount}/${summary.courses.size}) وجاهز للامتحانات.",
                      style = MaterialTheme.typography.bodySmall,
                      color = GlassWhiteMuted,
                    )
                  }
                }
                if (alertAudit != null && alertAudit.severity != StudyAlertSeverity.COMPLETED) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    LiquidGlassChip(
                      text = "المحاضرات",
                      selected = false,
                      accentColor = LiquidCyan,
                      icon = Icons.AutoMirrored.Rounded.MenuBook,
                      onClick = { onManageCourseLectures(alertAudit.course) },
                      modifier = Modifier.weight(1f),
                    )
                    LiquidGlassChip(
                      text = "إنهاء المادة ✓",
                      selected = true,
                      accentColor = LiquidEmerald,
                      onClick = { onMarkCourseCompleted(alertAudit.course) },
                      modifier = Modifier.weight(1.1f),
                    )
                  }
                }
              }
            }
          }
        }

        if (activePlan != null) {
          item(key = "dash_active_plan", contentType = "plan_preview") {
            val planTint = CourseTint.fromKey(activePlan.plan.colorKey).primary
            LiquidGlassCard(
              modifier = Modifier.fillMaxWidth().testTag("dashboard_active_plan_card"),
              cornerRadius = 24.dp,
              tintColor = planTint,
              accentIntensity = 0.14f,
              contentPadding = PaddingValues(14.dp),
              onClick = onNavigateToPlans,
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Text(
                    text = "خطتك الدراسية النشطة",
                    style = MaterialTheme.typography.labelMedium,
                    color = planTint,
                  )
                  Text(
                    text = activePlan.plan.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = GlassWhiteHigh,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "${activePlan.completedCount} من ${activePlan.totalCount} جلسة منجزة • ${activePlan.plan.dailyHours} س/يوم",
                    style = MaterialTheme.typography.bodySmall,
                    color = GlassWhiteMuted,
                  )
                }
                Spacer(modifier = Modifier.width(8.dp))
                LiquidGlassProgressRing(
                  progress = activePlan.progressFraction,
                  accentColor = planTint,
                  size = 48.dp,
                  strokeWidth = 4.5.dp,
                  centerLabel = "${activePlan.progressPercent}%",
                )
              }
            }
          }
        }

        if (summary.courses.isEmpty()) {
          item(key = "dash_empty", contentType = "empty") {
            LiquidGlassEmptyState(
              title = "ابدأ بتنظيم فصلك الدراسي",
              subtitle = "أضف موادك الجامعية الآن لتتابع تقدم المحاضرات، الجداول، وتستعد لامتحاناتك بعدّ تنازلي زجاجي أنيق.",
              actionLabel = "إضافة أول مادة دراسية",
              onAction = onAddCourseClick,
              actionTestTag = "dashboard_empty_add_course",
            )
          }
        } else {
          item(key = "dash_hero_exam", contentType = "hero") {
            val nextExam = summary.nextExam
            if (nextExam != null) {
              LiveCountdownHeroCard(
                exam = nextExam,
                onExamClick = { onExamClick(nextExam) },
                onAdjustReadiness = { nextVal -> onAdjustReadiness(nextExam, nextVal) },
              )
            } else {
              LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 28.dp,
                tintColor = LiquidEmerald,
                accentIntensity = 0.16f,
                isHero = true,
                onClick = onAddExamClick,
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Text(
                      text = "لا توجد امتحانات مجدولة حالياً",
                      style = MaterialTheme.typography.titleMedium,
                      color = GlassWhiteHigh,
                    )
                    Text(
                      text = "اضغط لإضافة موعد كويز أو امتحان منتصف الفصل أو النهائي.",
                      style = MaterialTheme.typography.bodySmall,
                      color = GlassWhiteMuted,
                    )
                  }
                  Icon(
                    imageVector = Icons.Rounded.EventAvailable,
                    contentDescription = "جدولة امتحان",
                    tint = LiquidEmerald,
                    modifier = Modifier.size(34.dp),
                  )
                }
              }
            }
          }

          item(key = "dash_metrics", contentType = "metrics") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                MetricGlassTile(
                  title = "المواد النشطة",
                  value = summary.courses.size.toString(),
                  icon = Icons.Rounded.School,
                  tint = LiquidCyan,
                  modifier = Modifier.weight(1f),
                )
                MetricGlassTile(
                  title = "الساعات المعتمدة",
                  value = summary.totalCreditHours.toString(),
                  icon = Icons.Rounded.Book,
                  tint = LiquidIndigo,
                  modifier = Modifier.weight(1f),
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                MetricGlassTile(
                  title = "إنجاز المحاضرات",
                  value = "${summary.averageCourseProgressPercent}%",
                  icon = Icons.Rounded.AutoGraph,
                  tint = LiquidEmerald,
                  modifier = Modifier.weight(1f),
                )
                MetricGlassTile(
                  title = "امتحانات قادمة",
                  value = summary.upcomingExamsCount.toString(),
                  icon = Icons.Rounded.Timer,
                  tint = LiquidAmber,
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }

          if (upcomingList.isNotEmpty()) {
            item(key = "dash_exams_section_header", contentType = "section_header") {
              SectionHeaderRow(
                title = "أقرب الامتحانات",
                actionLabel = "عرض الكل",
                onAction = onNavigateToExams,
              )
            }
            items(
              items = upcomingList,
              key = { "dash_exam_${it.id}" },
              contentType = { "exam_preview" },
            ) { exam ->
              UpcomingExamPreviewCard(
                exam = exam,
                onClick = { onExamClick(exam) },
              )
            }
          }

          item(key = "dash_courses_section_header", contentType = "section_header") {
            SectionHeaderRow(
              title = "متابعة المواد السريعة",
              actionLabel = "كل المواد",
              onAction = onNavigateToCourses,
            )
          }
          items(
            items = previewCourses,
            key = { "dash_course_${it.id}" },
            contentType = { "course_preview" },
          ) { course ->
            val tint = CourseTint.fromKey(course.colorKey).primary
            LiquidGlassCard(
              modifier = Modifier.fillMaxWidth(),
              cornerRadius = 24.dp,
              tintColor = tint,
              accentIntensity = 0.13f,
              contentPadding = PaddingValues(14.dp),
              onClick = { onCourseClick(course) },
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = course.name,
                      style = MaterialTheme.typography.titleMedium,
                      color = GlassWhiteHigh,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "${course.completedTopics} من ${course.totalTopics} محاضرة (${course.progressPercent}%)",
                      style = MaterialTheme.typography.bodySmall,
                      color = GlassWhiteMuted,
                    )
                  }
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    LiquidGlassIconCircleButton(
                      icon = Icons.Rounded.Remove,
                      contentDescription = "إنقاص محاضرة",
                      tint = GlassWhiteMuted,
                      onClick = { onIncrementCourseTopic(course, -1L) },
                    )
                    LiquidGlassIconCircleButton(
                      icon = Icons.Rounded.Add,
                      contentDescription = "إتمام محاضرة",
                      tint = tint,
                      onClick = { onIncrementCourseTopic(course, 1L) },
                    )
                  }
                }
                LinearProgressIndicator(
                  progress = { course.progressFraction },
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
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

@Composable
private fun LiveCountdownHeroCard(
  exam: Exam,
  onExamClick: () -> Unit,
  onAdjustReadiness: (Long) -> Unit,
) {
  var nowMillis by remember(exam.id) { mutableLongStateOf(System.currentTimeMillis()) }
  val withinOneDay = (exam.examDateMillis - nowMillis) in 1L..(24L * 60L * 60L * 1000L)

  LaunchedEffect(exam.id, exam.examDateMillis, withinOneDay) {
    while (true) {
      delay(if (withinOneDay) 1_000L else 15_000L)
      nowMillis = System.currentTimeMillis()
    }
  }

  val tint = urgencyColorForExam(exam.examDateMillis, exam.completed, nowMillis)
  val parts = computeCountdown(exam.examDateMillis, nowMillis)

  LiquidGlassCard(
    modifier = Modifier.fillMaxWidth().testTag("next_exam_hero_card"),
    cornerRadius = 32.dp,
    tintColor = tint,
    accentIntensity = 0.22f,
    isHero = true,
    onClick = onExamClick,
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(tint.copy(alpha = 0.24f))
            .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Timer,
              contentDescription = null,
              tint = tint,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "الامتحان القادم • ${exam.parsedType.labelAr}",
              style = MaterialTheme.typography.labelLarge,
              color = GlassWhiteHigh,
            )
          }
        }

        LiquidGlassProgressRing(
          progress = exam.readinessPercent / 100f,
          accentColor = tint,
          size = 56.dp,
          strokeWidth = 5.5.dp,
          centerLabel = "${exam.readinessPercent}%",
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = if (exam.courseCode.isNotBlank()) "${exam.courseCode} • ${exam.courseName}" else exam.courseName,
          style = MaterialTheme.typography.labelLarge,
          color = tint,
        )
        Text(
          text = exam.title,
          style = MaterialTheme.typography.headlineSmall,
          color = GlassWhiteHigh,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (parts.days > 0L) {
          CountdownBox(value = parts.days.toString(), label = "يوم", tint = tint, modifier = Modifier.weight(1f))
          CountdownBox(value = parts.hours.toString(), label = "ساعة", tint = tint, modifier = Modifier.weight(1f))
          CountdownBox(value = parts.minutes.toString(), label = "دقيقة", tint = tint, modifier = Modifier.weight(1f))
        } else {
          CountdownBox(value = parts.hours.toString(), label = "ساعة", tint = tint, modifier = Modifier.weight(1f))
          CountdownBox(value = parts.minutes.toString(), label = "دقيقة", tint = tint, modifier = Modifier.weight(1f))
          CountdownBox(value = parts.seconds.toString(), label = "ثانية", tint = tint, modifier = Modifier.weight(1f))
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(18.dp))
          .background(Color.White.copy(alpha = 0.08f))
          .border(1.dp, GlassBorderMid, RoundedCornerShape(18.dp))
          .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "${formatExamDateAr(exam.examDateMillis)} • ${formatExamTimeAr(exam.examDateMillis)}",
            style = MaterialTheme.typography.bodySmall,
            color = GlassWhiteHigh,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (exam.location.isNotBlank()) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.LocationOn,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(13.dp),
              )
              Text(
                text = exam.location,
                style = MaterialTheme.typography.labelMedium,
                color = GlassWhiteMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          LiquidGlassIconCircleButton(
            icon = Icons.Rounded.Remove,
            contentDescription = "تقليل الجاهزية",
            tint = GlassWhiteMuted,
            visualSize = 30.dp,
            onClick = { onAdjustReadiness((exam.readinessPercent - 10L).coerceAtLeast(0L)) },
          )
          LiquidGlassIconCircleButton(
            icon = Icons.Rounded.Add,
            contentDescription = "رفع الجاهزية",
            tint = tint,
            visualSize = 30.dp,
            onClick = { onAdjustReadiness((exam.readinessPercent + 10L).coerceAtMost(100L)) },
          )
        }
      }
    }
  }
}

@Composable
private fun UpcomingExamPreviewCard(
  exam: Exam,
  onClick: () -> Unit,
) {
  val nowMillis = remember(exam.id, exam.examDateMillis) { System.currentTimeMillis() }
  val tint = urgencyColorForExam(exam.examDateMillis, exam.completed, nowMillis)
  LiquidGlassCard(
    modifier = Modifier.fillMaxWidth(),
    cornerRadius = 24.dp,
    tintColor = tint,
    accentIntensity = 0.14f,
    contentPadding = PaddingValues(14.dp),
    onClick = onClick,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = "${exam.courseName} • ${exam.title}",
          style = MaterialTheme.typography.titleSmall,
          color = GlassWhiteHigh,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${formatExamDateAr(exam.examDateMillis)} • جاهزية ${exam.readinessPercent}%",
          style = MaterialTheme.typography.bodySmall,
          color = GlassWhiteMuted,
        )
      }
      Spacer(modifier = Modifier.width(8.dp))
      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(14.dp))
          .background(tint.copy(alpha = 0.22f))
          .border(1.dp, Color.White.copy(alpha = 0.40f), RoundedCornerShape(14.dp))
          .padding(horizontal = 10.dp, vertical = 6.dp),
      ) {
        Text(
          text = formatShortCountdownAr(exam.examDateMillis, exam.completed, nowMillis),
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = GlassWhiteHigh,
        )
      }
    }
  }
}

@Composable
private fun CountdownBox(
  value: String,
  label: String,
  tint: Color,
  modifier: Modifier = Modifier,
) {
  val boxBrush = remember(tint) {
    Brush.verticalGradient(
      colors = listOf(
        Color.White.copy(alpha = 0.20f),
        tint.copy(alpha = 0.14f),
      )
    )
  }
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(20.dp))
      .background(boxBrush)
      .border(1.1.dp, Color.White.copy(alpha = 0.48f), RoundedCornerShape(20.dp))
      .padding(vertical = 12.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = value,
        style = MaterialTheme.typography.displaySmall,
        color = GlassWhiteHigh,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = GlassWhiteMuted,
      )
    }
  }
}

@Composable
private fun MetricGlassTile(
  title: String,
  value: String,
  icon: ImageVector,
  tint: Color,
  modifier: Modifier = Modifier,
) {
  LiquidGlassCard(
    modifier = modifier,
    cornerRadius = 24.dp,
    tintColor = tint,
    accentIntensity = 0.15f,
    contentPadding = PaddingValues(14.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = value,
          style = MaterialTheme.typography.headlineSmall,
          color = GlassWhiteHigh,
        )
        Text(
          text = title,
          style = MaterialTheme.typography.bodySmall,
          color = GlassWhiteMuted,
        )
      }
      val tileBrush = remember(tint) {
        Brush.linearGradient(
          colors = listOf(tint.copy(alpha = 0.28f), Color.White.copy(alpha = 0.08f))
        )
      }
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(tileBrush)
          .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = GlassWhiteHigh,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}

@Composable
private fun SectionHeaderRow(
  title: String,
  actionLabel: String,
  onAction: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleLarge,
      color = GlassWhiteHigh,
    )
    LiquidGlassChip(
      text = actionLabel,
      selected = false,
      onClick = onAction,
    )
  }
}
