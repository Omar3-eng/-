package com.example

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.alarm.ExamAlarmScheduler
import com.example.data.AcademicRepository
import com.example.data.model.Course
import com.example.data.model.CourseLecture
import com.example.data.model.Exam
import com.example.data.model.StudyPlan
import com.example.data.model.StudyTask
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.components.LiquidAmbientBackdrop
import com.example.ui.components.LiquidGlassFloatingNavBar
import com.example.ui.components.LiquidGlassNavRail
import com.example.ui.components.NavTabItem
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.CoursesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExamsScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.StudyPlansScreen
import com.example.ui.sheets.CourseFormSheet
import com.example.ui.sheets.CourseLecturesSheet
import com.example.ui.sheets.ExamAlarmSheet
import com.example.ui.sheets.ExamExportSheet
import com.example.ui.sheets.ExamFormSheet
import com.example.ui.sheets.FocusTimerSheet
import com.example.ui.sheets.LectureFormSheet
import com.example.ui.sheets.StudyPlanBuilderSheet
import com.example.ui.sheets.StudyTaskFormSheet
import com.example.ui.theme.DeepSapphire
import com.example.ui.theme.GlassWhiteHigh
import com.example.ui.theme.LiquidCyan
import com.example.ui.theme.MawadiTheme
import com.example.ui.viewmodel.AcademicViewModel
import com.example.ui.viewmodel.StudyPlanWithTasks
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
      navigationBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
    )
    setContent {
      MawadiTheme {
        AppContent()
      }
    }
  }
}

@Composable
fun AppContent() {
  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth ->
      currentUser = auth.currentUser
    }
    Firebase.auth.addAuthStateListener(listener)
    onDispose {
      Firebase.auth.removeAuthStateListener(listener)
    }
  }

  val user = currentUser
  if (user == null) {
    AuthScreen(
      onAuthSuccess = {
        currentUser = Firebase.auth.currentUser
      }
    )
  } else {
    key(user.uid) {
      AuthenticatedAppShell(user = user)
    }
  }
}

