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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.StudyTask
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassEmptyState
import com.example.ui.components.LiquidGlassErrorCard
import com.example.ui.components.LiquidGlassIconCircleButton
import com.example.ui.components.LiquidGlassPrimaryButton
import com.example.ui.components.LiquidGlassProgressRing
import com.example.ui.components.formatExamDateAr
import com.example.ui.theme.CourseTint
import com.example.ui.theme.DeepSapphire
import com.example.ui.theme.GlassSheetScrim
import com.example.ui.theme.GlassWhiteHigh
import com.example.ui.theme.GlassWhiteMuted
import com.example.ui.theme.LiquidCyan
import com.example.ui.theme.LiquidEmerald
import com.example.ui.theme.LiquidViolet
import com.example.ui.viewmodel.StudyPlanWithTasks
import com.example.ui.viewmodel.UiState

@Composable
fun StudyPlansScreen(
  studyPlansState: UiState<List<StudyPlanWithTasks>>,
  onRetry: () -> Unit,
  onCreatePlanClick: () -> Unit,
  onEditPlanClick: (StudyPlanWithTasks) -> Unit,
  onAddTaskToPlanClick: (StudyPlanWithTasks) -> Unit,
  onEditTaskClick: (StudyPlanWithTasks, StudyTask) -> Unit,
  onToggleTaskCompleted: (StudyTask) -> Unit,
  contentBottomPadding: Dp,
  listState: LazyListState = rememberLazyListState(),
) {
  var detailPlanId by remember { mutableStateOf<String?>(null) }

  when (studyPlansState) {
    is UiState.Loading -> {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = LiquidCyan)
      }
    }
    is UiState.Error -> {
      Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        LiquidGlassErrorCard(
          message = studyPlansState.message,
          onRetry = onRetry,
        )
      }
    }
    is UiState.Success -> {
      val plans = studyPlansState.data
      val inspectedPlan = detailPlanId?.let { id -> plans.firstOrNull { it.plan.id == id } }

      if (inspectedPlan != null) {
        StudyPlanDetailSheet(
          planWithTasks = inspectedPlan,
          onDismiss = { detailPlanId = null },
          onEditPlan = {
            detailPlanId = null
            onEditPlanClick(inspectedPlan)
          },
          onAddTask = { onAddTaskToPlanClick(inspectedPlan) },
          onEditTask = { task -> onEditTaskClick(inspectedPlan, task) },
          onToggleTaskCompleted = onToggleTaskCompleted,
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
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        item(key = "plans_header", contentType = "header") {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "الخطط الدراسية",
                style = MaterialTheme.typography.headlineMedium,
                color = GlassWhiteHigh,
              )
              Text(
                text = if (plans.isEmpty()) "نظّم وقتك ومراجعاتك يومياً" else "${plans.size} خطة • ${plans.sumOf { it.completedCount }}/${plans.sumOf { it.totalCount }} جلسة منجزة",
                style = MaterialTheme.typography.bodySmall,
                color = GlassWhiteMuted,
              )
            }
            LiquidGlassChip(
              text = "+ خطة جديدة",
              selected = true,
              accentColor = LiquidViolet,
              onClick = onCreatePlanClick,
              modifier = Modifier.testTag("plans_add_button"),
            )
          }
        }

        if (plans.isEmpty()) {
          item(key = "plans_empty", contentType = "empty") {
            LiquidGlassEmptyState(
              title = "اصنع خطتك الدراسية الآن",
              subtitle = "يمكنك توليد خطة ذكية تلقائياً بناءً على موادك ومواعيد امتحاناتك، أو تصميم جدول مذاكرة مخصص بالجلسات.",
              actionLabel = "إنشاء خطة دراسية",
              onAction = onCreatePlanClick,
              actionTestTag = "plans_empty_add_button",
            )
          }
        } else {
          items(
            items = plans,
            key = { it.plan.id },
            contentType = { "study_plan" },
          ) { item ->
            val plan = item.plan
            val tint = CourseTint.fromKey(plan.colorKey).primary
            val previewTasks = remember(item.tasks) {
              val pending = item.tasks.filter { !it.completed }
              if (pending.isNotEmpty()) pending.take(3) else item.tasks.take(3)
            }

            LiquidGlassCard(
              modifier = Modifier.fillMaxWidth().testTag("plan_card_${plan.id}"),
              cornerRadius = 28.dp,
              tintColor = tint,
              accentIntensity = 0.16f,
              onClick = { detailPlanId = plan.id },
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                      Box(
                        modifier = Modifier
                          .clip(RoundedCornerShape(10.dp))
                          .background(tint.copy(alpha = 0.24f))
                          .border(1.dp, Color.White.copy(alpha = 0.42f), RoundedCornerShape(10.dp))
                          .padding(horizontal = 8.dp, vertical = 3.dp),
                      ) {
                        Row(
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                          if (plan.autoGenerated) {
                            Icon(
                              imageVector = Icons.Rounded.AutoAwesome,
                              contentDescription = null,
                              tint = tint,
                              modifier = Modifier.size(12.dp),
                            )
                          }
                          Text(
                            text = if (plan.autoGenerated) "خطة ذكية" else "خطة مخصصة",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = GlassWhiteHigh,
                          )
                        }
                      }

                      Text(
                        text = "${plan.dailyHours} س/يوم • ${plan.totalDays} أيام",
                        style = MaterialTheme.typography.labelMedium,
                        color = GlassWhiteMuted,
                      )
                    }

                    Text(
                      text = plan.title,
                      style = MaterialTheme.typography.titleLarge,
                      color = GlassWhiteHigh,
                    )

                    if (plan.goalNote.isNotBlank()) {
                      Text(
                        text = plan.goalNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = GlassWhiteMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }

                  Spacer(modifier = Modifier.width(8.dp))
                  LiquidGlassProgressRing(
                    progress = item.progressFraction,
                    accentColor = tint,
                    size = 56.dp,
                    strokeWidth = 5.dp,
                    centerLabel = "${item.progressPercent}%",
                  )
                }

                LinearProgressIndicator(
                  progress = { item.progressFraction },
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(50)),
                  color = tint,
                  trackColor = Color.White.copy(alpha = 0.14f),
                )

                if (previewTasks.isNotEmpty()) {
                  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    previewTasks.forEach { task ->
                      StudyTaskRowCompact(
                        task = task,
                        onToggle = { onToggleTaskCompleted(task) },
                      )
                    }
                  }
                } else {
                  Text(
                    text = "لا توجد جلسات مضافة — اضغط لعرض الخطة وإضافة جلسات.",
                    style = MaterialTheme.typography.bodySmall,
                    color = GlassWhiteMuted,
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

@Composable
private fun StudyTaskRowCompact(
  task: StudyTask,
  onToggle: () -> Unit,
  onClick: (() -> Unit)? = null,
) {
  val taskTint = CourseTint.fromKey(task.colorKey).primary
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .background(Color.White.copy(alpha = 0.06f))
      .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    IconButton(onClick = onToggle) {
      Icon(
        imageVector = if (task.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
        contentDescription = if (task.completed) "إلغاء إتمام الجلسة" else "تحديد الجلسة كمكتملة",
        tint = if (task.completed) LiquidEmerald else taskTint,
        modifier = Modifier.size(22.dp),
      )
    }

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = task.title,
        style = MaterialTheme.typography.bodyMedium.copy(
          textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
        ),
        color = if (task.completed) GlassWhiteMuted else GlassWhiteHigh,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = "اليوم ${task.dayOffset + 1}",
          style = MaterialTheme.typography.labelSmall,
          color = taskTint,
        )
        if (task.courseName.isNotBlank()) {
          Text(
            text = "• ${task.courseName}",
            style = MaterialTheme.typography.labelSmall,
            color = GlassWhiteMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Schedule,
            contentDescription = null,
            tint = GlassWhiteMuted,
            modifier = Modifier.size(11.dp),
          )
          Spacer(modifier = Modifier.width(2.dp))
          Text(
            text = "${task.durationMinutes} د",
            style = MaterialTheme.typography.labelSmall,
            color = GlassWhiteMuted,
          )
        }
      }
    }

    if (onClick != null) {
      LiquidGlassIconCircleButton(
        icon = Icons.Rounded.Edit,
        contentDescription = "تعديل الجلسة",
        tint = GlassWhiteMuted,
        visualSize = 30.dp,
        onClick = onClick,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudyPlanDetailSheet(
  planWithTasks: StudyPlanWithTasks,
  onDismiss: () -> Unit,
  onEditPlan: () -> Unit,
  onAddTask: () -> Unit,
  onEditTask: (StudyTask) -> Unit,
  onToggleTaskCompleted: (StudyTask) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val plan = planWithTasks.plan
  val tint = CourseTint.fromKey(plan.colorKey).primary
  val groupedByDay = remember(planWithTasks.tasks) {
    planWithTasks.tasks.groupBy { it.dayOffset }.toSortedMap()
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = DeepSapphire,
    contentColor = GlassWhiteHigh,
    scrimColor = GlassSheetScrim,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 600.dp)
        .align(Alignment.CenterHorizontally)
        .navigationBarsPadding()
        .imePadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "${plan.dailyHours} ساعات يومياً • ${plan.totalDays} أيام",
            style = MaterialTheme.typography.labelLarge,
            color = tint,
          )
          Text(
            text = plan.title,
            style = MaterialTheme.typography.headlineSmall,
            color = GlassWhiteHigh,
          )
        }
        LiquidGlassIconCircleButton(
          icon = Icons.Rounded.Edit,
          contentDescription = "تعديل الخطة",
          tint = tint,
          onClick = onEditPlan,
        )
      }

      LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        tintColor = tint,
        accentIntensity = 0.14f,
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
              text = "الإنجاز: ${planWithTasks.completedCount} من ${planWithTasks.totalCount} جلسة",
              style = MaterialTheme.typography.titleMedium,
              color = GlassWhiteHigh,
            )
            if (plan.goalNote.isNotBlank()) {
              Text(
                text = plan.goalNote,
                style = MaterialTheme.typography.bodySmall,
                color = GlassWhiteMuted,
              )
            }
            if (plan.startDateMillis > 0L) {
              Text(
                text = "تبدأ في ${formatExamDateAr(plan.startDateMillis)}",
                style = MaterialTheme.typography.labelMedium,
                color = tint,
              )
            }
          }
          Spacer(modifier = Modifier.width(10.dp))
          LiquidGlassProgressRing(
            progress = planWithTasks.progressFraction,
            accentColor = tint,
            size = 58.dp,
            strokeWidth = 5.dp,
            centerLabel = "${planWithTasks.progressPercent}%",
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "جدول الجلسات",
          style = MaterialTheme.typography.titleMedium,
          color = GlassWhiteHigh,
        )
        LiquidGlassChip(
          text = "+ إضافة جلسة",
          selected = true,
          accentColor = tint,
          onClick = onAddTask,
          modifier = Modifier.testTag("plan_detail_add_task"),
        )
      }

      if (groupedByDay.isEmpty()) {
        Text(
          text = "لا توجد جلسات مذاكرة في هذه الخطة بعد.",
          style = MaterialTheme.typography.bodyMedium,
          color = GlassWhiteMuted,
        )
      } else {
        groupedByDay.forEach { (dayOffset, tasksForDay) ->
          val dayDateMillis = if (plan.startDateMillis > 0L) {
            plan.startDateMillis + dayOffset * 24L * 60L * 60L * 1000L
          } else {
            0L
          }
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = if (dayDateMillis > 0L) {
                "اليوم ${dayOffset + 1} • ${formatExamDateAr(dayDateMillis)}"
              } else {
                "اليوم ${dayOffset + 1}"
              },
              style = MaterialTheme.typography.labelLarge,
              color = tint,
            )
            tasksForDay.forEach { task ->
              StudyTaskRowCompact(
                task = task,
                onToggle = { onToggleTaskCompleted(task) },
                onClick = { onEditTask(task) },
              )
            }
          }
        }
      }

      LiquidGlassPrimaryButton(
        text = "تعديل أو حذف الخطة",
        accentColor = tint,
        onClick = onEditPlan,
        modifier = Modifier.fillMaxWidth(),
      )
      Spacer(modifier = Modifier.height(10.dp))
    }
  }
}
