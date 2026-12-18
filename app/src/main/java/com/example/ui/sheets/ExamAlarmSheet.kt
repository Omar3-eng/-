package com.example.ui.sheets

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlarmAdd
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.alarm.ExamAlarmRecord
import com.example.alarm.ExamAlarmScheduler
import com.example.alarm.ExamLeadOption
import com.example.alarm.ScheduleAlarmResult
import com.example.data.model.Exam
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassPrimaryButton
import com.example.ui.components.formatExamDateAr
import com.example.ui.components.formatExamTimeAr
import com.example.ui.components.formatShortCountdownAr
import com.example.ui.theme.DeepSapphire
import com.example.ui.theme.GlassSheetScrim
import com.example.ui.theme.GlassWhiteHigh
import com.example.ui.theme.GlassWhiteMuted
import com.example.ui.theme.LiquidAmber
import com.example.ui.theme.LiquidCyan
import com.example.ui.theme.LiquidEmerald
import com.example.ui.theme.LiquidRose
import com.example.ui.theme.LiquidViolet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamAlarmSheet(
  exams: List<Exam>,
  scheduledAlarms: Map<String, ExamAlarmRecord>,
  onAlarmsUpdated: (Map<String, ExamAlarmRecord>) -> Unit,
  onDismiss: () -> Unit,
  onMessage: (String) -> Unit,
) {
  val context = LocalContext.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val nowMillis = remember(exams) { System.currentTimeMillis() }

  val upcomingExams = remember(exams, nowMillis) {
    exams.filter { !it.completed && it.examDateMillis > nowMillis }.sortedBy { it.examDateMillis }
  }

  var selectedLead by remember { mutableStateOf(ExamLeadOption.HOUR_1) }
  var hasNotificationPermission by remember {
    mutableStateOf(
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
          context,
          Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
      } else {
        true
      }
    )
  }
  var pendingPermissionAction by remember { mutableStateOf<(() -> Unit)?>(null) }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasNotificationPermission = granted
    if (granted) {
      pendingPermissionAction?.invoke()
      pendingPermissionAction = null
    } else {
      pendingPermissionAction = null
      onMessage("يرجى السماح بالإشعارات لتشغيل صوت وتنبيهات منبه الامتحانات")
    }
  }

  fun runWithPermission(action: () -> Unit) {
    if (hasNotificationPermission || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
      action()
    } else {
      pendingPermissionAction = action
      permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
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
        .widthIn(max = 620.dp)
        .align(Alignment.CenterHorizontally)
        .navigationBarsPadding()
        .imePadding()
        .padding(horizontal = 20.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.AlarmOn,
          contentDescription = null,
          tint = LiquidAmber,
          modifier = Modifier.size(26.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "منبه وتنبيهات الامتحانات",
            style = MaterialTheme.typography.headlineSmall,
            color = GlassWhiteHigh,
          )
          Text(
            text = "${scheduledAlarms.size} منبه مفعل من أصل ${upcomingExams.size} امتحان قادم",
            style = MaterialTheme.typography.bodySmall,
            color = GlassWhiteMuted,
          )
        }
      }

      if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        LiquidGlassCard(
          modifier = Modifier.fillMaxWidth(),
          cornerRadius = 20.dp,
          tintColor = LiquidRose,
          accentIntensity = 0.18f,
          contentPadding = PaddingValues(14.dp),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Rounded.NotificationsOff, contentDescription = null, tint = LiquidRose, modifier = Modifier.size(20.dp))
              Text(
                text = "إذن الإشعارات مطلوب لتنبيهك قبل الامتحان",
                style = MaterialTheme.typography.titleSmall,
                color = GlassWhiteHigh,
              )
            }
            LiquidGlassPrimaryButton(
              text = "تفعيل إذن الإشعارات الآن",
              accentColor = LiquidRose,
              onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
              modifier = Modifier.fillMaxWidth().testTag("exam_alarm_permission_button"),
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "موعد التذكير قبل الامتحان",
          style = MaterialTheme.typography.titleSmall,
          color = GlassWhiteMuted,
        )
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ExamLeadOption.entries.forEach { option ->
            LiquidGlassChip(
              text = option.labelAr,
              selected = selectedLead == option,
              accentColor = LiquidAmber,
              onClick = { selectedLead = option },
              modifier = Modifier.testTag("exam_alarm_lead_${option.minutes}"),
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        LiquidGlassChip(
          text = "تفعيل للكل (${upcomingExams.size})",
          selected = upcomingExams.isNotEmpty(),
          accentColor = LiquidEmerald,
          icon = Icons.Rounded.AlarmAdd,
          onClick = {
            if (upcomingExams.isEmpty()) {
              onMessage("لا توجد امتحانات قادمة لضبط المنبه لها")
            } else {
              runWithPermission {
                val count = ExamAlarmScheduler.scheduleAllUpcomingAlarms(
                  context = context,
                  exams = upcomingExams,
                  leadMinutes = selectedLead.minutes,
                )
                onAlarmsUpdated(ExamAlarmScheduler.getScheduledAlarms(context))
                onMessage("تم ضبط المنبه لـ $count امتحان (${selectedLead.labelAr})")
              }
            }
          },
          modifier = Modifier.weight(1.2f).testTag("exam_alarm_enable_all_button"),
        )
        LiquidGlassChip(
          text = "تجربة المنبه",
          selected = true,
          accentColor = LiquidCyan,
          icon = Icons.Rounded.PlayArrow,
          onClick = {
            runWithPermission {
              ExamAlarmScheduler.scheduleTestAlarm(context, delaySeconds = 3L)
              onMessage("سيصدر تنبيه وصوت منبه تجريبي خلال 3 ثوانٍ")
            }
          },
          modifier = Modifier.weight(1f).testTag("exam_alarm_test_button"),
        )
      }

      if (scheduledAlarms.isNotEmpty()) {
        OutlinedButton(
          onClick = {
            ExamAlarmScheduler.cancelAllAlarms(context)
            onAlarmsUpdated(ExamAlarmScheduler.getScheduledAlarms(context))
            onMessage("تم إيقاف جميع منبهات الامتحانات")
          },
          shape = RoundedCornerShape(18.dp),
          border = BorderStroke(1.dp, LiquidRose.copy(alpha = 0.50f)),
          modifier = Modifier.fillMaxWidth().height(46.dp).testTag("exam_alarm_cancel_all_button"),
        ) {
          Icon(Icons.Rounded.AlarmOff, contentDescription = null, tint = LiquidRose, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("إيقاف جميع المنبهات (${scheduledAlarms.size})", color = LiquidRose)
        }
      }

      if (upcomingExams.isEmpty()) {
        LiquidGlassCard(
          modifier = Modifier.fillMaxWidth(),
          cornerRadius = 22.dp,
          tintColor = LiquidViolet,
          accentIntensity = 0.12f,
          contentPadding = PaddingValues(18.dp),
        ) {
          Text(
            text = "لا توجد امتحانات قادمة حالياً. أضف امتحاناً جديداً لتفعيل المنبه التلقائي له.",
            style = MaterialTheme.typography.bodyMedium,
            color = GlassWhiteMuted,
          )
        }
      } else {
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 140.dp, max = 380.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          contentPadding = PaddingValues(bottom = 12.dp),
        ) {
          items(
            items = upcomingExams,
            key = { it.id },
            contentType = { "exam_alarm_row" },
          ) { exam ->
            val alarm = scheduledAlarms[exam.id]
            val isEnabled = alarm != null
            val cardTint = if (isEnabled) LiquidEmerald else LiquidAmber

            LiquidGlassCard(
              modifier = Modifier.fillMaxWidth().testTag("exam_alarm_card_${exam.id}"),
              cornerRadius = 20.dp,
              tintColor = cardTint,
              accentIntensity = if (isEnabled) 0.16f else 0.10f,
              contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
              onClick = {
                if (isEnabled) {
                  ExamAlarmScheduler.cancelExamAlarm(context, exam.id)
                  onAlarmsUpdated(ExamAlarmScheduler.getScheduledAlarms(context))
                  onMessage("تم إيقاف منبه ${exam.courseName}")
                } else {
                  runWithPermission {
                    when (ExamAlarmScheduler.scheduleExamAlarm(context, exam, selectedLead.minutes)) {
                      is ScheduleAlarmResult.Scheduled -> {
                        onAlarmsUpdated(ExamAlarmScheduler.getScheduledAlarms(context))
                        onMessage("تم ضبط منبه ${exam.courseName} (${selectedLead.labelAr})")
                      }
                      ScheduleAlarmResult.ExamAlreadyPassed -> {
                        onMessage("انتهى موعد هذا الامتحان بالفعل")
                      }
                    }
                  }
                }
              },
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                  Text(
                    text = "${exam.courseName} • ${exam.title}",
                    style = MaterialTheme.typography.titleSmall,
                    color = GlassWhiteHigh,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "${formatExamDateAr(exam.examDateMillis)} • ${formatExamTimeAr(exam.examDateMillis)} (${formatShortCountdownAr(exam.examDateMillis, false, nowMillis)})",
                    style = MaterialTheme.typography.bodySmall,
                    color = GlassWhiteMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = if (alarm != null) {
                      "منبه مفعل • ${ExamLeadOption.labelForMinutes(alarm.leadMinutes)}"
                    } else {
                      "اضغط لتفعيل المنبه (${selectedLead.labelAr})"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isEnabled) LiquidEmerald else LiquidAmber,
                  )
                }

                IconButton(
                  onClick = {
                    if (isEnabled) {
                      ExamAlarmScheduler.cancelExamAlarm(context, exam.id)
                      onAlarmsUpdated(ExamAlarmScheduler.getScheduledAlarms(context))
                      onMessage("تم إيقاف منبه ${exam.courseName}")
                    } else {
                      runWithPermission {
                        ExamAlarmScheduler.scheduleExamAlarm(context, exam, selectedLead.minutes)
                        onAlarmsUpdated(ExamAlarmScheduler.getScheduledAlarms(context))
                        onMessage("تم ضبط منبه ${exam.courseName} (${selectedLead.labelAr})")
                      }
                    }
                  },
                  modifier = Modifier.testTag("exam_alarm_toggle_${exam.id}"),
                ) {
                  Icon(
                    imageVector = if (isEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.AlarmAdd,
                    contentDescription = if (isEnabled) "إيقاف منبه الامتحان" else "تفعيل منبه الامتحان",
                    tint = if (isEnabled) LiquidEmerald else LiquidAmber,
                    modifier = Modifier.size(24.dp),
                  )
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(6.dp))
    }
  }
}
