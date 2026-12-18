package com.example

import com.example.alarm.ExamAlarmScheduler
import com.example.alarm.ExamLeadOption
import com.example.data.AcademicInsights
import com.example.data.StudyAlertSeverity
import com.example.data.StudyPlanGenerator
import com.example.data.model.Course
import com.example.data.model.CourseLecture
import com.example.data.model.Exam
import com.example.data.model.ExamType
import com.example.data.model.StudyPlan
import com.example.data.model.StudyTask
import com.example.export.ExamScheduleExporter
import com.example.ui.components.computeCountdown
import com.example.ui.components.formatShortCountdownAr
import com.example.ui.components.greetingArForHour
import com.example.ui.components.urgencyColorForExam
import com.example.ui.theme.CourseTint
import com.example.ui.theme.LiquidAmber
import com.example.ui.theme.LiquidCyan
import com.example.ui.theme.LiquidEmerald
import com.example.ui.theme.LiquidRose
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AcademicDomainUnitTest {

  @Test
  fun course_progress_math_clamps_and_handles_zero() {
    val halfCourse = Course(completedTopics = 6L, totalTopics = 12L)
    assertEquals(0.5f, halfCourse.progressFraction, 0.001f)
    assertEquals(50, halfCourse.progressPercent)

    val zeroTotalCourse = Course(completedTopics = 3L, totalTopics = 0L)
    assertEquals(0f, zeroTotalCourse.progressFraction, 0.001f)
    assertEquals(0, zeroTotalCourse.progressPercent)

    val overflowCourse = Course(completedTopics = 20L, totalTopics = 10L)
    assertEquals(1f, overflowCourse.progressFraction, 0.001f)
    assertEquals(100, overflowCourse.progressPercent)
  }

  @Test
  fun course_maps_match_firestore_rules_and_exclude_id() {
    val course = Course(
      id = "course_doc_1",
      name = "  الذكاء الاصطناعي  ",
      code = "CS401",
      instructor = "د. سلمى",
      creditHours = 99L,
      semester = "خريف 2026",
      colorKey = "violet",
      completedTopics = 30L,
      totalTopics = 15L,
      scheduleNote = "الإثنين 11:00",
      targetGrade = "A+",
    )

    val createMap = course.toCreateMap("user_123")
    assertFalse("DocumentId 'id' must never be written to Firestore", createMap.containsKey("id"))
    assertEquals("user_123", createMap["userId"])
    assertEquals("الذكاء الاصطناعي", createMap["name"])
    assertEquals(12L, createMap["creditHours"])
    assertEquals(15L, createMap["totalTopics"])
    assertEquals(15L, createMap["completedTopics"])
    assertTrue(createMap.containsKey("createdAt"))
    assertTrue(createMap.containsKey("updatedAt"))

    val editMap = course.toEditMap()
    assertFalse(editMap.containsKey("id"))
    assertFalse("Edit map must not mutate userId", editMap.containsKey("userId"))
    assertFalse("Edit map must not overwrite createdAt", editMap.containsKey("createdAt"))
    assertTrue(editMap.containsKey("updatedAt"))
  }

  @Test
  fun exam_maps_and_type_fallback_respect_bounds() {
    assertEquals(ExamType.MIDTERM, ExamType.fromRaw("UNKNOWN_TYPE"))
    assertEquals(ExamType.FINAL, ExamType.fromRaw("FINAL"))

    val exam = Exam(
      id = "exam_1",
      courseId = "course_1",
      courseName = "هياكل البيانات",
      courseCode = "CS204",
      title = "امتحان عملي",
      examType = "LAB",
      examDateMillis = 1_700_000_000_000L,
      readinessPercent = 150L,
      completed = false,
      scoreObtained = -5L,
      maxScore = 0L,
    )

    val createMap = exam.toCreateMap("uid_abc")
    assertFalse(createMap.containsKey("id"))
    assertEquals("uid_abc", createMap["userId"])
    assertEquals(100L, createMap["readinessPercent"])
    assertEquals(0L, createMap["scoreObtained"])
    assertEquals(1L, createMap["maxScore"])
    assertTrue(createMap.containsKey("createdAt"))
    assertTrue(createMap.containsKey("updatedAt"))
  }

  @Test
  fun countdown_urgency_and_greeting_work_correctly() {
    val now = 1_000_000_000L
    val future = now + (2L * 24L * 3600L + 3L * 3600L + 15L * 60L + 20L) * 1000L
    val parts = computeCountdown(future, now)
    assertFalse(parts.isPast)
    assertEquals(2L, parts.days)
    assertEquals(3L, parts.hours)
    assertEquals(15L, parts.minutes)
    assertEquals(20L, parts.seconds)

    val pastParts = computeCountdown(now - 5000L, now)
    assertTrue(pastParts.isPast)
    assertEquals("حان الموعد", formatShortCountdownAr(now - 5000L, completed = false, nowMillis = now))
    assertEquals("مكتمل", formatShortCountdownAr(now - 5000L, completed = true, nowMillis = now))

    assertEquals(LiquidEmerald, urgencyColorForExam(future, completed = true, nowMillis = now))
    assertEquals(LiquidRose, urgencyColorForExam(now + 3600_000L, completed = false, nowMillis = now))
    assertEquals(LiquidAmber, urgencyColorForExam(now + 5L * 24L * 3600_000L, completed = false, nowMillis = now))
    assertEquals(LiquidCyan, urgencyColorForExam(now + 14L * 24L * 3600_000L, completed = false, nowMillis = now))

    assertEquals("صباح الإنجاز", greetingArForHour(9))
    assertEquals("طاب يومك الدراسي", greetingArForHour(14))
    assertEquals("مساء التركيز", greetingArForHour(21))
    assertEquals(CourseTint.CYAN, CourseTint.fromKey("nonexistent"))
  }

  @Test
  fun study_plan_generator_and_maps_respect_rules_and_prioritize_urgent_exams() {
    val now = 1_700_000_000_000L
    val urgentCourse = Course(
      id = "c_urgent",
      name = "الخوارزميات",
      completedTopics = 2L,
      totalTopics = 12L,
      creditHours = 4L,
      colorKey = "rose",
    )
    val calmCourse = Course(
      id = "c_calm",
      name = "الكتابة التقنية",
      completedTopics = 9L,
      totalTopics = 10L,
      creditHours = 2L,
      colorKey = "cyan",
    )
    val urgentExam = Exam(
      id = "e1",
      courseId = "c_urgent",
      courseName = "الخوارزميات",
      title = "امتحان منتصف الفصل",
      examDateMillis = now + 2L * 24L * 3600_000L,
      readinessPercent = 30L,
      completed = false,
    )

    val result = StudyPlanGenerator.buildSmartPlan(
      title = "  خطة الأسبوع  ",
      goalNote = "",
      courses = listOf(calmCourse, urgentCourse),
      exams = listOf(urgentExam),
      dailyHours = 3L,
      totalDays = 5L,
      startDateMillis = now,
      colorKey = "violet",
      nowMillis = now,
    )

    assertTrue(result.tasks.isNotEmpty())
    assertEquals("c_urgent", result.tasks.first().courseId)
    assertTrue(result.tasks.all { it.dayOffset in 0L..4L })
    assertTrue(result.tasks.all { it.durationMinutes in 10L..480L })

    val planMap = StudyPlan(
      id = "p1",
      title = "خطة المراجعة",
      dailyHours = 20L,
      totalDays = 100L,
      colorKey = "cyan",
    ).toCreateMap("uid_1")
    assertFalse(planMap.containsKey("id"))
    assertEquals(12L, planMap["dailyHours"])
    assertEquals(90L, planMap["totalDays"])

    val taskMap = StudyTask(
      id = "t1",
      planId = "p1",
      courseId = "c_urgent",
      courseName = "الخوارزميات",
      title = "مراجعة الفصل الأول",
      durationMinutes = 5L,
    ).toCreateMap("uid_1", "p1")
    assertFalse(taskMap.containsKey("id"))
    assertEquals("p1", taskMap["planId"])
    assertEquals(10L, taskMap["durationMinutes"])
  }

  @Test
  fun academic_insights_computes_weighted_gpa_and_exam_averages() {
    assertEquals(4.0, AcademicInsights.gradeToGpa4("A+")!!, 0.001)
    assertEquals(3.3, AcademicInsights.gradeToGpa4("B+")!!, 0.001)
    assertEquals(null, AcademicInsights.gradeToGpa4("unknown"))

    val courses = listOf(
      Course(id = "c1", name = "مادة 1", creditHours = 4L, targetGrade = "A", completedTopics = 9L, totalTopics = 10L),
      Course(id = "c2", name = "مادة 2", creditHours = 2L, targetGrade = "B", completedTopics = 4L, totalTopics = 10L),
    )
    val exams = listOf(
      Exam(id = "e1", completed = true, scoreObtained = 45L, maxScore = 50L, readinessPercent = 100L),
      Exam(id = "e2", completed = false, readinessPercent = 70L),
    )
    val insight = AcademicInsights.computeInsights(courses, exams)
    // (4.0*4 + 3.0*2) / 6 = 22/6 = 3.67
    assertEquals(3.67, insight.estimatedGpa4, 0.01)
    assertEquals(6L, insight.totalCredits)
    assertEquals(90, insight.completedExamAveragePercent)
    assertEquals(70, insight.readinessWeightedPercent)
    assertEquals("مادة 1", insight.topCourseName)
  }

  @Test
  fun exam_export_filter_sorts_upcoming_before_completed() {
    val exams = listOf(
      Exam(id = "done", completed = true, examDateMillis = 1000L),
      Exam(id = "later", completed = false, examDateMillis = 5000L),
      Exam(id = "sooner", completed = false, examDateMillis = 2000L),
    )
    val upcomingOnly = ExamScheduleExporter.filterExamsForExport(exams, upcomingOnly = true)
    assertEquals(listOf("sooner", "later"), upcomingOnly.map { it.id })

    val allSorted = ExamScheduleExporter.filterExamsForExport(exams, upcomingOnly = false)
    assertEquals(listOf("sooner", "later", "done"), allSorted.map { it.id })
  }

  @Test
  fun cumulative_gpa_simulator_and_study_audit_work_accurately() {
    val c1 = Course(id = "c1", name = "البرمجة", creditHours = 3L, targetGrade = "B", completedTopics = 10L, totalTopics = 10L)
    val c2 = Course(id = "c2", name = "الرياضيات", creditHours = 3L, targetGrade = "C", completedTopics = 4L, totalTopics = 12L)

    // With override c2 -> A (4.0), semester GPA = (3.0*3 + 4.0*3)/6 = 3.50
    // Prior: 3.00 over 14 credits -> total points = 42 + 21 = 63 / 20 = 3.15
    val sim = AcademicInsights.simulateCumulativeGpa(
      courses = listOf(c1, c2),
      gradeOverrides = mapOf("c2" to "A"),
      priorGpa = 3.00,
      priorCredits = 14L,
    )
    assertEquals(3.50, sim.semesterGpa, 0.01)
    assertEquals(3.15, sim.cumulativeGpa, 0.01)
    assertEquals(0.15, sim.deltaFromPrior, 0.01)
    assertEquals(20L, sim.totalCredits)

    val now = 1_700_000_000_000L
    val nearExam = Exam(
      id = "ex1",
      courseId = "c2",
      courseName = "الرياضيات",
      title = "منتصف الفصل",
      examDateMillis = now + 2L * 24L * 3600_000L,
      completed = false,
    )
    val audit = AcademicInsights.auditCourseStudyProgress(listOf(c1, c2), listOf(nearExam), now)
    assertEquals(1, audit.completedCoursesCount)
    assertEquals(1, audit.pendingCoursesCount)
    assertEquals(8L, audit.totalRemainingLectures)
    assertEquals("c2", audit.criticalAlertCourse?.course?.id)
    assertEquals(StudyAlertSeverity.CRITICAL, audit.audits.first().severity)
    assertEquals(StudyAlertSeverity.COMPLETED, audit.audits.last().severity)
  }

  @Test
  fun course_lecture_maps_match_firestore_rules_and_clamp_bounds() {
    val lecture = CourseLecture(
      id = "lec_1",
      courseId = "course_1",
      courseName = "  نظم التشغيل  ",
      lectureNumber = 250L,
      title = "  جدولة العمليات  ",
      notes = "مراجعة خوارزمية Round Robin",
      studied = true,
    )

    val createMap = lecture.toCreateMap("uid_xyz")
    assertFalse("DocumentId 'id' must never be written to Firestore", createMap.containsKey("id"))
    assertEquals("uid_xyz", createMap["userId"])
    assertEquals("course_1", createMap["courseId"])
    assertEquals("نظم التشغيل", createMap["courseName"])
    assertEquals(200L, createMap["lectureNumber"])
    assertEquals("جدولة العمليات", createMap["title"])
    assertEquals(true, createMap["studied"])
    assertTrue(createMap.containsKey("createdAt"))
    assertTrue(createMap.containsKey("updatedAt"))

    val editMap = lecture.toEditMap()
    assertFalse(editMap.containsKey("id"))
    assertFalse("Edit map must not mutate userId", editMap.containsKey("userId"))
    assertFalse("Edit map must not mutate courseId", editMap.containsKey("courseId"))
    assertFalse("Edit map must not overwrite createdAt", editMap.containsKey("createdAt"))
    assertTrue(editMap.containsKey("updatedAt"))
  }

  @Test
  fun exam_alarm_lead_labels_and_request_codes_are_valid() {
    assertEquals("قبل 30 د", ExamLeadOption.labelForMinutes(30L))
    assertEquals("قبل ساعة", ExamLeadOption.labelForMinutes(60L))
    assertEquals("قبل 24 ساعة", ExamLeadOption.labelForMinutes(1440L))
    assertEquals("قبل 45 دقيقة", ExamLeadOption.labelForMinutes(45L))

    val codeA1 = ExamAlarmScheduler.requestCodeFor("exam_alpha", isTest = false)
    val codeA2 = ExamAlarmScheduler.requestCodeFor("exam_alpha", isTest = false)
    val codeTest = ExamAlarmScheduler.requestCodeFor("exam_alpha", isTest = true)
    assertEquals(codeA1, codeA2)
    assertTrue(codeA1 > 0)
    assertTrue(codeTest > 0)
    assertTrue(codeA1 != codeTest)
  }
}