@Composable
private fun AuthenticatedAppShell(
  user: FirebaseUser,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val snackbarHostState = remember { SnackbarHostState() }

  val academicViewModel: AcademicViewModel = viewModel(
    key = user.uid,
    factory = viewModelFactory {
      initializer {
        val app = checkNotNull(this[APPLICATION_KEY]) {
          "APPLICATION_KEY missing from CreationExtras"
        }
        val databaseId = app.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(databaseId)
        AcademicViewModel(
          repository = AcademicRepository(db),
          currentUserId = user.uid,
        )
      }
    },
  )

  val coursesState by academicViewModel.coursesState.collectAsStateWithLifecycle()
  val examsState by academicViewModel.examsState.collectAsStateWithLifecycle()
  val lecturesState by academicViewModel.lecturesState.collectAsStateWithLifecycle()
  val dashboardState by academicViewModel.dashboardState.collectAsStateWithLifecycle()
  val studyPlansState by academicViewModel.studyPlansState.collectAsStateWithLifecycle()
  val searchQuery by academicViewModel.courseSearchQuery.collectAsStateWithLifecycle()
  val selectedSemester by academicViewModel.selectedSemesterFilter.collectAsStateWithLifecycle()
  val selectedSort by academicViewModel.courseSortOption.collectAsStateWithLifecycle()
  val selectedExamFilter by academicViewModel.selectedExamFilter.collectAsStateWithLifecycle()
  val isMutating by academicViewModel.isMutating.collectAsStateWithLifecycle()

  LaunchedEffect(academicViewModel) {
    academicViewModel.snackbarEvents.collect { message ->
      snackbarHostState.showSnackbar(message)
    }
  }

  var selectedTab by rememberSaveable { mutableStateOf("dashboard") }
  val dashboardListState = rememberLazyListState()
  val coursesListState = rememberLazyListState()
  val examsListState = rememberLazyListState()
  val plansListState = rememberLazyListState()
  val overviewListState = rememberLazyListState()

  var showCourseSheet by remember { mutableStateOf(false) }
  var editingCourse by remember { mutableStateOf<Course?>(null) }

  var managingLecturesCourseId by rememberSaveable { mutableStateOf<String?>(null) }
  var showLectureFormSheet by remember { mutableStateOf(false) }
  var editingLecture by remember { mutableStateOf<CourseLecture?>(null) }

  var showExamSheet by remember { mutableStateOf(false) }
  var editingExam by remember { mutableStateOf<Exam?>(null) }
  var preselectedCourseIdForExam by remember { mutableStateOf<String?>(null) }

  var showPlanBuilderSheet by remember { mutableStateOf(false) }
  var editingPlanWithTasks by remember { mutableStateOf<StudyPlanWithTasks?>(null) }

  var targetPlanForTask by remember { mutableStateOf<StudyPlan?>(null) }
  var editingTask by remember { mutableStateOf<StudyTask?>(null) }

  var showExportSheet by remember { mutableStateOf(false) }
  var showFocusTimerSheet by remember { mutableStateOf(false) }
  var showExamAlarmSheet by remember { mutableStateOf(false) }
  var showAnalyticsScreen by rememberSaveable { mutableStateOf(false) }
  var scheduledAlarms by remember { mutableStateOf(ExamAlarmScheduler.getScheduledAlarms(context)) }

  BackHandler(enabled = showAnalyticsScreen || selectedTab != "dashboard") {
    if (showAnalyticsScreen) {
      showAnalyticsScreen = false
    } else {
      selectedTab = "dashboard"
    }
  }

  val navTabs = remember {
    listOf(
      NavTabItem("dashboard", "الرئيسية", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
      NavTabItem("courses", "المواد", Icons.Rounded.Book, Icons.Outlined.Book, "nav_courses"),
      NavTabItem("exams", "الامتحانات", Icons.Rounded.Timer, Icons.Outlined.Timer, "nav_exams"),
      NavTabItem("plan", "الخطط", Icons.AutoMirrored.Rounded.EventNote, Icons.AutoMirrored.Outlined.EventNote, "nav_plan"),
      NavTabItem("overview", "حسابي", Icons.Rounded.AccountCircle, Icons.Outlined.AccountCircle, "nav_overview"),
    )
  }

  val allCourses = (coursesState as? UiState.Success)?.data ?: emptyList()
  val allExams = (examsState as? UiState.Success)?.data ?: emptyList()
  val allLectures = (lecturesState as? UiState.Success)?.data ?: emptyList()
  val activePlan = (studyPlansState as? UiState.Success)?.data?.firstOrNull()

  LaunchedEffect(allExams) {
    scheduledAlarms = ExamAlarmScheduler.syncWithExams(context, allExams)
  }

  val managedLecturesCourse = managingLecturesCourseId?.let { targetId ->
    allCourses.firstOrNull { it.id == targetId }
  }
  if (managedLecturesCourse != null) {
    val courseLectures = allLectures.filter { it.courseId == managedLecturesCourse.id }
    CourseLecturesSheet(
      course = managedLecturesCourse,
      lectures = courseLectures,
      isMutating = isMutating,
      onDismiss = {
        managingLecturesCourseId = null
        showLectureFormSheet = false
        editingLecture = null
      },
      onToggleLectureStudied = { lecture ->
        academicViewModel.toggleLectureStudied(managedLecturesCourse, lecture)
      },
      onAddLectureClick = {
        editingLecture = null
        showLectureFormSheet = true
      },
      onEditLectureClick = { lecture ->
        editingLecture = lecture
        showLectureFormSheet = true
      },
      onGenerateLecturesClick = { count ->
        academicViewModel.generateCourseLectures(managedLecturesCourse, count)
      },
      onMarkAllStudiedClick = {
        academicViewModel.markCourseCompleted(managedLecturesCourse)
      },
    )

    if (showLectureFormSheet) {
      val nextSuggestedNumber = ((courseLectures.maxOfOrNull { it.lectureNumber } ?: 0L) + 1L)
        .coerceIn(1L, 200L)
      LectureFormSheet(
        course = managedLecturesCourse,
        initialLecture = editingLecture,
        suggestedNumber = nextSuggestedNumber,
        isSaving = isMutating,
        onDismiss = {
          showLectureFormSheet = false
          editingLecture = null
        },
        onSave = { lecture ->
          academicViewModel.saveLecture(managedLecturesCourse, lecture) {
            showLectureFormSheet = false
            editingLecture = null
          }
        },
        onDelete = { lecture ->
          academicViewModel.deleteLecture(managedLecturesCourse, lecture) {
            showLectureFormSheet = false
            editingLecture = null
          }
        },
      )
    }
  }

  if (showCourseSheet) {
    CourseFormSheet(
      initialCourse = editingCourse,
      isSaving = isMutating,
      onDismiss = {
        showCourseSheet = false
        editingCourse = null
      },
      onSave = { course ->
        academicViewModel.saveCourse(course) {
          showCourseSheet = false
          editingCourse = null
        }
      },
      onDelete = { course ->
        academicViewModel.deleteCourse(course, allExams, allLectures) {
          showCourseSheet = false
          editingCourse = null
        }
      },
    )
  }

  if (showExamSheet) {
    ExamFormSheet(
      courses = allCourses,
      initialExam = editingExam,
      preselectedCourseId = preselectedCourseIdForExam,
      isSaving = isMutating,
      onDismiss = {
        showExamSheet = false
        editingExam = null
        preselectedCourseIdForExam = null
      },
      onSave = { exam ->
        academicViewModel.saveExam(exam) {
          showExamSheet = false
          editingExam = null
          preselectedCourseIdForExam = null
        }
      },
      onDelete = { exam ->
        academicViewModel.deleteExam(exam.id) {
          showExamSheet = false
          editingExam = null
          preselectedCourseIdForExam = null
        }
      },
    )
  }

  if (showPlanBuilderSheet) {
    StudyPlanBuilderSheet(
      courses = allCourses,
      exams = allExams,
      initialPlan = editingPlanWithTasks,
      isSaving = isMutating,
      onDismiss = {
        showPlanBuilderSheet = false
        editingPlanWithTasks = null
      },
      onCreatePlan = { plan, tasks ->
        academicViewModel.createStudyPlanWithTasks(plan, tasks) {
          showPlanBuilderSheet = false
          editingPlanWithTasks = null
          selectedTab = "plan"
        }
      },
      onUpdatePlan = { updatedPlan ->
        academicViewModel.updateStudyPlan(updatedPlan) {
          showPlanBuilderSheet = false
          editingPlanWithTasks = null
        }
      },
      onDeletePlan = { target ->
        academicViewModel.deleteStudyPlan(target) {
          showPlanBuilderSheet = false
          editingPlanWithTasks = null
        }
      },
    )
  }

  targetPlanForTask?.let { plan ->
    StudyTaskFormSheet(
      plan = plan,
      courses = allCourses,
      initialTask = editingTask,
      isSaving = isMutating,
      onDismiss = {
        targetPlanForTask = null
        editingTask = null
      },
      onSave = { task ->
        academicViewModel.saveStudyTask(task) {
          targetPlanForTask = null
          editingTask = null
        }
      },
      onDelete = { task ->
        academicViewModel.deleteStudyTask(task.id) {
          targetPlanForTask = null
          editingTask = null
        }
      },
    )
  }

  if (showExportSheet) {
    ExamExportSheet(
      exams = allExams,
      studentName = user.displayName ?: "",
      onDismiss = { showExportSheet = false },
      onMessage = { message ->
        scope.launch {
          snackbarHostState.showSnackbar(message)
        }
      },
    )
  }

  if (showFocusTimerSheet) {
    FocusTimerSheet(
      courses = allCourses,
      onDismiss = { showFocusTimerSheet = false },
      onCompleteLectureForCourse = { course ->
        academicViewModel.incrementCourseTopics(course, 1L)
      },
      onMessage = { message ->
        scope.launch {
          snackbarHostState.showSnackbar(message)
        }
      },
    )
  }

  if (showExamAlarmSheet) {
    ExamAlarmSheet(
      exams = allExams,
      scheduledAlarms = scheduledAlarms,
      onAlarmsUpdated = { updated -> scheduledAlarms = updated },
      onDismiss = { showExamAlarmSheet = false },
      onMessage = { message ->
        scope.launch {
          snackbarHostState.showSnackbar(message)
        }
      },
    )
  }

  val hasOpenOverlay = showCourseSheet ||
    showExamSheet ||
    showPlanBuilderSheet ||
    targetPlanForTask != null ||
    showExportSheet ||
    showFocusTimerSheet ||
    showExamAlarmSheet ||
    managedLecturesCourse != null

  val backgroundBlurRadius by animateDpAsState(
    targetValue = if (hasOpenOverlay && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 14.dp else 0.dp,
    animationSpec = tween(durationMillis = 180),
    label = "modal_bg_blur",
  )

  LiquidAmbientBackdrop {
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .then(if (backgroundBlurRadius > 0.dp) Modifier.blur(backgroundBlurRadius) else Modifier),
    ) {
      val useNavRail = maxWidth >= 600.dp
      val contentBottomPadding = if (useNavRail || showAnalyticsScreen) 28.dp else 112.dp

      Row(modifier = Modifier.fillMaxSize()) {
        if (useNavRail) {
          LiquidGlassNavRail(
            tabs = navTabs,
            selectedTabId = selectedTab,
            onSelectTab = {
              showAnalyticsScreen = false
              selectedTab = it
            },
          )
        }

        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxSize()
            .clipToBounds()
            .statusBarsPadding(),
        ) {
          val activeDestination = if (showAnalyticsScreen) "analytics" else selectedTab
          AnimatedContent(
            targetState = activeDestination,
            transitionSpec = {
              (fadeIn(animationSpec = tween(180)) + scaleIn(
                initialScale = 0.985f,
                animationSpec = tween(180),
              )) togetherWith fadeOut(animationSpec = tween(100))
            },
            label = "tab_crossfade",
            modifier = Modifier.fillMaxSize().clipToBounds(),
          ) { destination ->
            when (destination) {
              "analytics" -> AnalyticsScreen(
                dashboardState = dashboardState,
                onBack = { showAnalyticsScreen = false },
                onRetry = academicViewModel::retrySync,
                onAddCourseClick = {
                  editingCourse = null
                  showCourseSheet = true
                },
                onIncrementCourseTopic = academicViewModel::incrementCourseTopics,
                onMarkCourseCompleted = academicViewModel::markCourseCompleted,
                onManageCourseLectures = { course -> managingLecturesCourseId = course.id },
                onSaveTargetGrade = academicViewModel::updateCourseTargetGrade,
                contentBottomPadding = contentBottomPadding,
              )

              "dashboard" -> DashboardScreen(
              userDisplayName = user.displayName ?: "",
              dashboardState = dashboardState,
              onRetry = academicViewModel::retrySync,
              onAddCourseClick = {
                editingCourse = null
                showCourseSheet = true
              },
              onAddExamClick = {
                editingExam = null
                preselectedCourseIdForExam = null
                showExamSheet = true
              },
              onCourseClick = { course ->
                managingLecturesCourseId = course.id
              },
              onIncrementCourseTopic = academicViewModel::incrementCourseTopics,
              onExamClick = { exam ->
                editingExam = exam
                preselectedCourseIdForExam = exam.courseId
                showExamSheet = true
              },
              onAdjustReadiness = academicViewModel::updateExamReadiness,
              onNavigateToCourses = { selectedTab = "courses" },
              onNavigateToExams = { selectedTab = "exams" },
              onCreatePlanClick = {
                editingPlanWithTasks = null
                showPlanBuilderSheet = true
              },
              onNavigateToPlans = { selectedTab = "plan" },
              onExportScheduleClick = {
                if (allExams.isEmpty()) {
                  scope.launch {
                    snackbarHostState.showSnackbar("أضف امتحاناً واحداً على الأقل لتصدير الجدول")
                  }
                } else {
                  showExportSheet = true
                }
              },
              onOpenFocusTimerClick = { showFocusTimerSheet = true },
              onOpenAnalyticsClick = { showAnalyticsScreen = true },
              onOpenExamAlarmClick = { showExamAlarmSheet = true },
              activeAlarmsCount = scheduledAlarms.size,
              onMarkCourseCompleted = academicViewModel::markCourseCompleted,
              onManageCourseLectures = { course -> managingLecturesCourseId = course.id },
              activePlan = activePlan,
              contentBottomPadding = contentBottomPadding,
              listState = dashboardListState,
            )

            "courses" -> CoursesScreen(
              coursesState = coursesState,
              examsState = examsState,
              lecturesState = lecturesState,
              searchQuery = searchQuery,
              selectedSemester = selectedSemester,
              selectedSort = selectedSort,
              onRetry = academicViewModel::retrySync,
              onSearchQueryChange = academicViewModel::setCourseSearchQuery,
              onSemesterSelected = academicViewModel::setSemesterFilter,
              onSortSelected = academicViewModel::setCourseSortOption,
              onAddCourseClick = {
                editingCourse = null
                showCourseSheet = true
              },
              onEditCourseClick = { course ->
                editingCourse = course
                showCourseSheet = true
              },
              onAddExamForCourse = { course ->
                editingExam = null
                preselectedCourseIdForExam = course.id
                showExamSheet = true
              },
              onManageLecturesClick = { course ->
                managingLecturesCourseId = course.id
              },
              onIncrementCourseTopic = academicViewModel::incrementCourseTopics,
              onMarkCourseCompleted = academicViewModel::markCourseCompleted,
              onExamClick = { exam ->
                editingExam = exam
                preselectedCourseIdForExam = exam.courseId
                showExamSheet = true
              },
              contentBottomPadding = contentBottomPadding,
              listState = coursesListState,
            )

            "exams" -> ExamsScreen(
              coursesState = coursesState,
              examsState = examsState,
              selectedFilter = selectedExamFilter,
              onRetry = academicViewModel::retrySync,
              onFilterSelected = academicViewModel::setExamFilter,
              onAddExamClick = {
                editingExam = null
                preselectedCourseIdForExam = null
                showExamSheet = true
              },
              onAddCourseFirstClick = {
                editingCourse = null
                showCourseSheet = true
              },
              onExamClick = { exam ->
                editingExam = exam
                preselectedCourseIdForExam = exam.courseId
                showExamSheet = true
              },
              onAdjustReadiness = academicViewModel::updateExamReadiness,
              onToggleCompleted = academicViewModel::toggleExamCompleted,
              onExportScheduleClick = { showExportSheet = true },
              onOpenExamAlarmClick = { showExamAlarmSheet = true },
              scheduledAlarmExamIds = scheduledAlarms.keys,
              contentBottomPadding = contentBottomPadding,
              listState = examsListState,
            )

            "plan" -> StudyPlansScreen(
              studyPlansState = studyPlansState,
              onRetry = academicViewModel::retrySync,
              onCreatePlanClick = {
                editingPlanWithTasks = null
                showPlanBuilderSheet = true
              },
              onEditPlanClick = { planWithTasks ->
                editingPlanWithTasks = planWithTasks
                showPlanBuilderSheet = true
              },
              onAddTaskToPlanClick = { planWithTasks ->
                editingTask = null
                targetPlanForTask = planWithTasks.plan
              },
              onEditTaskClick = { planWithTasks, task ->
                editingTask = task
                targetPlanForTask = planWithTasks.plan
              },
              onToggleTaskCompleted = academicViewModel::toggleStudyTaskCompleted,
              contentBottomPadding = contentBottomPadding,
              listState = plansListState,
            )

            "overview" -> OverviewScreen(
              userDisplayName = user.displayName ?: "",
              userEmail = user.email ?: "",
              dashboardState = dashboardState,
              onRetry = academicViewModel::retrySync,
              onSignOutClick = {
                signOutUser(
                  credentialManager = credentialManager,
                  scope = scope,
                )
              },
              onOpenAnalyticsClick = { showAnalyticsScreen = true },
              contentBottomPadding = contentBottomPadding,
              listState = overviewListState,
            )
            }
          }

          SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
              .align(Alignment.BottomCenter)
              .padding(bottom = if (useNavRail || showAnalyticsScreen) 16.dp else 96.dp, start = 16.dp, end = 16.dp),
          ) { data ->
            Snackbar(
              snackbarData = data,
              containerColor = DeepSapphire,
              contentColor = GlassWhiteHigh,
              actionColor = LiquidCyan,
            )
          }
        }
      }

      if (!useNavRail && !showAnalyticsScreen) {
        LiquidGlassFloatingNavBar(
          tabs = navTabs,
          selectedTabId = selectedTab,
          onSelectTab = { selectedTab = it },
          modifier = Modifier.align(Alignment.BottomCenter),
        )
      }
    }
  }
}
