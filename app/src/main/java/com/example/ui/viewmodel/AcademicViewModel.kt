package com.example.ui.viewmodel

import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AcademicRepository
import com.example.data.model.Course
import com.example.data.model.CourseLecture
import com.example.data.model.Exam
import com.example.data.model.StudyPlan
import com.example.data.model.StudyTask
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

enum class ExamFilter(val labelAr: String) {
  ALL("الكل"),
  UPCOMING("القادمة"),
  THIS_WEEK("هذا الأسبوع"),
  COMPLETED("المكتملة"),
}

enum class CourseSortOption(val labelAr: String) {
  NEWEST("الأحدث"),
  PROGRESS("الأعلى إنجازاً"),
  CREDITS("الأكثر ساعات"),
}

@Immutable
data class AcademicDashboardSummary(
  val courses: List<Course>,
  val exams: List<Exam>,
  val nextExam: Exam?,
  val totalCreditHours: Long,
  val averageCourseProgressPercent: Int,
  val upcomingExamsCount: Int,
  val averageReadinessPercent: Int,
)

@Immutable
data class StudyPlanWithTasks(
  val plan: StudyPlan,
  val tasks: List<StudyTask>,
) {
  val totalCount: Int get() = tasks.size
  val completedCount: Int get() = tasks.count { it.completed }
  val progressFraction: Float
    get() = if (tasks.isEmpty()) 0f else (completedCount.toFloat() / tasks.size.toFloat()).coerceIn(0f, 1f)
  val progressPercent: Int get() = (progressFraction * 100f).toInt()
  val totalMinutes: Long get() = tasks.sumOf { it.durationMinutes }
}

