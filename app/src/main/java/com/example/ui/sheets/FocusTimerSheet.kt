package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Course
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassPrimaryButton
import com.example.ui.components.LiquidGlassProgressRing
import com.example.ui.theme.CourseTint
import com.example.ui.theme.DeepSapphire
import com.example.ui.theme.GlassSheetScrim
import com.example.ui.theme.GlassWhiteHigh
import com.example.ui.theme.GlassWhiteMuted
import com.example.ui.theme.LiquidCyan
import com.example.ui.theme.LiquidEmerald
import kotlinx.coroutines.delay
import java.util.Locale

private val FocusPresetsMinutes = listOf(25, 45, 60)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusTimerSheet(
  courses: List<Course>,
  onDismiss: () -> Unit,
  onCompleteLectureForCourse: (Course) -> Unit,
  onMessage: (String) -> Unit = {},
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedCourse by remember(courses) { mutableStateOf(courses.firstOrNull()) }
  var selectedMinutes by remember { mutableIntStateOf(25) }
  var remainingSeconds by remember { mutableIntStateOf(25 * 60) }
  var isRunning by remember { mutableStateOf(false) }

  val totalSeconds = (selectedMinutes * 60).coerceAtLeast(1)
  val progress = 1f - (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
  val accentColor = selectedCourse?.let { CourseTint.fromKey(it.colorKey).primary } ?: LiquidCyan

  LaunchedEffect(isRunning) {
    while (isRunning && remainingSeconds > 0) {
      delay(1_000L)
      remainingSeconds -= 1
    }
    if (isRunning && remainingSeconds == 0) {
      isRunning = false
      onMessage("أحسنت! أتممت جلسة تركيز مدتها $selectedMinutes دقيقة")
    }
  }

  val formattedClock = remember(remainingSeconds) {
    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    String.format(Locale.US, "%02d:%02d", mins, secs)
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
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(Icons.Rounded.Timer, contentDescription = null, tint = accentColor, modifier = Modifier.size(22.dp))
        Column {
          Text(
            text = "مؤقت التركيز الذكي (بومودورو)",
            style = MaterialTheme.typography.headlineSmall,
            color = GlassWhiteHigh,
          )
          Text(
            text = "خصّص جلسة مذاكرة عميقة واربطها بمادتك الدراسية",
            style = MaterialTheme.typography.bodySmall,
            color = GlassWhiteMuted,
          )
        }
      }

      if (courses.isNotEmpty()) {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "المادة المستهدفة",
            style = MaterialTheme.typography.titleSmall,
            color = GlassWhiteMuted,
          )
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            courses.forEach { course ->
              LiquidGlassChip(
                text = course.name,
                selected = selectedCourse?.id == course.id,
                accentColor = CourseTint.fromKey(course.colorKey).primary,
                onClick = { selectedCourse = course },
              )
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FocusPresetsMinutes.forEach { mins ->
          LiquidGlassChip(
            text = "$mins دقيقة",
            selected = selectedMinutes == mins,
            accentColor = accentColor,
            onClick = {
              isRunning = false
              selectedMinutes = mins
              remainingSeconds = mins * 60
            },
            modifier = Modifier.weight(1f).testTag("focus_preset_$mins"),
          )
        }
      }

      LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 28.dp,
        tintColor = accentColor,
        accentIntensity = 0.16f,
        contentPadding = PaddingValues(22.dp),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          LiquidGlassProgressRing(
            progress = progress,
            accentColor = if (remainingSeconds == 0) LiquidEmerald else accentColor,
            size = 164.dp,
            strokeWidth = 10.dp,
            centerLabel = formattedClock,
          )
          Text(
            text = when {
              remainingSeconds == 0 -> "اكتملت الجلسة بنجاح!"
              isRunning -> "ركّز الآن • ${selectedCourse?.name ?: "مذاكرة عامة"}"
              else -> "جاهز للبدء • $selectedMinutes دقيقة"
            },
            style = MaterialTheme.typography.titleMedium,
            color = GlassWhiteHigh,
            textAlign = TextAlign.Center,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        LiquidGlassPrimaryButton(
          text = if (isRunning) "إيقاف مؤقت" else if (remainingSeconds < totalSeconds && remainingSeconds > 0) "متابعة" else "بدء الجلسة",
          icon = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
          accentColor = accentColor,
          onClick = {
            if (remainingSeconds == 0) {
              remainingSeconds = selectedMinutes * 60
            }
            isRunning = !isRunning
          },
          modifier = Modifier.weight(1f).testTag("focus_timer_toggle_button"),
        )

        OutlinedButton(
          onClick = {
            isRunning = false
            remainingSeconds = selectedMinutes * 60
          },
          modifier = Modifier.height(52.dp).testTag("focus_timer_reset_button"),
          shape = RoundedCornerShape(18.dp),
          border = BorderStroke(1.dp, GlassWhiteMuted.copy(alpha = 0.45f)),
        ) {
          Icon(Icons.Rounded.Refresh, contentDescription = "إعادة ضبط المؤقت", tint = GlassWhiteHigh)
          Spacer(modifier = Modifier.width(6.dp))
          Text("إعادة", color = GlassWhiteHigh, style = MaterialTheme.typography.labelLarge)
        }
      }

      selectedCourse?.let { course ->
        OutlinedButton(
          onClick = {
            onCompleteLectureForCourse(course)
            onMessage("تم احتساب +1 محاضرة منجزة لمادة ${course.name}")
          },
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("focus_timer_complete_lecture_button"),
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, LiquidEmerald.copy(alpha = 0.6f)),
        ) {
          Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = LiquidEmerald, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "تسجيل إتمام +1 محاضرة (${course.name})",
            color = LiquidEmerald,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))
    }
  }
}
