package com.example.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.Course
import com.example.data.model.CourseLecture
import com.example.data.model.Exam
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassEmptyState
import com.example.ui.components.LiquidGlassErrorCard
import com.example.ui.components.LiquidGlassIconCircleButton
import com.example.ui.components.LiquidGlassPrimaryButton
import com.example.ui.components.LiquidGlassProgressRing
import com.example.ui.components.formatExamDateAr
import com.example.ui.components.formatShortCountdownAr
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
import com.example.ui.theme.LiquidViolet
import com.example.ui.viewmodel.CourseSortOption
import com.example.ui.viewmodel.UiState

@Composable
fun CoursesScreen(
  coursesState: UiState<List<Course>>,
  examsState: UiState<List<Exam>>,
  lecturesState: UiState<List<CourseLecture>> = UiState.Success(emptyList()),
  searchQuery: String,
  selectedSemester: String?,
  selectedSort: CourseSortOption,
  onRetry: () -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onSemesterSelected: (String?) -> Unit,
  onSortSelected: (CourseSortOption) -> Unit,
  onAddCourseClick: () -> Unit,
  onEditCourseClick: (Course) -> Unit,
  onAddExamForCourse: (Course) -> Unit,
  onManageLecturesClick: (Course) -> Unit = {},
  onIncrementCourseTopic: (Course, Long) -> Unit,
  onMarkCourseCompleted: (Course) -> Unit = {},
  onExamClick: (Exam) -> Unit,
  contentBottomPadding: Dp,
  listState: LazyListState = rememberLazyListState(),
) {
  var detailCourseId by remember { mutableStateOf<String?>(null) }

  when (coursesState) {
    is UiState.Loading -> {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = LiquidCyan)
      }
    }
    is UiState.Error -> {
      Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        LiquidGlassErrorCard(
          message = coursesState.message,
          onRetry = onRetry,
        )
      }
    }
    is UiState.Success -> {
      val allCourses = coursesState.data
      val allExams = (examsState as? UiState.Success)?.data ?: emptyList()
      val allLectures = (lecturesState as? UiState.Success)?.data ?: emptyList()
      val lecturesByCourse = remember(allLectures) {
        allLectures.groupBy { it.courseId }
      }
      val semesters = remember(allCourses) {
        allCourses.mapNotNull { it.semester.takeIf(String::isNotBlank) }.distinct()
      }
      val filteredCourses = remember(allCourses, searchQuery, selectedSemester, selectedSort) {
        val base = allCourses.filter { course ->
          val matchesQuery = searchQuery.isBlank() ||
            course.name.contains(searchQuery, ignoreCase = true) ||
            course.code.contains(searchQuery, ignoreCase = true) ||
            course.instructor.contains(searchQuery, ignoreCase = true)
          val matchesSem = selectedSemester == null || course.semester == selectedSemester
          matchesQuery && matchesSem
        }
        when (selectedSort) {
          CourseSortOption.NEWEST -> base
          CourseSortOption.PROGRESS -> base.sortedByDescending { it.progressPercent }
          CourseSortOption.CREDITS -> base.sortedByDescending { it.creditHours }
        }
      }

      val inspectedCourse = detailCourseId?.let { id -> allCourses.firstOrNull { it.id == id } }
      if (inspectedCourse != null) {
        val inspectedLectures = lecturesByCourse[inspectedCourse.id] ?: emptyList()
        CourseDetailSheet(
          course = inspectedCourse,
          linkedExams = allExams.filter { it.courseId == inspectedCourse.id },
          linkedLecturesCount = inspectedLectures.size,
          studiedLecturesCount = inspectedLectures.count { it.studied },
          onDismiss = { detailCourseId = null },
          onIncrementCourseTopic = { delta -> onIncrementCourseTopic(inspectedCourse, delta) },
          onMarkCourseCompleted = { onMarkCourseCompleted(inspectedCourse) },
          onManageLectures = {
            detailCourseId = null
            onManageLecturesClick(inspectedCourse)
          },
          onEditCourse = {
            detailCourseId = null
            onEditCourseClick(inspectedCourse)
          },
          onAddExam = {
            detailCourseId = null
            onAddExamForCourse(inspectedCourse)
          },
          onExamClick = { exam ->
            detailCourseId = null
            onExamClick(exam)
          },
        )
      }

      val upcomingCountByCourse = remember(allExams) {
        allExams.filter { !it.completed }.groupingBy { it.courseId }.eachCount()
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
        item(key = "courses_header", contentType = "header") {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(
                text = "المواد الجامعية",
                style = MaterialTheme.typography.headlineMedium,
                color = GlassWhiteHigh,
              )
              Text(
                text = "${allCourses.size} مادة • ${allCourses.sumOf { it.creditHours }} ساعة معتمدة",
                style = MaterialTheme.typography.bodySmall,
                color = GlassWhiteMuted,
              )
            }
            LiquidGlassChip(
              text = "+ مادة جديدة",
              selected = true,
              accentColor = LiquidCyan,
              onClick = onAddCourseClick,
              modifier = Modifier.testTag("courses_add_button"),
            )
          }
        }

        if (allCourses.isNotEmpty()) {
          item(key = "courses_search", contentType = "search") {
            OutlinedTextField(
              value = searchQuery,
              onValueChange = onSearchQueryChange,
              placeholder = { Text("ابحث باسم المادة أو الرمز أو الدكتور...", color = GlassWhiteSubtle) },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Rounded.Search,
                  contentDescription = "بحث",
                  tint = LiquidCyan,
                )
              },
              trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                  IconButton(onClick = { onSearchQueryChange("") }) {
                    Icon(
                      imageVector = Icons.Rounded.Close,
                      contentDescription = "مسح البحث",
                      tint = GlassWhiteMuted,
                    )
                  }
                }
              },
              singleLine = true,
              shape = RoundedCornerShape(22.dp),
              modifier = Modifier.fillMaxWidth().testTag("courses_search_input"),
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = LiquidCyan,
                unfocusedBorderColor = GlassBorderMid,
                focusedContainerColor = Color.White.copy(alpha = 0.09f),
                unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
                focusedTextColor = GlassWhiteHigh,
                unfocusedTextColor = GlassWhiteHigh,
                cursorColor = LiquidCyan,
              ),
            )
          }

          item(key = "courses_filters", contentType = "filters") {
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              CourseSortOption.entries.forEach { sortOpt ->
                LiquidGlassChip(
                  text = sortOpt.labelAr,
                  selected = selectedSort == sortOpt,
                  accentColor = LiquidViolet,
                  onClick = { onSortSelected(sortOpt) },
                )
              }
              if (semesters.size > 1) {
                LiquidGlassChip(
                  text = "كل الفصول",
                  selected = selectedSemester == null,
                  onClick = { onSemesterSelected(null) },
                )
                semesters.forEach { sem ->
                  LiquidGlassChip(
                    text = sem,
                    selected = selectedSemester == sem,
                    onClick = { onSemesterSelected(sem) },
                  )
                }
              }
            }
          }
        }

        if (allCourses.isEmpty()) {
          item(key = "courses_empty", contentType = "empty") {
            LiquidGlassEmptyState(
              title = "لا توجد مواد مسجلة بعد",
              subtitle = "أضف مواد الفصل الحالي لمتابعة نسبة إنجازك في المحاضرات وربط الامتحانات بكل مادة.",
              actionLabel = "إضافة مادة جديدة",
              onAction = onAddCourseClick,
              actionTestTag = "courses_empty_add_button",
            )
          }
        } else if (filteredCourses.isEmpty()) {
          item(key = "courses_no_match", contentType = "empty") {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
              Text(
                text = "لا توجد مواد مطابقة للبحث الحالي.",
                style = MaterialTheme.typography.bodyLarge,
                color = GlassWhiteMuted,
              )
            }
          }
        } else {
          items(
            items = filteredCourses,
            key = { it.id },
            contentType = { "course" },
          ) { course ->
            val tint = CourseTint.fromKey(course.colorKey).primary
            val upcomingExamCount = upcomingCountByCourse[course.id] ?: 0
            val courseLectures = lecturesByCourse[course.id].orEmpty()

            LiquidGlassCard(
              modifier = Modifier.fillMaxWidth().testTag("course_card_${course.id}"),
              cornerRadius = 28.dp,
              tintColor = tint,
              accentIntensity = 0.16f,
              onClick = { detailCourseId = course.id },
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .drawWithCache {
                    val barW = 4.dp.toPx()
                    val isRtl = layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl
                    val barX = if (isRtl) size.width - barW else 0f
                    val barBrush = Brush.verticalGradient(
                      colors = listOf(Color.White.copy(alpha = 0.9f), tint, tint.copy(alpha = 0.25f))
                    )
                    val corner = CornerRadius(barW, barW)
                    onDrawBehind {
                      drawRoundRect(
                        brush = barBrush,
                        topLeft = Offset(barX, 0f),
                        size = Size(barW, size.height),
                        cornerRadius = corner,
                      )
                    }
                  }
                  .padding(start = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.Top,
                ) {
                  Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      if (course.code.isNotBlank()) {
                        Box(
                          modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(tint.copy(alpha = 0.26f))
                            .border(1.dp, Color.White.copy(alpha = 0.42f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                          Text(
                            text = course.code,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = GlassWhiteHigh,
                          )
                        }
                      }
                      Box(
                        modifier = Modifier
                          .clip(RoundedCornerShape(10.dp))
                          .background(Color.White.copy(alpha = 0.10f))
                          .padding(horizontal = 8.dp, vertical = 3.dp),
                      ) {
                        Text(
                          text = "${course.creditHours} ساعات",
                          style = MaterialTheme.typography.labelSmall,
                          color = GlassWhiteMuted,
                        )
                      }
                      if (course.targetGrade.isNotBlank()) {
                        Box(
                          modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.10f))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                          Text(
                            text = course.targetGrade,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = tint,
                          )
                        }
                      }
                    }

                    Text(
                      text = course.name,
                      style = MaterialTheme.typography.titleLarge,
                      color = GlassWhiteHigh,
                    )

                    if (course.instructor.isNotBlank()) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                      ) {
                        Icon(
                          imageVector = Icons.Rounded.Person,
                          contentDescription = null,
                          tint = GlassWhiteMuted,
                          modifier = Modifier.size(14.dp),
                        )
                        Text(
                          text = course.instructor,
                          style = MaterialTheme.typography.bodySmall,
                          color = GlassWhiteMuted,
                        )
                      }
                    }

                    if (course.scheduleNote.isNotBlank()) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                      ) {
                        Icon(
                          imageVector = Icons.Rounded.Schedule,
                          contentDescription = null,
                          tint = GlassWhiteMuted,
                          modifier = Modifier.size(14.dp),
                        )
                        Text(
                          text = course.scheduleNote,
                          style = MaterialTheme.typography.bodySmall,
                          color = GlassWhiteMuted,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                    }
                  }

                  Spacer(modifier = Modifier.width(8.dp))
                  LiquidGlassProgressRing(
                    progress = course.progressFraction,
                    accentColor = tint,
                    size = 56.dp,
                    strokeWidth = 5.dp,
                    centerLabel = "${course.progressPercent}%",
                  )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column {
                      val isCourseDone = course.totalTopics > 0L && course.completedTopics >= course.totalTopics
                      val remainingLectures = (course.totalTopics - course.completedTopics).coerceAtLeast(0L)
                      Text(
                        text = "المحاضرات: ${course.completedTopics} / ${course.totalTopics}",
                        style = MaterialTheme.typography.labelLarge,
                        color = GlassWhiteHigh,
                      )
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        if (isCourseDone) {
                          Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = LiquidEmerald,
                            modifier = Modifier.size(13.dp),
                          )
                          Text(
                            text = "تمت مذاكرة المادة ✓",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = LiquidEmerald,
                          )
                        } else if (upcomingExamCount > 0) {
                          Text(
                            text = "تنبيه: متبقي $remainingLectures محاضرة • $upcomingExamCount امتحان قادم",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (course.progressPercent < 60) LiquidRose else LiquidAmber,
                          )
                        } else {
                          Text(
                            text = "متبقي $remainingLectures محاضرة",
                            style = MaterialTheme.typography.labelSmall,
                            color = GlassWhiteMuted,
                          )
                        }
                      }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      LiquidGlassIconCircleButton(
                        icon = Icons.Rounded.Remove,
                        contentDescription = "تقليل المحاضرات المنجزة",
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

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    LiquidGlassChip(
                      text = if (courseLectures.isEmpty()) {
                        "إضافة وإدارة المحاضرات"
                      } else {
                        "سجل المحاضرات (${courseLectures.count { it.studied }}/${courseLectures.size})"
                      },
                      selected = courseLectures.isNotEmpty(),
                      accentColor = tint,
                      icon = Icons.AutoMirrored.Rounded.MenuBook,
                      onClick = { onManageLecturesClick(course) },
                      modifier = Modifier.weight(1f).testTag("course_manage_lectures_${course.id}"),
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CourseDetailSheet(
  course: Course,
  linkedExams: List<Exam>,
  linkedLecturesCount: Int,
  studiedLecturesCount: Int,
  onDismiss: () -> Unit,
  onIncrementCourseTopic: (Long) -> Unit,
  onMarkCourseCompleted: () -> Unit,
  onManageLectures: () -> Unit,
  onEditCourse: () -> Unit,
  onAddExam: () -> Unit,
  onExamClick: (Exam) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val tint = CourseTint.fromKey(course.colorKey).primary
  val nowMillis = remember { System.currentTimeMillis() }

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
          if (course.code.isNotBlank()) {
            Text(text = course.code, style = MaterialTheme.typography.labelLarge, color = tint)
          }
          Text(text = course.name, style = MaterialTheme.typography.headlineSmall, color = GlassWhiteHigh)
        }
        LiquidGlassIconCircleButton(
          icon = Icons.Rounded.Edit,
          contentDescription = "تعديل المادة",
          tint = tint,
          onClick = onEditCourse,
        )
      }

      LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        tintColor = tint,
        accentIntensity = 0.14f,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("أستاذ المادة: ${course.instructor.ifBlank { "غير محدد" }}", style = MaterialTheme.typography.bodyMedium, color = GlassWhiteHigh)
          Text("الساعات المعتمدة: ${course.creditHours} • التقدير المستهدف: ${course.targetGrade.ifBlank { "-" }}", style = MaterialTheme.typography.bodyMedium, color = GlassWhiteMuted)
          if (course.scheduleNote.isNotBlank()) {
            Text("الجدول: ${course.scheduleNote}", style = MaterialTheme.typography.bodyMedium, color = GlassWhiteMuted)
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "التقدم: ${course.completedTopics} من ${course.totalTopics} (${course.progressPercent}%)",
              style = MaterialTheme.typography.labelLarge,
              color = tint,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
              LiquidGlassIconCircleButton(
                icon = Icons.Rounded.Remove,
                contentDescription = "إنقاص محاضرة",
                tint = GlassWhiteMuted,
                onClick = { onIncrementCourseTopic(-1L) },
              )
              LiquidGlassIconCircleButton(
                icon = Icons.Rounded.Add,
                contentDescription = "إتمام محاضرة",
                tint = tint,
                onClick = { onIncrementCourseTopic(1L) },
              )
            }
          }
          LiquidGlassChip(
            text = if (linkedLecturesCount > 0) {
              "إدارة المحاضرات ($studiedLecturesCount/$linkedLecturesCount)"
            } else {
              "إضافة وإدارة المحاضرات"
            },
            selected = true,
            accentColor = tint,
            icon = Icons.AutoMirrored.Rounded.MenuBook,
            onClick = onManageLectures,
            modifier = Modifier.fillMaxWidth().testTag("course_detail_manage_lectures"),
          )
          if (course.totalTopics > 0L && course.completedTopics < course.totalTopics) {
            LiquidGlassChip(
              text = "تأكيد إنهاء مذاكرة جميع المحاضرات ✓",
              selected = true,
              accentColor = LiquidEmerald,
              icon = Icons.Rounded.CheckCircle,
              onClick = onMarkCourseCompleted,
              modifier = Modifier.fillMaxWidth().testTag("course_detail_mark_completed"),
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "امتحانات المادة (${linkedExams.size})",
          style = MaterialTheme.typography.titleMedium,
          color = GlassWhiteHigh,
        )
        LiquidGlassChip(
          text = "+ إضافة امتحان",
          selected = true,
          accentColor = tint,
          onClick = onAddExam,
        )
      }

      if (linkedExams.isEmpty()) {
        Text(
          text = "لا توجد امتحانات مضافة لهذه المادة حتى الآن.",
          style = MaterialTheme.typography.bodyMedium,
          color = GlassWhiteMuted,
        )
      } else {
        linkedExams.forEach { exam ->
          LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
            tintColor = tint,
            accentIntensity = 0.12f,
            contentPadding = PaddingValues(14.dp),
            onClick = { onExamClick(exam) },
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(text = exam.title, style = MaterialTheme.typography.titleSmall, color = GlassWhiteHigh)
                Text(text = formatExamDateAr(exam.examDateMillis), style = MaterialTheme.typography.bodySmall, color = GlassWhiteMuted)
              }
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(imageVector = Icons.Rounded.Timer, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                Text(
                  text = formatShortCountdownAr(exam.examDateMillis, exam.completed, nowMillis),
                  style = MaterialTheme.typography.labelMedium,
                  color = tint,
                )
              }
            }
          }
        }
      }

      LiquidGlassPrimaryButton(
        text = "تعديل بيانات المادة",
        accentColor = tint,
        onClick = onEditCourse,
        modifier = Modifier.fillMaxWidth(),
      )
      Spacer(modifier = Modifier.height(10.dp))
    }
  }
}