@OptIn(ExperimentalCoroutinesApi::class)
class AcademicViewModel(
  private val repository: AcademicRepository,
  val currentUserId: String,
) : ViewModel() {

  private val retryTrigger = MutableStateFlow(0)

  private val _courseSearchQuery = MutableStateFlow("")
  val courseSearchQuery: StateFlow<String> = _courseSearchQuery.asStateFlow()

  private val _selectedSemesterFilter = MutableStateFlow<String?>(null)
  val selectedSemesterFilter: StateFlow<String?> = _selectedSemesterFilter.asStateFlow()

  private val _courseSortOption = MutableStateFlow(CourseSortOption.NEWEST)
  val courseSortOption: StateFlow<CourseSortOption> = _courseSortOption.asStateFlow()

  private val _selectedExamFilter = MutableStateFlow(ExamFilter.UPCOMING)
  val selectedExamFilter: StateFlow<ExamFilter> = _selectedExamFilter.asStateFlow()

  private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
  val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

  private val _isMutating = MutableStateFlow(false)
  val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

  // Optimistic local state maps for 0ms stepper & completion responsiveness
  private val optimisticTopics = MutableStateFlow<Map<String, Long>>(emptyMap())
  private val optimisticReadiness = MutableStateFlow<Map<String, Long>>(emptyMap())
  private val optimisticCompletion = MutableStateFlow<Map<String, Triple<Boolean, Long, Long>>>(emptyMap())
  private val optimisticTaskCompletion = MutableStateFlow<Map<String, Boolean>>(emptyMap())
  private val optimisticLectureStudied = MutableStateFlow<Map<String, Boolean>>(emptyMap())
  private val topicJobs = mutableMapOf<String, Job>()
  private val readinessJobs = mutableMapOf<String, Job>()

  private val rawCoursesFlow: StateFlow<UiState<List<Course>>> = retryTrigger
    .flatMapLatest {
      repository.observeCourses(currentUserId)
        .map<List<Course>, UiState<List<Course>>> { list ->
          val sorted = list.sortedByDescending { it.createdAt?.seconds ?: 0L }
          UiState.Success(sorted)
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val rootError = firestoreError ?: error
          Log.w(TAG, "Error observing courses", rootError)
          emit(UiState.Error(rootError.localizedMessage ?: "تعذّر تحميل المواد الدراسية"))
        }
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = UiState.Loading,
    )

  private val rawExamsFlow: StateFlow<UiState<List<Exam>>> = retryTrigger
    .flatMapLatest {
      repository.observeExams(currentUserId)
        .map<List<Exam>, UiState<List<Exam>>> { list ->
          val sorted = list.sortedWith(
            compareBy<Exam> { it.completed }.thenBy { it.examDateMillis }
          )
          UiState.Success(sorted)
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val rootError = firestoreError ?: error
          Log.w(TAG, "Error observing exams", rootError)
          emit(UiState.Error(rootError.localizedMessage ?: "تعذّر تحميل الامتحانات"))
        }
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = UiState.Loading,
    )

  private val rawLecturesFlow: StateFlow<UiState<List<CourseLecture>>> = retryTrigger
    .flatMapLatest {
      repository.observeLectures(currentUserId)
        .map<List<CourseLecture>, UiState<List<CourseLecture>>> { list ->
          val sorted = list.sortedWith(
            compareBy<CourseLecture> { it.lectureNumber }.thenBy { it.createdAt?.seconds ?: 0L }
          )
          UiState.Success(sorted)
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val rootError = firestoreError ?: error
          Log.w(TAG, "Error observing lectures", rootError)
          emit(UiState.Error(rootError.localizedMessage ?: "تعذّر تحميل المحاضرات"))
        }
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = UiState.Loading,
    )

  val lecturesState: StateFlow<UiState<List<CourseLecture>>> = combine(
    rawLecturesFlow,
    optimisticLectureStudied,
  ) { state, studiedOverrides ->
    when (state) {
      is UiState.Success -> {
        if (studiedOverrides.isEmpty()) {
          state
        } else {
          UiState.Success(
            state.data.map { lecture ->
              val overrideVal = studiedOverrides[lecture.id]
              if (overrideVal != null) lecture.copy(studied = overrideVal) else lecture
            }
          )
        }
      }
      else -> state
    }
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.Eagerly,
    initialValue = UiState.Loading,
  )

  val coursesState: StateFlow<UiState<List<Course>>> = combine(
    rawCoursesFlow,
    optimisticTopics,
    lecturesState,
  ) { state, overrides, lState ->
    when (state) {
      is UiState.Success -> {
        val lecturesByCourse = (lState as? UiState.Success)?.data?.groupBy { it.courseId }.orEmpty()
        if (overrides.isEmpty() && lecturesByCourse.isEmpty()) {
          state
        } else {
          UiState.Success(
            state.data.map { course ->
              val courseLectures = lecturesByCourse[course.id]
              if (!courseLectures.isNullOrEmpty()) {
                val safeTotal = courseLectures.size.toLong().coerceIn(1L, 200L)
                val safeCompleted = courseLectures.count { it.studied }.toLong().coerceIn(0L, safeTotal)
                course.copy(
                  completedTopics = safeCompleted,
                  totalTopics = safeTotal,
                )
              } else {
                val overrideVal = overrides[course.id]
                if (overrideVal != null) {
                  course.copy(completedTopics = overrideVal.coerceIn(0L, course.totalTopics))
                } else {
                  course
                }
              }
            }
          )
        }
      }
      else -> state
    }
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.Eagerly,
    initialValue = UiState.Loading,
  )

  val examsState: StateFlow<UiState<List<Exam>>> = combine(
    rawExamsFlow,
    optimisticReadiness,
    optimisticCompletion,
  ) { state, readinessOverrides, completionOverrides ->
    when (state) {
      is UiState.Success -> {
        if (readinessOverrides.isEmpty() && completionOverrides.isEmpty()) {
          state
        } else {
          UiState.Success(
            state.data.map { exam ->
              val rOverride = readinessOverrides[exam.id]
              val cOverride = completionOverrides[exam.id]
              if (rOverride == null && cOverride == null) {
                exam
              } else {
                exam.copy(
                  completed = cOverride?.first ?: exam.completed,
                  scoreObtained = cOverride?.second ?: exam.scoreObtained,
                  maxScore = cOverride?.third ?: exam.maxScore,
                  readinessPercent = (rOverride ?: if (cOverride?.first == true) 100L else exam.readinessPercent)
                    .coerceIn(0L, 100L),
                )
              }
            }.sortedWith(compareBy<Exam> { it.completed }.thenBy { it.examDateMillis })
          )
        }
      }
      else -> state
    }
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.Eagerly,
    initialValue = UiState.Loading,
  )

  val dashboardState: StateFlow<UiState<AcademicDashboardSummary>> = combine(
    coursesState,
    examsState,
  ) { cState, eState ->
    when {
      cState is UiState.Error -> UiState.Error(cState.message)
      eState is UiState.Error -> UiState.Error(eState.message)
      cState is UiState.Loading || eState is UiState.Loading -> UiState.Loading
      cState is UiState.Success && eState is UiState.Success -> {
        val courses = cState.data
        val exams = eState.data
        val now = System.currentTimeMillis()
        val upcomingExams = exams
          .filter { !it.completed && it.examDateMillis >= now - 3_600_000L }
          .sortedBy { it.examDateMillis }
        val nextExam = upcomingExams.firstOrNull()
        val totalCredits = courses.sumOf { it.creditHours }
        val avgCourseProgress = if (courses.isEmpty()) 0 else {
          courses.map { it.progressPercent }.average().toInt()
        }
        val avgReadiness = if (upcomingExams.isEmpty()) 0 else {
          upcomingExams.map { it.readinessPercent }.average().toInt()
        }
        UiState.Success(
          AcademicDashboardSummary(
            courses = courses,
            exams = exams,
            nextExam = nextExam,
            totalCreditHours = totalCredits,
            averageCourseProgressPercent = avgCourseProgress,
            upcomingExamsCount = upcomingExams.size,
            averageReadinessPercent = avgReadiness,
          )
        )
      }
      else -> UiState.Loading
    }
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.Eagerly,
    initialValue = UiState.Loading,
  )

  private val rawStudyPlansFlow: StateFlow<UiState<List<StudyPlan>>> = retryTrigger
    .flatMapLatest {
      repository.observeStudyPlans(currentUserId)
        .map<List<StudyPlan>, UiState<List<StudyPlan>>> { list ->
          UiState.Success(list.sortedByDescending { it.createdAt?.seconds ?: 0L })
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val rootError = firestoreError ?: error
          Log.w(TAG, "Error observing studyPlans", rootError)
          emit(UiState.Error(rootError.localizedMessage ?: "تعذّر تحميل الخطط الدراسية"))
        }
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = UiState.Loading,
    )

  private val rawStudyTasksFlow: StateFlow<UiState<List<StudyTask>>> = retryTrigger
    .flatMapLatest {
      repository.observeStudyTasks(currentUserId)
        .map<List<StudyTask>, UiState<List<StudyTask>>> { list ->
          UiState.Success(
            list.sortedWith(compareBy<StudyTask> { it.dayOffset }.thenBy { it.sortOrder })
          )
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val rootError = firestoreError ?: error
          Log.w(TAG, "Error observing studyTasks", rootError)
          emit(UiState.Error(rootError.localizedMessage ?: "تعذّر تحميل مهام المذاكرة"))
        }
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = UiState.Loading,
    )

  val studyPlansState: StateFlow<UiState<List<StudyPlanWithTasks>>> = combine(
    rawStudyPlansFlow,
    rawStudyTasksFlow,
    optimisticTaskCompletion,
  ) { plansState, tasksState, taskOverrides ->
    when {
      plansState is UiState.Error -> UiState.Error(plansState.message)
      tasksState is UiState.Error -> UiState.Error(tasksState.message)
      plansState is UiState.Loading || tasksState is UiState.Loading -> UiState.Loading
      plansState is UiState.Success && tasksState is UiState.Success -> {
        val resolvedTasks = if (taskOverrides.isEmpty()) {
          tasksState.data
        } else {
          tasksState.data.map { task ->
            val overrideDone = taskOverrides[task.id]
            if (overrideDone != null) task.copy(completed = overrideDone) else task
          }
        }
        val tasksByPlan = resolvedTasks.groupBy { it.planId }
        UiState.Success(
          plansState.data.map { plan ->
            StudyPlanWithTasks(
              plan = plan,
              tasks = tasksByPlan[plan.id] ?: emptyList(),
            )
          }
        )
      }
      else -> UiState.Loading
    }
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.Eagerly,
    initialValue = UiState.Loading,
  )

  fun retrySync() {
    retryTrigger.value += 1
  }

  fun setCourseSearchQuery(query: String) {
    _courseSearchQuery.value = query
  }

  fun setSemesterFilter(semester: String?) {
    _selectedSemesterFilter.value = semester
  }

  fun setCourseSortOption(option: CourseSortOption) {
    _courseSortOption.value = option
  }

  fun setExamFilter(filter: ExamFilter) {
    _selectedExamFilter.value = filter
  }

  fun saveCourse(course: Course, onSaved: () -> Unit = {}) {
    viewModelScope.launch {
      _isMutating.value = true
      val result = if (course.id.isBlank()) {
        repository.addCourse(currentUserId, course).map { Unit }
      } else {
        repository.updateCourse(currentUserId, course)
      }
      _isMutating.value = false
      result.onSuccess {
        optimisticTopics.update { it - course.id }
        _snackbarEvents.emit(if (course.id.isBlank()) "تمت إضافة المادة بنجاح" else "تم تحديث المادة")
        onSaved()
      }.onFailure { err ->
        _snackbarEvents.emit(err.localizedMessage ?: "تعذّر حفظ المادة")
      }
    }
  }

  private fun currentLecturesForCourse(courseId: String): List<CourseLecture> =
    (lecturesState.value as? UiState.Success)
      ?.data
      ?.filter { it.courseId == courseId }
      .orEmpty()

  fun incrementCourseTopics(course: Course, delta: Long) {
    val courseLectures = currentLecturesForCourse(course.id)
    if (courseLectures.isNotEmpty()) {
      val targetLecture = if (delta > 0L) {
        courseLectures.firstOrNull { !it.studied }
      } else {
        courseLectures.lastOrNull { it.studied }
      } ?: return
      toggleLectureStudied(course, targetLecture)
      return
    }

    val currentVal = optimisticTopics.value[course.id] ?: course.completedTopics
    val nextCompleted = (currentVal + delta).coerceIn(0L, course.totalTopics)
    if (nextCompleted == currentVal) return

    optimisticTopics.update { it + (course.id to nextCompleted) }
    topicJobs[course.id]?.cancel()
    topicJobs[course.id] = viewModelScope.launch {
      delay(220L)
      val result = repository.updateCourseTopics(
        userId = currentUserId,
        courseId = course.id,
        completedTopics = nextCompleted,
        totalTopics = course.totalTopics,
      )
      optimisticTopics.update { it - course.id }
      result.onFailure { err ->
        _snackbarEvents.emit(err.localizedMessage ?: "تعذّر تحديث التقدم")
      }
    }
  }

  fun markCourseCompleted(course: Course) {
    val courseLectures = currentLecturesForCourse(course.id)
    if (courseLectures.isNotEmpty()) {
      val unstudiedIds = courseLectures.filter { !it.studied }.map { it.id }
      if (unstudiedIds.isEmpty()) return
      optimisticLectureStudied.update { map -> map + unstudiedIds.associateWith { true } }
      val total = courseLectures.size.toLong().coerceIn(1L, 200L)
      viewModelScope.launch {
        val result = repository.markLecturesStudiedWithCourseSync(
          userId = currentUserId,
          courseId = course.id,
          lectureIdsToMark = unstudiedIds,
          studied = true,
          newCompletedTopics = total,
          newTotalTopics = total,
        )
        optimisticLectureStudied.update { map -> map - unstudiedIds.toSet() }
        result.onSuccess {
          _snackbarEvents.emit("تم تأكيد إنهاء مذاكرة جميع محاضرات ${course.name}")
        }.onFailure { err ->
          _snackbarEvents.emit(err.localizedMessage ?: "تعذّر تأكيد إتمام المحاضرات")
        }
      }
      return
    }

    val target = course.totalTopics.coerceAtLeast(1L)
    if (course.completedTopics >= target) return
    optimisticTopics.update { it + (course.id to target) }
    topicJobs[course.id]?.cancel()
    topicJobs[course.id] = viewModelScope.launch {
      val result = repository.updateCourseTopics(
        userId = currentUserId,
        courseId = course.id,
        completedTopics = target,
        totalTopics = target,
      )
      optimisticTopics.update { it - course.id }
      result.onSuccess {
        _snackbarEvents.emit("تم تأكيد إنهاء مذاكرة جميع محاضرات ${course.name}")
      }.onFailure { err ->
        _snackbarEvents.emit(err.localizedMessage ?: "تعذّر تأكيد إتمام المادة")
      }
    }
  }

  fun saveLecture(course: Course, lecture: CourseLecture, onSaved: () -> Unit = {}) {
    val existingLectures = currentLecturesForCourse(course.id)
    viewModelScope.launch {
      _isMutating.value = true
      val cleanLecture = lecture.copy(
        courseId = course.id,
        courseName = course.name,
      )
      val result = if (cleanLecture.id.isBlank()) {
        if (existingLectures.size >= 200) {
          _isMutating.value = false
          _snackbarEvents.emit("الحد الأقصى 200 محاضرة لكل مادة")
          return@launch
        }
        val newTotal = (existingLectures.size + 1).toLong().coerceIn(1L, 200L)
        val newCompleted = (existingLectures.count { it.studied } + if (cleanLecture.studied) 1 else 0)
          .toLong()
          .coerceIn(0L, newTotal)
        repository.addLectureWithCourseSync(
          userId = currentUserId,
          lecture = cleanLecture,
          newCompletedTopics = newCompleted,
          newTotalTopics = newTotal,
        ).map { Unit }
      } else {
        val updatedList = existingLectures.map { item ->
          if (item.id == cleanLecture.id) cleanLecture else item
        }
        val newTotal = updatedList.size.toLong().coerceIn(1L, 200L)
        val newCompleted = updatedList.count { it.studied }.toLong().coerceIn(0L, newTotal)
        repository.updateLectureWithCourseSync(
          userId = currentUserId,
          lecture = cleanLecture,
          newCompletedTopics = newCompleted,
          newTotalTopics = newTotal,
        )
      }
      _isMutating.value = false
      result.onSuccess {
        optimisticLectureStudied.update { it - cleanLecture.id }
        _snackbarEvents.emit(if (cleanLecture.id.isBlank()) "تمت إضافة المحاضرة" else "تم تحديث المحاضرة")
        onSaved()
      }.onFailure { err ->
        _snackbarEvents.emit(err.localizedMessage ?: "تعذّر حفظ المحاضرة")
      }
    }
  }

  fun generateCourseLectures(course: Course, count: Long = course.totalTopics, onGenerated: () -> Unit = {}) {
    val existingLectures = currentLecturesForCourse(course.id)
    val availableSlots = (200 - existingLectures.size).coerceAtLeast(0)
    if (availableSlots <= 0) {
      viewModelScope.launch { _snackbarEvents.emit("وصلت للحد الأقصى (200 محاضرة)") }
      return
    }
    val generateCount = count.toInt().coerceIn(1, availableSlots)
    val startNumber = (existingLectures.maxOfOrNull { it.lectureNumber } ?: 0L) + 1L
    val carriedCompleted = if (existingLectures.isEmpty()) course.completedTopics.toInt() else 0
    val lecturesToCreate = List(generateCount) { index ->
      val num = (startNumber + index).coerceAtMost(200L)
      CourseLecture(
        courseId = course.id,
        courseName = course.name,
        lectureNumber = num,
        title = "المحاضرة $num",
        studied = index < carriedCompleted,
      )
    }
    val newTotal = (existingLectures.size + lecturesToCreate.size).toLong().coerceIn(1L, 200L)
    val newCompleted = (existingLectures.count { it.studied } + lecturesToCreate.count { it.studied })
      .toLong()
      .coerceIn(0L, newTotal)

    viewModelScope.launch {
      _isMutating.value = true
      val result = repository.generateLecturesWithCourseSync(
        userId = currentUserId,
        course = course,
        lecturesToCreate = lecturesToCreate,
        newCompletedTopics = newCompleted,
        newTotalTopics = newTotal,
      )
      _isMutating.value = false
      result.onSuccess {
        _snackbarEvents.emit("تم إنشاء ${lecturesToCreate.size} محاضرات لمادة ${course.name}")
        onGenerated()
      }.onFailure { err ->
        _snackbarEvents.emit(err.localizedMessage ?: "تعذّر إنشاء قائمة المحاضرات")
      }
    }
  }

  fun toggleLectureStudied(course: Course, lecture: CourseLecture) {
    val nextStudied = !lecture.studied
    val existingLectures = currentLecturesForCourse(course.id)
    val updatedList = existingLectures.map { item ->
      if (item.id == lecture.id) item.copy(studied = nextStudied) else item
    }
    val newTotal = updatedList.size.toLong().coerceIn(1L, 200L)
    val newCompleted = updatedList.count { it.studied }.toLong().coerceIn(0L, newTotal)

    optimisticLectureStudied.update { it + (lecture.id to nextStudied) }
    viewModelScope.launch {
      val result = repository.toggleLectureStudiedWithCourseSync(
        userId = currentUserId,
        lectureId = lecture.id,
        studied = nextStudied,
        courseId = course.id,
        newCompletedTopics = newCompleted,
        newTotalTopics = newTotal,
      )
      optimisticLectureStudied.update { it - lecture.id }
      result.onSuccess {
        if (newCompleted >= newTotal && newTotal > 0L) {
          _snackbarEvents.emit("أحسنت! تمت مذاكرة جميع محاضرات ${course.name}")
        }
      }.onFailure { err ->
        _snackbarEvents.emit(err.localizedMessage ?: "تعذّر تحديث حالة المحاضرة")
      }
    }
  }

  fun deleteLecture(course: Course, lecture: CourseLecture, onDeleted: () -> Unit = {}) {
    val remaining = currentLecturesForCourse(course.id).filterNot { it.id == lecture.id }
    val newTotal = if (remaining.isEmpty()) {
      course.totalTopics.coerceIn(1L, 200L)
    } else {
      remaining.size.toLong().coerceIn(1L, 200L)
    }
    val newCompleted = remaining.count { it.studied }.toLong().coerceIn(0L, newTotal)

    viewModelScope.launch {
      _isMutating.value = true
      val result = repository.deleteLectureWithCourseSync(
        userId = currentUserId,
        lectureId = lecture.id,
        courseId = course.id,
        newCompletedTopics = newCompleted,
        newTotalTopics = newTotal,
      )
      _isMutating.value = false
      result.onSuccess {
        optimisticLectureStudied.update { it - lecture.id }
        _snackbarEvents.emit("تم حذف المحاضرة")
        onDeleted()
      }.onFailure { err ->
        _snackbarEvents.emit(err.localizedMessage ?: "تعذّر حذف المحاضرة")
      }
    }
  }

  fun updateCourseTargetGrade(course: Course, newGrade: String) {
    val cleanGrade = newGrade.trim()
    if (course.targetGrade == cleanGrade) return
    viewModelScope.launch {
      val result = repository.updateCourse(
        userId = currentUserId,
        course = course.copy(targetGrade = cleanGrade),
      )
      result.onSuccess {
        _snackbarEvents.emit("تم اعتماد التقدير المستهدف ($cleanGrade) لمادة ${course.name}")
      }.onFailure { err ->
        _snackbarEvents.emit(err.localizedMessage ?: "تعذّر حفظ التقدير المستهدف")
      }
    }
  }

  fun deleteCourse(
    course: Course,
    allExams: List<Exam>,
    allLectures: List<CourseLecture> = emptyList(),
    onDeleted: () -> Unit = {},
  ) {
    val linkedExamIds = allExams.filter { it.courseId == course.id }.map { it.id }
    val resolvedLectures = allLectures.ifEmpty { currentLecturesForCourse(course.id) }
    val linkedLectureIds = resolvedLectures.filter { it.courseId == course.id }.map { it.id }
    viewModelScope.launch {
      _isMutating.value = true
      val result = repository.deleteCourseAndExams(
        userId = currentUserId,
        courseId = course.id,
        linkedExamIds = linkedExamIds,
        linkedLectureIds = linkedLectureIds,
      )
      _isMutating.value = false
      result.onSuccess {
        optimisticTopics.update { it - course.id }
        optimisticLectureStudied.update { it - linkedLectureIds.toSet() }
        _snackbarEvents.emit("تم حذف المادة واختباراتها ومحاضراتها")
        onDeleted()
      }.onFailure { err ->
        _snackbarEvents.emit(err.localizedMessage ?: "تعذّر حذف المادة")
      }
    }
  }

  fun saveExam(exam: Exam, onSaved: () -> Unit = {}) {
    viewModelScope.launch {
      _isMutating.value = true
      val result = if (exam.id.isBlank()) {
        repository.addExam(currentUserId, exam).map { Unit }
      } else {
        repository.updateExam(currentUserId, exam)
      }
      _isMutating.value = false
      result.onSuccess {
        optimisticReadiness.update { it - exam.id }
        _snackbarEvents.emit(if (exam.id.isBlank()) "تمت جدولة الامتحان بنجاح" else "تم تحديث الامتحان")
        onSaved()
      }.onFailure { err ->
        _snackbarEvents.emit(err.localizedMessage ?: "تعذّر حفظ الامتحان")
      }
    }
  }

  fun updateExamReadiness(exam: Exam, readinessPercent: Long) {
    val currentVal = optimisticReadiness.value[exam.id] ?: exam.readinessPercent
    val delta = readinessPercent - exam.readinessPercent
    val target = if (optimisticReadiness.value.containsKey(exam.id)) {
      (currentVal + delta).coerceIn(0L, 100L)
    } else {
      readinessPercent.coerceIn(0L, 100L)
    }
    if (target == currentVal) return

    optimisticReadiness.update { it + (exam.id to target) }
    readinessJobs[exam.id]?.cancel()
    readinessJobs[exam.id] = viewModelScope.launch {
      delay(220L)
      val result = repository.updateExamReadiness(currentUserId, exam.id, target)
      optimisticReadiness.update { it - exam.id }
      result.onFailure { err ->
        _snackbarEvents.emit(err.localizedMessage ?: "تعذّر تحديث الجاهزية")
      }
    }
  }

  fun toggleExamCompleted(
    exam: Exam,
    completed: Boolean,
    scoreObtained: Long = exam.scoreObtained,
    maxScore: Long = exam.maxScore,
  ) {
    val safeMax = maxScore.coerceAtLeast(1L)
    val safeScore = scoreObtained.coerceIn(0L, 1000L)
    val updatedReadiness = if (completed) 100L else exam.readinessPercent
    optimisticCompletion.update {
      it + (exam.id to Triple(completed, safeScore, safeMax))
    }
    viewModelScope.launch {
      val result = repository.toggleExamCompletion(
        userId = currentUserId,
        examId = exam.id,
        completed = completed,
        scoreObtained = safeScore,
        maxScore = safeMax,
        readinessPercent = updatedReadiness,
      )
      optimisticCompletion.update { it - exam.id }
      result.onSuccess {
        optimisticReadiness.update { it - exam.id }
        _snackbarEvents.emit(if (completed) "تم تسجيل اجتياز الامتحان" else "تمت إعادة الامتحان للقائمة القادمة")
      }.onFailure { err ->
        _snackbarEvents.emit(err.localizedMessage ?: "تعذّر تحديث حالة الامتحان")
      }
    }
  }

  fun deleteExam(examId: String, onDeleted: () -> Unit = {}) {
    viewModelScope.launch {
      _isMutating.value = true
      val result = repository.deleteExam(currentUserId, examId)
      _isMutating.value = false
      result.onSuccess {
        optimisticReadiness.update { it - examId }
        _snackbarEvents.emit("تم حذف الامتحان")
        onDeleted()
      }.onFailure { err ->
        _snackbarEvents.emit(err.localizedMessage ?: "تعذّر حذف الامتحان")
      }
    }
  }

  fun createStudyPlanWithTasks(
    plan: StudyPlan,
    tasks: List<StudyTask>,
    onSaved: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isMutating.value = true
      val result = repository.createStudyPlanWithTasks(currentUserId, plan, tasks)
      _isMutating.value = false
      result.onSuccess {
        _snackbarEvents.emit("تم إنشاء الخطة الدراسية بنجاح")
        onSaved()
      }.onFailure { err ->
        _snackbarEvents.emit(err.localizedMessage ?: "تعذّر إنشاء الخطة الدراسية")
      }
    }
  }

  fun updateStudyPlan(plan: StudyPlan, onSaved: () -> Unit = {}) {
    viewModelScope.launch {
      _isMutating.value = true
      val result = repository.updateStudyPlan(currentUserId, plan)
      _isMutating.value = false
      result.onSuccess {
        _snackbarEvents.emit("تم تحديث الخطة الدراسية")
        onSaved()
      }.onFailure { err ->
        _snackbarEvents.emit(err.localizedMessage ?: "تعذّر تحديث الخطة الدراسية")
      }
    }
  }

  fun deleteStudyPlan(
    planWithTasks: StudyPlanWithTasks,
    onDeleted: () -> Unit = {},
  ) {
    val taskIds = planWithTasks.tasks.map { it.id }
    viewModelScope.launch {
      _isMutating.value = true
      val result = repository.deleteStudyPlanAndTasks(
        userId = currentUserId,
        planId = planWithTasks.plan.id,
        linkedTaskIds = taskIds,
      )
      _isMutating.value = false
      result.onSuccess {
        optimisticTaskCompletion.update { current -> current - taskIds.toSet() }
        _snackbarEvents.emit("تم حذف الخطة الدراسية")
        onDeleted()
      }.onFailure { err ->
        _snackbarEvents.emit(err.localizedMessage ?: "تعذّر حذف الخطة الدراسية")
      }
    }
  }

  fun saveStudyTask(task: StudyTask, onSaved: () -> Unit = {}) {
    viewModelScope.launch {
      _isMutating.value = true
      val result = if (task.id.isBlank()) {
        repository.addStudyTask(currentUserId, task).map { Unit }
      } else {
        repository.updateStudyTask(currentUserId, task)
      }
      _isMutating.value = false
      result.onSuccess {
        optimisticTaskCompletion.update { it - task.id }
        _snackbarEvents.emit(if (task.id.isBlank()) "تمت إضافة جلسة المذاكرة" else "تم تحديث جلسة المذاكرة")
        onSaved()
      }.onFailure { err ->
        _snackbarEvents.emit(err.localizedMessage ?: "تعذّر حفظ جلسة المذاكرة")
      }
    }
  }

  fun toggleStudyTaskCompleted(task: StudyTask) {
    val nextCompleted = !task.completed
    optimisticTaskCompletion.update { it + (task.id to nextCompleted) }
    viewModelScope.launch {
      val result = repository.toggleStudyTaskCompleted(
        userId = currentUserId,
        taskId = task.id,
        completed = nextCompleted,
      )
      optimisticTaskCompletion.update { it - task.id }
      result.onFailure { err ->
        _snackbarEvents.emit(err.localizedMessage ?: "تعذّر تحديث حالة الجلسة")
      }
    }
  }

  fun deleteStudyTask(taskId: String, onDeleted: () -> Unit = {}) {
    viewModelScope.launch {
      _isMutating.value = true
      val result = repository.deleteStudyTask(currentUserId, taskId)
      _isMutating.value = false
      result.onSuccess {
        optimisticTaskCompletion.update { it - taskId }
        _snackbarEvents.emit("تم حذف جلسة المذاكرة")
        onDeleted()
      }.onFailure { err ->
        _snackbarEvents.emit(err.localizedMessage ?: "تعذّر حذف الجلسة")
      }
    }
  }

  private companion object {
    const val TAG = "AcademicViewModel"
  }
}
