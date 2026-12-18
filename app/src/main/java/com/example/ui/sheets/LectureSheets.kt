package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Course
import com.example.data.model.CourseLecture
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassConfirmDialog
import com.example.ui.components.LiquidGlassIconCircleButton
import com.example.ui.components.LiquidGlassPrimaryButton
import com.example.ui.components.LiquidGlassProgressRing
import com.example.ui.theme.CourseTint
import com.example.ui.theme.DeepSapphire
import com.example.ui.theme.GlassBorderMid
import com.example.ui.theme.GlassSheetScrim
import com.example.ui.theme.GlassWhiteHigh
import com.example.ui.theme.GlassWhiteMuted
import com.example.ui.theme.GlassWhiteSubtle
import com.example.ui.theme.LiquidAmber
import com.example.ui.theme.LiquidCyan
import com.example.ui.theme.LiquidEmerald
import com.example.ui.theme.LiquidRose

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseLecturesSheet(
  course: Course,
  lectures: List<CourseLecture>,
  isMutating: Boolean,
  onDismiss: () -> Unit,
  onToggleLectureStudied: (CourseLecture) -> Unit,
  onAddLectureClick: () -> Unit,
  onEditLectureClick: (CourseLecture) -> Unit,
  onGenerateLecturesClick: (Long) -> Unit,
  onMarkAllStudiedClick: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val tint = CourseTint.fromKey(course.colorKey).primary

  val studiedCount = lectures.count { it.studied }
  val totalCount = lectures.size
  val pendingCount = (totalCount - studiedCount).coerceAtLeast(0)
  val allStudied = totalCount > 0 && pendingCount == 0
  val progressFraction = if (totalCount == 0) {
    course.progressFraction
  } else {
    (studiedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
  }
  val progressPercent = (progressFraction * 100f).toInt()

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
      // Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = if (course.code.isNotBlank()) "${course.code} • المحاضرات" else "سجل المحاضرات",
            style = MaterialTheme.typography.labelLarge,
            color = tint,
          )
          Text(
            text = course.name,
            style = MaterialTheme.typography.headlineSmall,
            color = GlassWhiteHigh,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        LiquidGlassProgressRing(
          progress = progressFraction,
          accentColor = if (allStudied) LiquidEmerald else tint,
          size = 54.dp,
          strokeWidth = 5.dp,
          centerLabel = "$progressPercent%",
        )
      }

      // Study Verification Banner
      val bannerColor = when {
        allStudied -> LiquidEmerald
        totalCount == 0 -> tint
        pendingCount <= 2 -> LiquidAmber
        else -> LiquidRose
      }
      LiquidGlassCard(
        modifier = Modifier.fillMaxWidth().testTag("lectures_verification_banner"),
        cornerRadius = 22.dp,
        tintColor = bannerColor,
        accentIntensity = 0.16f,
        contentPadding = PaddingValues(14.dp),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = if (allStudied) Icons.Rounded.CheckCircle else Icons.Rounded.NotificationsActive,
              contentDescription = null,
              tint = bannerColor,
              modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = when {
                  allStudied -> "تمت مذاكرة جميع محاضرات المادة ✓"
                  totalCount == 0 -> "أضف محاضرات المادة لمتابعة المذاكرة"
                  else -> "التحقق الذكي: متبقي $pendingCount من $totalCount محاضرة"
                },
                style = MaterialTheme.typography.titleSmall,
                color = GlassWhiteHigh,
              )
              Text(
                text = when {
                  allStudied -> "أنهيت $studiedCount من $totalCount محاضرة بنجاح وموثّق."
                  totalCount == 0 -> "يمكنك إنشاء قائمة تلقائية (${course.totalTopics} محاضرة) أو إضافة كل محاضرة بعنوانها."
                  else -> "اضغط على أي محاضرة لتحديث حالتها أو تأكيد مذاكرتها."
                },
                style = MaterialTheme.typography.bodySmall,
                color = GlassWhiteMuted,
              )
            }
          }

          if (totalCount > 0) {
            LinearProgressIndicator(
              progress = { progressFraction },
              modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
              color = bannerColor,
              trackColor = Color.White.copy(alpha = 0.14f),
            )
          }
        }
      }

      // Action Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        LiquidGlassChip(
          text = "+ إضافة محاضرة",
          selected = true,
          accentColor = tint,
          icon = Icons.Rounded.Add,
          onClick = onAddLectureClick,
          modifier = Modifier.weight(1f).testTag("lectures_add_button"),
        )
        if (pendingCount > 0) {
          LiquidGlassChip(
            text = "تأكيد مذاكرة الكل ✓",
            selected = true,
            accentColor = LiquidEmerald,
            icon = Icons.Rounded.CheckCircle,
            onClick = { if (!isMutating) onMarkAllStudiedClick() },
            modifier = Modifier.weight(1.25f).testTag("lectures_mark_all_button"),
          )
        } else if (totalCount == 0) {
          LiquidGlassChip(
            text = "توليد (${course.totalTopics})",
            selected = true,
            accentColor = LiquidCyan,
            icon = Icons.Rounded.AutoAwesome,
            onClick = { if (!isMutating) onGenerateLecturesClick(course.totalTopics.coerceIn(1L, 200L)) },
            modifier = Modifier.weight(1.1f).testTag("lectures_generate_button"),
          )
        }
      }

      if (lectures.isEmpty()) {
        LiquidGlassCard(
          modifier = Modifier.fillMaxWidth(),
          cornerRadius = 22.dp,
          tintColor = tint,
          accentIntensity = 0.10f,
          contentPadding = PaddingValues(18.dp),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = "لا توجد محاضرات مسجّلة بالاسم بعد",
              style = MaterialTheme.typography.titleMedium,
              color = GlassWhiteHigh,
            )
            Text(
              text = "أنشئ ${course.totalTopics} محاضرة مرقمة بضغطة واحدة أو أضف محاضرتك الأولى يدوياً مع ملاحظات المذاكرة.",
              style = MaterialTheme.typography.bodySmall,
              color = GlassWhiteMuted,
            )
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 160.dp, max = 420.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          contentPadding = PaddingValues(bottom = 12.dp),
        ) {
          items(
            items = lectures,
            key = { it.id },
            contentType = { "course_lecture" },
          ) { lecture ->
            val cardTint = if (lecture.studied) LiquidEmerald else tint
            LiquidGlassCard(
              modifier = Modifier.fillMaxWidth().testTag("lecture_card_${lecture.id}"),
              cornerRadius = 20.dp,
              tintColor = cardTint,
              accentIntensity = if (lecture.studied) 0.18f else 0.10f,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
              onClick = { onEditLectureClick(lecture) },
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                // Check / Studied Toggle Button (>= 48.dp touch target)
                IconButton(
                  onClick = { onToggleLectureStudied(lecture) },
                  modifier = Modifier.testTag("lecture_toggle_${lecture.id}"),
                ) {
                  Icon(
                    imageVector = if (lecture.studied) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (lecture.studied) "تمت مذاكرة المحاضرة" else "تأكيد مذاكرة المحاضرة",
                    tint = if (lecture.studied) LiquidEmerald else GlassWhiteMuted,
                    modifier = Modifier.size(26.dp),
                  )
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
                        .background(cardTint.copy(alpha = 0.22f))
                        .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                      Text(
                        text = "#${lecture.lectureNumber}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = GlassWhiteHigh,
                      )
                    }
                    Text(
                      text = if (lecture.studied) "تمت المذاكرة ✓" else "لم تُذاكر بعد",
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                      color = if (lecture.studied) LiquidEmerald else LiquidAmber,
                    )
                  }

                  Text(
                    text = lecture.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = GlassWhiteHigh,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )

                  if (lecture.notes.isNotBlank()) {
                    Text(
                      text = lecture.notes,
                      style = MaterialTheme.typography.bodySmall,
                      color = GlassWhiteMuted,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }

                IconButton(
                  onClick = { onEditLectureClick(lecture) },
                  modifier = Modifier.testTag("lecture_edit_${lecture.id}"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "تعديل المحاضرة",
                    tint = GlassWhiteMuted,
                    modifier = Modifier.size(18.dp),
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LectureFormSheet(
  course: Course,
  initialLecture: CourseLecture?,
  suggestedNumber: Long,
  isSaving: Boolean,
  onDismiss: () -> Unit,
  onSave: (CourseLecture) -> Unit,
  onDelete: ((CourseLecture) -> Unit)? = null,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val tint = CourseTint.fromKey(course.colorKey).primary

  var lectureNumber by remember(initialLecture, suggestedNumber) {
    mutableLongStateOf(initialLecture?.lectureNumber ?: suggestedNumber.coerceIn(1L, 200L))
  }
  var title by remember(initialLecture, suggestedNumber) {
    mutableStateOf(initialLecture?.title ?: "المحاضرة ${suggestedNumber.coerceIn(1L, 200L)}")
  }
  var notes by remember(initialLecture) { mutableStateOf(initialLecture?.notes ?: "") }
  var studied by remember(initialLecture) { mutableStateOf(initialLecture?.studied ?: false) }
  var validationError by remember { mutableStateOf<String?>(null) }
  var confirmDelete by remember { mutableStateOf(false) }

  if (confirmDelete && initialLecture != null && onDelete != null) {
    LiquidGlassConfirmDialog(
      title = "حذف المحاضرة",
      message = "هل تريد حذف \"${initialLecture.title}\" من مادة ${course.name}؟",
      confirmLabel = "حذف",
      onConfirm = {
        confirmDelete = false
        onDelete(initialLecture)
      },
      onDismiss = { confirmDelete = false },
    )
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
      Text(
        text = if (initialLecture == null) "إضافة محاضرة — ${course.name}" else "تعديل المحاضرة",
        style = MaterialTheme.typography.headlineSmall,
        color = GlassWhiteHigh,
      )

      if (validationError != null) {
        Text(
          text = validationError ?: "",
          style = MaterialTheme.typography.bodySmall,
          color = LiquidRose,
        )
      }

      // Lecture Number Stepper
      LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        tintColor = tint,
        accentIntensity = 0.12f,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = "رقم المحاضرة",
              style = MaterialTheme.typography.titleSmall,
              color = GlassWhiteHigh,
            )
            Text(
              text = "الترتيب داخل المادة (1 - 200)",
              style = MaterialTheme.typography.bodySmall,
              color = GlassWhiteMuted,
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            LiquidGlassIconCircleButton(
              icon = Icons.Rounded.Remove,
              contentDescription = "إنقاص رقم المحاضرة",
              tint = GlassWhiteMuted,
              onClick = { lectureNumber = (lectureNumber - 1L).coerceAtLeast(1L) },
            )
            Text(
              text = "#$lectureNumber",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = tint,
              modifier = Modifier.padding(horizontal = 10.dp),
            )
            LiquidGlassIconCircleButton(
              icon = Icons.Rounded.Add,
              contentDescription = "زيادة رقم المحاضرة",
              tint = tint,
              onClick = { lectureNumber = (lectureNumber + 1L).coerceAtMost(200L) },
            )
          }
        }
      }

      OutlinedTextField(
        value = title,
        onValueChange = { title = it; validationError = null },
        label = { Text("عنوان أو موضوع المحاضرة *", color = GlassWhiteMuted) },
        placeholder = { Text("مثال: مقدمة في تحليل الخوارزميات", color = GlassWhiteSubtle) },
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().testTag("lecture_title_input"),
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = tint,
          unfocusedBorderColor = GlassBorderMid,
          focusedContainerColor = Color.White.copy(alpha = 0.08f),
          unfocusedContainerColor = Color.White.copy(alpha = 0.04f),
          focusedTextColor = GlassWhiteHigh,
          unfocusedTextColor = GlassWhiteHigh,
          cursorColor = tint,
        ),
      )

      OutlinedTextField(
        value = notes,
        onValueChange = { notes = it.take(300) },
        label = { Text("ملاحظات أو نقاط المراجعة (اختياري)", color = GlassWhiteMuted) },
        placeholder = { Text("أهم القوانين أو الصفحات المطلوبة...", color = GlassWhiteSubtle) },
        minLines = 2,
        maxLines = 4,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().testTag("lecture_notes_input"),
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = tint,
          unfocusedBorderColor = GlassBorderMid,
          focusedContainerColor = Color.White.copy(alpha = 0.08f),
          unfocusedContainerColor = Color.White.copy(alpha = 0.04f),
          focusedTextColor = GlassWhiteHigh,
          unfocusedTextColor = GlassWhiteHigh,
          cursorColor = tint,
        ),
      )

      LiquidGlassChip(
        text = if (studied) "حالة المذاكرة: تمت مذاكرتها ✓" else "حالة المذاكرة: لم تُذاكر بعد",
        selected = studied,
        accentColor = if (studied) LiquidEmerald else LiquidAmber,
        icon = if (studied) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
        onClick = { studied = !studied },
        modifier = Modifier.fillMaxWidth().testTag("lecture_studied_chip"),
      )

      LiquidGlassPrimaryButton(
        text = if (isSaving) "جارٍ الحفظ..." else if (initialLecture == null) "حفظ المحاضرة" else "تحديث المحاضرة",
        accentColor = tint,
        enabled = !isSaving,
        onClick = {
          val cleanTitle = title.trim()
          if (cleanTitle.isEmpty()) {
            validationError = "يرجى إدخال عنوان المحاضرة"
            return@LiquidGlassPrimaryButton
          }
          onSave(
            (initialLecture ?: CourseLecture()).copy(
              courseId = course.id,
              courseName = course.name,
              lectureNumber = lectureNumber.coerceIn(1L, 200L),
              title = cleanTitle.take(140),
              notes = notes.trim().take(300),
              studied = studied,
            )
          )
        },
        modifier = Modifier.fillMaxWidth().testTag("lecture_save_button"),
      )

      if (initialLecture != null && onDelete != null) {
        OutlinedButton(
          onClick = { confirmDelete = true },
          enabled = !isMutatingAndSaved(isSaving),
          shape = RoundedCornerShape(20.dp),
          border = BorderStroke(1.dp, LiquidRose.copy(alpha = 0.55f)),
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("lecture_delete_button"),
        ) {
          Icon(imageVector = Icons.Rounded.DeleteOutline, contentDescription = null, tint = LiquidRose)
          Spacer(modifier = Modifier.width(8.dp))
          Text(text = "حذف المحاضرة", color = LiquidRose)
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
    }
  }
}

private fun isMutatingAndSaved(isSaving: Boolean): Boolean = isSaving
