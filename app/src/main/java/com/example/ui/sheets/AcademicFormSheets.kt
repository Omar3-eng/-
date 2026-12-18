package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.Course
import com.example.data.model.Exam
import com.example.data.model.ExamType
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassConfirmDialog
import com.example.ui.components.LiquidGlassPrimaryButton
import com.example.ui.components.formatExamDateAr
import com.example.ui.components.formatExamTimeAr
import com.example.ui.theme.CourseTint
import com.example.ui.theme.DeepSapphire
import com.example.ui.theme.GlassBorderEdge
import com.example.ui.theme.GlassBorderMid
import com.example.ui.theme.GlassSheetScrim
import com.example.ui.theme.GlassWhiteHigh
import com.example.ui.theme.GlassWhiteMuted
import com.example.ui.theme.GlassWhiteSubtle
import com.example.ui.theme.LiquidCyan
import com.example.ui.theme.LiquidRose
import com.example.ui.theme.MidnightIndigo
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseFormSheet(
  initialCourse: Course?,
  isSaving: Boolean,
  onDismiss: () -> Unit,
  onSave: (Course) -> Unit,
  onDelete: ((Course) -> Unit)? = null,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var name by remember(initialCourse) { mutableStateOf(initialCourse?.name ?: "") }
  var code by remember(initialCourse) { mutableStateOf(initialCourse?.code ?: "") }
  var instructor by remember(initialCourse) { mutableStateOf(initialCourse?.instructor ?: "") }
  var semester by remember(initialCourse) { mutableStateOf(initialCourse?.semester ?: "خريف 2026") }
  var scheduleNote by remember(initialCourse) { mutableStateOf(initialCourse?.scheduleNote ?: "") }
  var targetGrade by remember(initialCourse) { mutableStateOf(initialCourse?.targetGrade ?: "A+") }
  var creditHours by remember(initialCourse) { mutableLongStateOf(initialCourse?.creditHours ?: 3L) }
  var totalTopics by remember(initialCourse) { mutableLongStateOf(initialCourse?.totalTopics ?: 12L) }
  var completedTopics by remember(initialCourse) { mutableLongStateOf(initialCourse?.completedTopics ?: 0L) }
  var colorKey by remember(initialCourse) { mutableStateOf(initialCourse?.colorKey ?: CourseTint.CYAN.key) }
  var validationError by remember { mutableStateOf<String?>(null) }
  var confirmDelete by remember { mutableStateOf(false) }

  if (confirmDelete && initialCourse != null && onDelete != null) {
    LiquidGlassConfirmDialog(
      title = "حذف المادة الدراسية",
      message = "هل تريد حذف مادة \"${initialCourse.name}\" وجميع الامتحانات المرتبطة بها؟ لا يمكن التراجع عن هذه الخطوة.",
      confirmLabel = "حذف نهائي",
      onConfirm = {
        confirmDelete = false
        onDelete(initialCourse)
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
        text = if (initialCourse == null) "إضافة مادة دراسية" else "تعديل بيانات المادة",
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

      GlassOutlinedField(
        value = name,
        onValueChange = { if (it.length <= 100) name = it },
        label = "اسم المادة *",
        placeholder = "مثال: هياكل البيانات والخوارزميات",
        modifier = Modifier.fillMaxWidth().testTag("course_name_input"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        GlassOutlinedField(
          value = code,
          onValueChange = { if (it.length <= 24) code = it },
          label = "رمز المادة",
          placeholder = "CS204",
          modifier = Modifier.weight(1f).testTag("course_code_input"),
        )
        GlassOutlinedField(
          value = targetGrade,
          onValueChange = { if (it.length <= 10) targetGrade = it },
          label = "التقدير المستهدف",
          placeholder = "A+",
          modifier = Modifier.weight(1f).testTag("course_grade_input"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        GlassOutlinedField(
          value = instructor,
          onValueChange = { if (it.length <= 80) instructor = it },
          label = "أستاذ المادة",
          placeholder = "د. طارق منصور",
          modifier = Modifier.weight(1f).testTag("course_instructor_input"),
        )
        GlassOutlinedField(
          value = semester,
          onValueChange = { if (it.length <= 40) semester = it },
          label = "الفصل الدراسي",
          placeholder = "خريف 2026",
          modifier = Modifier.weight(1f).testTag("course_semester_input"),
        )
      }

      GlassOutlinedField(
        value = scheduleNote,
        onValueChange = { if (it.length <= 120) scheduleNote = it },
        label = "جدول المحاضرات والقاعة",
        placeholder = "الأحد والثلاثاء 10:00 ص • قاعة 302",
        modifier = Modifier.fillMaxWidth().testTag("course_schedule_input"),
      )

      LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        tintColor = CourseTint.fromKey(colorKey).primary,
        accentIntensity = 0.10f,
        contentPadding = PaddingValues(14.dp),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          StepperRow(
            label = "الساعات المعتمدة",
            value = creditHours,
            onDecrement = { if (creditHours > 1L) creditHours-- },
            onIncrement = { if (creditHours < 12L) creditHours++ },
          )
          StepperRow(
            label = "إجمالي المحاضرات / الفصول",
            value = totalTopics,
            onDecrement = {
              if (totalTopics > 1L) {
                totalTopics--
                if (completedTopics > totalTopics) completedTopics = totalTopics
              }
            },
            onIncrement = { if (totalTopics < 200L) totalTopics++ },
          )
          StepperRow(
            label = "تمت مذاكرتها",
            value = completedTopics,
            onDecrement = { if (completedTopics > 0L) completedTopics-- },
            onIncrement = { if (completedTopics < totalTopics) completedTopics++ },
          )
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "لون الزجاج المميز للمادة",
          style = MaterialTheme.typography.titleSmall,
          color = GlassWhiteMuted,
        )
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          CourseTint.entries.forEach { tint ->
            val selected = tint.key == colorKey
            Box(
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(44.dp)
                .clip(CircleShape)
                .background(tint.primary.copy(alpha = if (selected) 0.9f else 0.45f))
                .border(
                  width = if (selected) 2.5.dp else 1.dp,
                  color = if (selected) GlassWhiteHigh else GlassBorderMid,
                  shape = CircleShape,
                )
                .clickable { colorKey = tint.key },
              contentAlignment = Alignment.Center,
            ) {
              if (selected) {
                Icon(
                  imageVector = Icons.Rounded.Check,
                  contentDescription = tint.labelAr,
                  tint = DeepSapphire,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
        }
      }

      LiquidGlassPrimaryButton(
        text = if (isSaving) "جارٍ الحفظ..." else if (initialCourse == null) "حفظ المادة" else "حفظ التعديلات",
        enabled = !isSaving,
        accentColor = CourseTint.fromKey(colorKey).primary,
        onClick = {
          if (name.trim().isEmpty()) {
            validationError = "يرجى إدخال اسم المادة الدراسية"
            return@LiquidGlassPrimaryButton
          }
          val model = (initialCourse ?: Course()).copy(
            name = name.trim(),
            code = code.trim(),
            instructor = instructor.trim(),
            creditHours = creditHours,
            semester = semester.trim(),
            colorKey = colorKey,
            completedTopics = completedTopics.coerceIn(0L, totalTopics),
            totalTopics = totalTopics,
            scheduleNote = scheduleNote.trim(),
            targetGrade = targetGrade.trim(),
          )
          onSave(model)
        },
        modifier = Modifier.fillMaxWidth().testTag("save_course_button"),
      )

      if (initialCourse != null && onDelete != null) {
        OutlinedButton(
          onClick = { confirmDelete = true },
          enabled = !isSaving,
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("delete_course_button"),
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, LiquidRose.copy(alpha = 0.6f)),
        ) {
          Icon(
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = null,
            tint = LiquidRose,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "حذف المادة واختباراتها",
            color = LiquidRose,
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamFormSheet(
  courses: List<Course>,
  initialExam: Exam?,
  preselectedCourseId: String? = null,
  isSaving: Boolean,
  onDismiss: () -> Unit,
  onSave: (Exam) -> Unit,
  onDelete: ((Exam) -> Unit)? = null,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  val defaultCourse = remember(courses, initialExam, preselectedCourseId) {
    courses.firstOrNull { it.id == (initialExam?.courseId ?: preselectedCourseId) } ?: courses.firstOrNull()
  }

  var selectedCourse by remember(defaultCourse) { mutableStateOf(defaultCourse) }
  var title by remember(initialExam) { mutableStateOf(initialExam?.title ?: "امتحان منتصف الفصل") }
  var examType by remember(initialExam) { mutableStateOf(initialExam?.parsedType ?: ExamType.MIDTERM) }
  var examDateMillis by remember(initialExam) {
    mutableLongStateOf(
      initialExam?.examDateMillis?.takeIf { it > 0L }
        ?: (System.currentTimeMillis() + 5L * 24L * 60L * 60L * 1000L)
    )
  }
  var location by remember(initialExam) { mutableStateOf(initialExam?.location ?: "") }
  var seatNumber by remember(initialExam) { mutableStateOf(initialExam?.seatNumber ?: "") }
  var syllabusTopics by remember(initialExam) { mutableStateOf(initialExam?.syllabusTopics ?: "") }
  var readiness by remember(initialExam) { mutableFloatStateOf((initialExam?.readinessPercent ?: 35L).toFloat()) }
  var validationError by remember { mutableStateOf<String?>(null) }

  var showDatePicker by remember { mutableStateOf(false) }
  var showTimePicker by remember { mutableStateOf(false) }
  var confirmDelete by remember { mutableStateOf(false) }

  if (confirmDelete && initialExam != null && onDelete != null) {
    LiquidGlassConfirmDialog(
      title = "حذف الامتحان",
      message = "هل تريد حذف \"${initialExam.title}\" لمادة ${initialExam.courseName}؟",
      confirmLabel = "حذف الامتحان",
      onConfirm = {
        confirmDelete = false
        onDelete(initialExam)
      },
      onDismiss = { confirmDelete = false },
    )
  }

  if (showDatePicker) {
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = examDateMillis)
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            datePickerState.selectedDateMillis?.let { pickedDateUtc ->
              val currentCal = Calendar.getInstance().apply { timeInMillis = examDateMillis }
              val pickedCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                timeInMillis = pickedDateUtc
              }
              currentCal.set(
                pickedCal.get(Calendar.YEAR),
                pickedCal.get(Calendar.MONTH),
                pickedCal.get(Calendar.DAY_OF_MONTH),
              )
              examDateMillis = currentCal.timeInMillis
            }
            showDatePicker = false
          }
        ) {
          Text("تأكيد", color = LiquidCyan)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) {
          Text("إلغاء", color = GlassWhiteMuted)
        }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }

  if (showTimePicker) {
    val cal = remember(examDateMillis) { Calendar.getInstance().apply { timeInMillis = examDateMillis } }
    val timePickerState = rememberTimePickerState(
      initialHour = cal.get(Calendar.HOUR_OF_DAY),
      initialMinute = cal.get(Calendar.MINUTE),
    )
    AlertDialog(
      onDismissRequest = { showTimePicker = false },
      containerColor = DeepSapphire,
      titleContentColor = GlassWhiteHigh,
      textContentColor = GlassWhiteHigh,
      title = { Text("اختر وقت الامتحان", style = MaterialTheme.typography.titleLarge) },
      text = {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
          TimePicker(state = timePickerState)
        }
      },
      confirmButton = {
        TextButton(
          onClick = {
            val updatedCal = Calendar.getInstance().apply {
              timeInMillis = examDateMillis
              set(Calendar.HOUR_OF_DAY, timePickerState.hour)
              set(Calendar.MINUTE, timePickerState.minute)
              set(Calendar.SECOND, 0)
            }
            examDateMillis = updatedCal.timeInMillis
            showTimePicker = false
          }
        ) {
          Text("تأكيد", color = LiquidCyan)
        }
      },
      dismissButton = {
        TextButton(onClick = { showTimePicker = false }) {
          Text("إلغاء", color = GlassWhiteMuted)
        }
      },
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
        text = if (initialExam == null) "جدولة امتحان جديد" else "تعديل بيانات الامتحان",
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

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "المادة الدراسية *",
          style = MaterialTheme.typography.titleSmall,
          color = GlassWhiteMuted,
        )
        if (courses.isEmpty()) {
          Text(
            text = "يرجى إضافة مادة دراسية أولاً قبل جدولة امتحان.",
            style = MaterialTheme.typography.bodyMedium,
            color = LiquidRose,
          )
        } else {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            courses.forEach { course ->
              val tint = CourseTint.fromKey(course.colorKey).primary
              val display = if (course.code.isNotBlank()) "${course.code} • ${course.name}" else course.name
              LiquidGlassChip(
                text = display,
                selected = selectedCourse?.id == course.id,
                accentColor = tint,
                onClick = { selectedCourse = course },
              )
            }
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "نوع التقييم",
          style = MaterialTheme.typography.titleSmall,
          color = GlassWhiteMuted,
        )
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ExamType.entries.forEach { type ->
            LiquidGlassChip(
              text = type.labelAr,
              selected = examType == type,
              onClick = {
                examType = type
                if (initialExam == null) {
                  title = when (type) {
                    ExamType.QUIZ -> "كويز"
                    ExamType.MIDTERM -> "امتحان منتصف الفصل"
                    ExamType.FINAL -> "الامتحان النهائي"
                    ExamType.LAB -> "الامتحان العملي"
                    ExamType.PROJECT -> "مناقشة المشروع"
                  }
                }
              },
            )
          }
        }
      }

      GlassOutlinedField(
        value = title,
        onValueChange = { if (it.length <= 120) title = it },
        label = "عنوان الامتحان *",
        placeholder = "امتحان منتصف الفصل",
        modifier = Modifier.fillMaxWidth().testTag("exam_title_input"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          onClick = { showDatePicker = true },
          modifier = Modifier.weight(1.3f).minimumInteractiveComponentSize().testTag("exam_date_picker_button"),
          shape = RoundedCornerShape(16.dp),
          color = MidnightIndigo,
          border = BorderStroke(1.dp, GlassBorderEdge),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.CalendarToday,
              contentDescription = "تاريخ الامتحان",
              tint = LiquidCyan,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = formatExamDateAr(examDateMillis),
              style = MaterialTheme.typography.bodySmall,
              color = GlassWhiteHigh,
            )
          }
        }

        Surface(
          onClick = { showTimePicker = true },
          modifier = Modifier.weight(0.9f).minimumInteractiveComponentSize().testTag("exam_time_picker_button"),
          shape = RoundedCornerShape(16.dp),
          color = MidnightIndigo,
          border = BorderStroke(1.dp, GlassBorderEdge),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Schedule,
              contentDescription = "وقت الامتحان",
              tint = LiquidCyan,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = formatExamTimeAr(examDateMillis),
              style = MaterialTheme.typography.bodySmall,
              color = GlassWhiteHigh,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        GlassOutlinedField(
          value = location,
          onValueChange = { if (it.length <= 120) location = it },
          label = "القاعة / المدرج",
          placeholder = "مدرج 2 - مبنى الهندسة",
          modifier = Modifier.weight(1.3f).testTag("exam_location_input"),
        )
        GlassOutlinedField(
          value = seatNumber,
          onValueChange = { if (it.length <= 40) seatNumber = it },
          label = "رقم المقعد",
          placeholder = "42",
          modifier = Modifier.weight(0.8f).testTag("exam_seat_input"),
        )
      }

      GlassOutlinedField(
        value = syllabusTopics,
        onValueChange = { if (it.length <= 300) syllabusTopics = it },
        label = "الفصول والمواضيع المطلوبة",
        placeholder = "الفصول 1 إلى 4 + تمارين المعمل",
        modifier = Modifier.fillMaxWidth().testTag("exam_syllabus_input"),
      )

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "نسبة الجاهزية للمذاكرة",
            style = MaterialTheme.typography.titleSmall,
            color = GlassWhiteMuted,
          )
          Text(
            text = "${readiness.toInt()}%",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = LiquidCyan,
          )
        }
        Slider(
          value = readiness,
          onValueChange = { readiness = it },
          valueRange = 0f..100f,
          colors = SliderDefaults.colors(
            thumbColor = LiquidCyan,
            activeTrackColor = LiquidCyan,
            inactiveTrackColor = Color.White.copy(alpha = 0.2f),
          ),
        )
      }

      LiquidGlassPrimaryButton(
        text = if (isSaving) "جارٍ الحفظ..." else if (initialExam == null) "جدولة الامتحان" else "حفظ التعديلات",
        enabled = !isSaving && courses.isNotEmpty(),
        onClick = {
          val chosenCourse = selectedCourse
          if (chosenCourse == null) {
            validationError = "يرجى اختيار المادة الدراسية"
            return@LiquidGlassPrimaryButton
          }
          if (title.trim().isEmpty()) {
            validationError = "يرجى إدخال عنوان الامتحان"
            return@LiquidGlassPrimaryButton
          }
          val model = (initialExam ?: Exam()).copy(
            courseId = chosenCourse.id,
            courseName = chosenCourse.name,
            courseCode = chosenCourse.code,
            title = title.trim(),
            examType = examType.code,
            examDateMillis = examDateMillis,
            location = location.trim(),
            seatNumber = seatNumber.trim(),
            syllabusTopics = syllabusTopics.trim(),
            readinessPercent = readiness.toInt().toLong(),
          )
          onSave(model)
        },
        modifier = Modifier.fillMaxWidth().testTag("save_exam_button"),
      )

      if (initialExam != null && onDelete != null) {
        OutlinedButton(
          onClick = { confirmDelete = true },
          enabled = !isSaving,
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("delete_exam_button"),
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, LiquidRose.copy(alpha = 0.6f)),
        ) {
          Icon(
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = null,
            tint = LiquidRose,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "حذف الامتحان",
            color = LiquidRose,
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}

@Composable
fun ExamScoreDialog(
  exam: Exam,
  onDismiss: () -> Unit,
  onConfirm: (scoreObtained: Long, maxScore: Long) -> Unit,
) {
  var scoreText by remember(exam) {
    mutableStateOf(if (exam.scoreObtained > 0L) exam.scoreObtained.toString() else "")
  }
  var maxText by remember(exam) {
    mutableStateOf(exam.maxScore.coerceAtLeast(1L).toString())
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = DeepSapphire,
    titleContentColor = GlassWhiteHigh,
    textContentColor = GlassWhiteMuted,
    title = {
      Text(
        text = "تسجيل اجتياز الامتحان",
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text = "${exam.courseName} — ${exam.title}",
          style = MaterialTheme.typography.bodyMedium,
          color = GlassWhiteHigh,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = scoreText,
            onValueChange = { scoreText = it.filter { ch -> ch.isDigit() }.take(4) },
            label = { Text("الدرجة (اختياري)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = LiquidCyan,
              unfocusedBorderColor = GlassBorderMid,
              focusedTextColor = GlassWhiteHigh,
              unfocusedTextColor = GlassWhiteHigh,
            ),
          )
          OutlinedTextField(
            value = maxText,
            onValueChange = { maxText = it.filter { ch -> ch.isDigit() }.take(4) },
            label = { Text("النهاية العظمى") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = LiquidCyan,
              unfocusedBorderColor = GlassBorderMid,
              focusedTextColor = GlassWhiteHigh,
              unfocusedTextColor = GlassWhiteHigh,
            ),
          )
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = {
          val maxVal = (maxText.toLongOrNull() ?: 100L).coerceIn(1L, 1000L)
          val scoreVal = (scoreText.toLongOrNull() ?: 0L).coerceIn(0L, 1000L)
          onConfirm(scoreVal, maxVal)
        }
      ) {
        Text("تأكيد الاجتياز", color = LiquidCyan, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("إلغاء", color = GlassWhiteMuted)
      }
    },
  )
}

@Composable
private fun GlassOutlinedField(
  value: String,
  onValueChange: (String) -> Unit,
  label: String,
  placeholder: String,
  modifier: Modifier = Modifier,
) {
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    label = { Text(label, color = GlassWhiteMuted) },
    placeholder = { Text(placeholder, color = GlassWhiteSubtle) },
    singleLine = true,
    shape = RoundedCornerShape(16.dp),
    modifier = modifier,
    colors = OutlinedTextFieldDefaults.colors(
      focusedBorderColor = LiquidCyan,
      unfocusedBorderColor = GlassBorderMid,
      focusedContainerColor = Color.White.copy(alpha = 0.06f),
      unfocusedContainerColor = Color.White.copy(alpha = 0.04f),
      focusedTextColor = GlassWhiteHigh,
      unfocusedTextColor = GlassWhiteHigh,
      cursorColor = LiquidCyan,
    ),
  )
}

@Composable
private fun StepperRow(
  label: String,
  value: Long,
  onDecrement: () -> Unit,
  onIncrement: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = GlassWhiteHigh,
      modifier = Modifier.weight(1f),
    )
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      IconButton(onClick = onDecrement) {
        Icon(
          imageVector = Icons.Rounded.Remove,
          contentDescription = "إنقاص $label",
          tint = GlassWhiteHigh,
          modifier = Modifier.size(20.dp),
        )
      }
      Text(
        text = value.toString(),
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = LiquidCyan,
      )
      IconButton(onClick = onIncrement) {
        Icon(
          imageVector = Icons.Rounded.Add,
          contentDescription = "زيادة $label",
          tint = LiquidCyan,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}
