package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EventSeat
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.Course
import com.example.data.model.Exam
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassEmptyState
import com.example.ui.components.LiquidGlassErrorCard
import com.example.ui.components.LiquidGlassIconCircleButton
import com.example.ui.components.LiquidGlassProgressRing
import com.example.ui.components.formatExamDayNumber
import com.example.ui.components.formatExamMonthAr
import com.example.ui.components.formatExamTimeAr
import com.example.ui.components.formatShortCountdownAr
import com.example.ui.components.urgencyColorForExam
import com.example.ui.sheets.ExamScoreDialog
import com.example.ui.theme.GlassWhiteHigh
import com.example.ui.theme.GlassWhiteMuted
import com.example.ui.theme.LiquidAmber
import com.example.ui.theme.LiquidCyan
import com.example.ui.theme.LiquidEmerald
import com.example.ui.theme.LiquidViolet
import com.example.ui.viewmodel.ExamFilter
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.delay

@Composable
fun ExamsScreen(
  coursesState: UiState<List<Course>>,
  examsState: UiState<List<Exam>>,
  selectedFilter: ExamFilter,
  onRetry: () -> Unit,
  onFilterSelected: (ExamFilter) -> Unit,
  onAddExamClick: () -> Unit,
  onAddCourseFirstClick: () -> Unit,
  onExamClick: (Exam) -> Unit,
  onAdjustReadiness: (Exam, Long) -> Unit,
  onToggleCompleted: (Exam, Boolean, Long, Long) -> Unit,
  onExportScheduleClick: () -> Unit = {},
  onOpenExamAlarmClick: () -> Unit = {},
  scheduledAlarmExamIds: Set<String> = emptySet(),
  contentBottomPadding: Dp,
  listState: LazyListState = rememberLazyListState(),
) {
  var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
  var examPendingScore by remember { mutableStateOf<Exam?>(null) }

  LaunchedEffect(Unit) {
    while (true) {
      delay(15_000L)
      nowMillis = System.currentTimeMillis()
    }
  }

  examPendingScore?.let { exam ->
    ExamScoreDialog(
      exam = exam,
      onDismiss = { examPendingScore = null },
      onConfirm = { score, maxScore ->
        examPendingScore = null
        onToggleCompleted(exam, true, score, maxScore)
      },
    )
  }

  when (examsState) {
    is UiState.Loading -> {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = LiquidCyan)
      }
    }
    is UiState.Error -> {
      Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        LiquidGlassErrorCard(
          message = examsState.message,
          onRetry = onRetry,
        )
      }
    }
    is UiState.Success -> {
      val allCourses = (coursesState as? UiState.Success)?.data ?: emptyList()
      val allExams = examsState.data
      val weekCutoff = nowMillis + 7L * 24L * 60L * 60L * 1000L

      val filterCounts = remember(allExams, nowMillis) {
        mapOf(
          ExamFilter.ALL to allExams.size,
          ExamFilter.UPCOMING to allExams.count { !it.completed },
          ExamFilter.THIS_WEEK to allExams.count {
            !it.completed && it.examDateMillis <= weekCutoff && it.examDateMillis >= nowMillis - 3_600_000L
          },
          ExamFilter.COMPLETED to allExams.count { it.completed },
        )
      }

      val filteredExams = remember(allExams, selectedFilter, nowMillis) {
        when (selectedFilter) {
          ExamFilter.ALL -> allExams
          ExamFilter.UPCOMING -> allExams.filter { !it.completed }
          ExamFilter.THIS_WEEK -> allExams.filter {
            !it.completed && it.examDateMillis <= weekCutoff && it.examDateMillis >= nowMillis - 3_600_000L
          }
          ExamFilter.COMPLETED -> allExams.filter { it.completed }
        }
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
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        item(key = "exams_header", contentType = "header") {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(
                text = "جدول الامتحانات",
                style = MaterialTheme.typography.headlineMedium,
                color = GlassWhiteHigh,
              )
              Text(
                text = "${allExams.count { !it.completed }} قادم • ${allExams.count { it.completed }} مكتمل",
                style = MaterialTheme.typography.bodySmall,
                color = GlassWhiteMuted,
              )
            }
            LiquidGlassChip(
              text = "+ امتحان جديد",
              selected = true,
              accentColor = LiquidViolet,
              onClick = {
                if (allCourses.isEmpty()) onAddCourseFirstClick() else onAddExamClick()
              },
              modifier = Modifier.testTag("exams_add_button"),
            )
          }
        }

        if (allExams.isNotEmpty()) {
          item(key = "exams_export_banner", contentType = "export_banner") {
            val upcomingOnly = allExams.filter { !it.completed }
            val nextUpcoming = upcomingOnly.minByOrNull { it.examDateMillis }
            val avgReady = if (upcomingOnly.isEmpty()) 100 else upcomingOnly.map { it.readinessPercent }.average().toInt()
            val accent = nextUpcoming?.let { urgencyColorForExam(it.examDateMillis, it.completed, nowMillis) } ?: LiquidCyan

            LiquidGlassCard(
              modifier = Modifier.fillMaxWidth(),
              cornerRadius = 24.dp,
              tintColor = LiquidCyan,
              accentIntensity = 0.14f,
              contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  modifier = Modifier.weight(1f),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  LiquidGlassProgressRing(
                    progress = avgReady / 100f,
                    accentColor = accent,
                    size = 48.dp,
                    strokeWidth = 4.5.dp,
                    centerLabel = "$avgReady%",
                  )
                  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                      text = if (nextUpcoming != null) "أقرب امتحان: ${nextUpcoming.courseName}" else "أتممت جميع امتحاناتك",
                      style = MaterialTheme.typography.titleSmall,
                      color = GlassWhiteHigh,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = if (nextUpcoming != null) {
                        "${formatShortCountdownAr(nextUpcoming.examDateMillis, false, nowMillis)} • جاهزية عامة $avgReady%"
                      } else {
                        "يمكنك تصدير السجل الكامل بصيغة PDF أو صورة"
                      },
                      style = MaterialTheme.typography.bodySmall,
                      color = GlassWhiteMuted,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  LiquidGlassChip(
                    text = if (scheduledAlarmExamIds.isNotEmpty()) "المنبه (${scheduledAlarmExamIds.size})" else "المنبه",
                    selected = scheduledAlarmExamIds.isNotEmpty(),
                    accentColor = LiquidAmber,
                    icon = Icons.Rounded.AlarmOn,
                    onClick = onOpenExamAlarmClick,
                    modifier = Modifier.testTag("exams_alarm_button"),
                  )
                  LiquidGlassChip(
                    text = "تصدير",
                    selected = true,
                    accentColor = LiquidCyan,
                    icon = Icons.Rounded.PictureAsPdf,
                    onClick = onExportScheduleClick,
                    modifier = Modifier.testTag("exams_export_button"),
                  )
                }
              }
            }
          }

          item(key = "exams_filters", contentType = "filters") {
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              ExamFilter.entries.forEach { filter ->
                val count = filterCounts[filter] ?: 0
                LiquidGlassChip(
                  text = "${filter.labelAr} ($count)",
                  selected = selectedFilter == filter,
                  accentColor = LiquidViolet,
                  onClick = { onFilterSelected(filter) },
                  modifier = Modifier.testTag("exam_filter_${filter.name.lowercase()}"),
                )
              }
            }
          }
        }

        if (allCourses.isEmpty()) {
          item(key = "exams_empty_courses", contentType = "empty") {
            LiquidGlassEmptyState(
              title = "أضف مادة دراسية أولاً",
              subtitle = "يرتبط كل امتحان بمادة دراسية؛ ابدأ بإضافة موادك ثم جدول امتحانات منتصف الفصل والنهائي.",
              actionLabel = "إضافة أول مادة",
              onAction = onAddCourseFirstClick,
              actionTestTag = "exams_empty_add_course",
            )
          }
        } else if (allExams.isEmpty()) {
          item(key = "exams_empty_list", contentType = "empty") {
            LiquidGlassEmptyState(
              title = "لا توجد امتحانات مجدولة",
              subtitle = "أضف مواعيد الكويزات وامتحانات منتصف الفصل والنهائي لتتابع العدّ التنازلي ونسبة الجاهزية.",
              actionLabel = "جدولة أول امتحان",
              onAction = onAddExamClick,
              actionTestTag = "exams_empty_add_exam",
            )
          }
        } else if (filteredExams.isEmpty()) {
          item(key = "exams_no_match", contentType = "empty") {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
              Text(
                text = "لا توجد امتحانات ضمن تصنيف \"${selectedFilter.labelAr}\".",
                style = MaterialTheme.typography.bodyLarge,
                color = GlassWhiteMuted,
              )
            }
          }
        } else {
          items(
            items = filteredExams,
            key = { it.id },
            contentType = { "exam" },
          ) { exam ->
            val tint = urgencyColorForExam(exam.examDateMillis, exam.completed, nowMillis)
            LiquidGlassCard(
              modifier = Modifier.fillMaxWidth().testTag("exam_card_${exam.id}"),
              cornerRadius = 28.dp,
              tintColor = tint,
              accentIntensity = 0.16f,
              onClick = { onExamClick(exam) },
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  val dateBadgeBrush = remember(tint) {
                    Brush.verticalGradient(
                      colors = listOf(tint.copy(alpha = 0.34f), Color.White.copy(alpha = 0.08f))
                    )
                  }
                  Box(
                    modifier = Modifier
                      .width(56.dp)
                      .clip(RoundedCornerShape(18.dp))
                      .background(dateBadgeBrush)
                      .border(1.1.dp, Color.White.copy(alpha = 0.48f), RoundedCornerShape(18.dp))
                      .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                      Text(
                        text = formatExamDayNumber(exam.examDateMillis),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = GlassWhiteHigh,
                      )
                      Text(
                        text = formatExamMonthAr(exam.examDateMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = GlassWhiteMuted,
                      )
                    }
                  }

                  Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Box(
                        modifier = Modifier
                          .clip(RoundedCornerShape(8.dp))
                          .background(tint.copy(alpha = 0.24f))
                          .padding(horizontal = 7.dp, vertical = 2.dp),
                      ) {
                        Text(
                          text = exam.parsedType.labelAr,
                          style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                          color = tint,
                        )
                      }
                      Text(
                        text = if (exam.courseCode.isNotBlank()) "${exam.courseCode} • ${exam.courseName}" else exam.courseName,
                        style = MaterialTheme.typography.labelMedium,
                        color = GlassWhiteMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    Text(
                      text = exam.title,
                      style = MaterialTheme.typography.titleLarge,
                      color = GlassWhiteHigh,
                    )
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      Text(
                        text = formatExamTimeAr(exam.examDateMillis),
                        style = MaterialTheme.typography.bodySmall,
                        color = GlassWhiteMuted,
                      )
                      Text(
                        text = "• ${formatShortCountdownAr(exam.examDateMillis, exam.completed, nowMillis)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = tint,
                      )
                      if (!exam.completed && exam.id in scheduledAlarmExamIds) {
                        Icon(
                          imageVector = Icons.Rounded.AlarmOn,
                          contentDescription = "منبه مفعل",
                          tint = LiquidAmber,
                          modifier = Modifier.size(14.dp),
                        )
                      }
                    }
                  }

                  IconButton(
                    onClick = {
                      if (exam.completed) {
                        onToggleCompleted(exam, false, exam.scoreObtained, exam.maxScore)
                      } else {
                        examPendingScore = exam
                      }
                    },
                  ) {
                    Icon(
                      imageVector = if (exam.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                      contentDescription = if (exam.completed) "إلغاء إتمام الامتحان" else "تسجيل اجتياز الامتحان",
                      tint = if (exam.completed) LiquidEmerald else GlassWhiteMuted,
                      modifier = Modifier.size(26.dp),
                    )
                  }
                }

                if (exam.location.isNotBlank() || exam.seatNumber.isNotBlank() || exam.syllabusTopics.isNotBlank()) {
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(14.dp))
                      .background(Color.White.copy(alpha = 0.06f))
                      .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    if (exam.location.isNotBlank() || exam.seatNumber.isNotBlank()) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                      ) {
                        if (exam.location.isNotBlank()) {
                          Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                          ) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
                            Text(text = exam.location, style = MaterialTheme.typography.bodySmall, color = GlassWhiteHigh)
                          }
                        }
                        if (exam.seatNumber.isNotBlank()) {
                          Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                          ) {
                            Icon(Icons.Rounded.EventSeat, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
                            Text(text = "مقعد ${exam.seatNumber}", style = MaterialTheme.typography.bodySmall, color = GlassWhiteMuted)
                          }
                        }
                      }
                    }
                    if (exam.syllabusTopics.isNotBlank()) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                      ) {
                        Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = GlassWhiteMuted, modifier = Modifier.size(14.dp))
                        Text(
                          text = exam.syllabusTopics,
                          style = MaterialTheme.typography.bodySmall,
                          color = GlassWhiteMuted,
                          maxLines = 2,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                    }
                  }
                }

                if (exam.completed && exam.scoreObtained > 0L) {
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(12.dp))
                      .background(LiquidEmerald.copy(alpha = 0.22f))
                      .border(1.dp, LiquidEmerald.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                      .padding(horizontal = 12.dp, vertical = 6.dp),
                  ) {
                    Text(
                      text = "الدرجة المحققة: ${exam.scoreObtained} / ${exam.maxScore}",
                      style = MaterialTheme.typography.labelLarge,
                      color = LiquidEmerald,
                    )
                  }
                } else if (!exam.completed) {
                  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text = "الجاهزية: ${exam.readinessPercent}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = GlassWhiteHigh,
                      )
                      Row(verticalAlignment = Alignment.CenterVertically) {
                        LiquidGlassIconCircleButton(
                          icon = Icons.Rounded.Remove,
                          contentDescription = "تقليل نسبة الجاهزية",
                          tint = GlassWhiteMuted,
                          onClick = { onAdjustReadiness(exam, (exam.readinessPercent - 10L).coerceAtLeast(0L)) },
                        )
                        LiquidGlassIconCircleButton(
                          icon = Icons.Rounded.Add,
                          contentDescription = "زيادة نسبة الجاهزية",
                          tint = tint,
                          onClick = { onAdjustReadiness(exam, (exam.readinessPercent + 10L).coerceAtMost(100L)) },
                        )
                      }
                    }
                    LinearProgressIndicator(
                      progress = { (exam.readinessPercent / 100f).coerceIn(0f, 1f) },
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
  }
}
