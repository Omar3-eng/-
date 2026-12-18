package com.example.data

import androidx.compose.runtime.Immutable
import com.example.data.model.Course
import com.example.data.model.Exam
import kotlin.math.roundToInt

@Immutable
data class AcademicGpaInsight(
  val estimatedGpa4: Double,
  val totalCredits: Long,
  val completedExamAveragePercent: Int?,
  val readinessWeightedPercent: Int,
  val topCourseName: String?,
)

@Immutable
data class GpaSimulationResult(
  val semesterGpa: Double,
  val semesterCredits: Long,
  val cumulativeGpa: Double,
  val totalCredits: Long,
  val deltaFromPrior: Double,
  val tierLabelAr: String,
)

enum class StudyAlertSeverity(val labelAr: String) {
  CRITICAL("تنبيه عاجل قبل الامتحان"),
  WARNING("مذاكرة غير مكتملة"),
  COMPLETED("مكتملة المذاكرة"),
}

@Immutable
data class CourseStudyAudit(
  val course: Course,
  val remainingLectures: Long,
  val isCompleted: Boolean,
  val nextUpcomingExam: Exam?,
  val daysUntilExam: Long?,
  val severity: StudyAlertSeverity,
  val messageAr: String,
)

@Immutable
data class SmartStudySummary(
  val audits: List<CourseStudyAudit>,
  val completedCoursesCount: Int,
  val pendingCoursesCount: Int,
  val totalRemainingLectures: Long,
  val criticalAlertCourse: CourseStudyAudit?,
  val topPendingCourse: CourseStudyAudit?,
)

object AcademicInsights {

  val StandardGrades = listOf("A+", "A", "A-", "B+", "B", "B-", "C+", "C", "C-", "D+", "D", "F")

  fun gradeToGpa4(grade: String): Double? {
    val clean = grade.trim().uppercase()
    return when (clean) {
      "A+", "أ+" -> 4.0
      "A", "أ" -> 4.0
      "A-", "أ-" -> 3.7
      "B+", "ب+" -> 3.3
      "B", "ب" -> 3.0
      "B-", "ب-" -> 2.7
      "C+", "ج+" -> 2.3
      "C", "ج" -> 2.0
      "C-", "ج-" -> 1.7
      "D+", "د+" -> 1.3
      "D", "د" -> 1.0
      "F", "ر" -> 0.0
      else -> null
    }
  }

  fun gpaTierLabelAr(gpa: Double): String = when {
    gpa >= 3.70 -> "ممتاز مع مرتبة الشرف"
    gpa >= 3.30 -> "ممتاز"
    gpa >= 2.70 -> "جيد جداً"
    gpa >= 2.00 -> "جيد"
    gpa >= 1.00 -> "مقبول"
    gpa > 0.0 -> "يحتاج خطة رفع معدل"
    else -> "أضف التقديرات لحساب المعدل"
  }

  fun computeInsights(
    courses: List<Course>,
    exams: List<Exam>,
  ): AcademicGpaInsight {
    val totalCredits = courses.sumOf { it.creditHours }

    var weightedPoints = 0.0
    var gpaCredits = 0L
    courses.forEach { course ->
      val pts = gradeToGpa4(course.targetGrade)
      if (pts != null && course.creditHours > 0L) {
        weightedPoints += pts * course.creditHours
        gpaCredits += course.creditHours
      }
    }
    val estimatedGpa = if (gpaCredits > 0L) {
      ((weightedPoints / gpaCredits) * 100.0).roundToInt() / 100.0
    } else {
      0.0
    }

    val scored = exams.filter { it.completed && it.scoreObtained > 0L && it.maxScore > 0L }
    val avgScore = if (scored.isEmpty()) null else {
      scored.map { (it.scoreObtained.toDouble() / it.maxScore.toDouble()) * 100.0 }.average().roundToInt()
    }

    val upcoming = exams.filter { !it.completed }
    val readinessWeighted = if (upcoming.isEmpty()) {
      if (exams.isEmpty()) 0 else 100
    } else {
      upcoming.map { it.readinessPercent }.average().roundToInt()
    }

    val topCourse = courses.maxByOrNull { it.progressPercent }?.name

    return AcademicGpaInsight(
      estimatedGpa4 = estimatedGpa,
      totalCredits = totalCredits,
      completedExamAveragePercent = avgScore,
      readinessWeightedPercent = readinessWeighted,
      topCourseName = topCourse,
    )
  }

  fun simulateCumulativeGpa(
    courses: List<Course>,
    gradeOverrides: Map<String, String> = emptyMap(),
    priorGpa: Double = 0.0,
    priorCredits: Long = 0L,
  ): GpaSimulationResult {
    val safePriorCredits = priorCredits.coerceIn(0L, 300L)
    val safePriorGpa = priorGpa.coerceIn(0.0, 4.0)

    var semPoints = 0.0
    var semCredits = 0L
    courses.forEach { course ->
      val chosenGrade = gradeOverrides[course.id] ?: course.targetGrade.ifBlank { "A" }
      val pts = gradeToGpa4(chosenGrade)
      if (pts != null && course.creditHours > 0L) {
        semPoints += pts * course.creditHours
        semCredits += course.creditHours
      }
    }

    val semesterGpa = if (semCredits > 0L) {
      ((semPoints / semCredits) * 100.0).roundToInt() / 100.0
    } else {
      0.0
    }

    val totalCredits = safePriorCredits + semCredits
    val cumulativeRaw = if (totalCredits > 0L) {
      ((safePriorGpa * safePriorCredits) + semPoints) / totalCredits.toDouble()
    } else {
      0.0
    }
    val cumulativeGpa = (cumulativeRaw * 100.0).roundToInt() / 100.0
    val delta = if (safePriorCredits > 0L) {
      ((cumulativeGpa - safePriorGpa) * 100.0).roundToInt() / 100.0
    } else {
      0.0
    }

    return GpaSimulationResult(
      semesterGpa = semesterGpa,
      semesterCredits = semCredits,
      cumulativeGpa = cumulativeGpa,
      totalCredits = totalCredits,
      deltaFromPrior = delta,
      tierLabelAr = gpaTierLabelAr(cumulativeGpa),
    )
  }

  fun auditCourseStudyProgress(
    courses: List<Course>,
    exams: List<Exam>,
    nowMillis: Long = System.currentTimeMillis(),
  ): SmartStudySummary {
    val upcomingByCourse = exams
      .filter { !it.completed && it.examDateMillis >= nowMillis - 3_600_000L }
      .sortedBy { it.examDateMillis }
      .groupBy { it.courseId }

    val audits = courses.map { course ->
      val remaining = (course.totalTopics - course.completedTopics).coerceAtLeast(0L)
      val completed = course.totalTopics > 0L && remaining == 0L
      val nextExam = upcomingByCourse[course.id]?.firstOrNull()
      val daysUntil = nextExam?.let {
        ((it.examDateMillis - nowMillis) / (1000L * 60L * 60L * 24L)).coerceAtLeast(0L)
      }

      val severity = when {
        completed -> StudyAlertSeverity.COMPLETED
        nextExam != null && ((daysUntil ?: 99L) <= 7L || course.progressPercent < 65) ->
          StudyAlertSeverity.CRITICAL
        else -> StudyAlertSeverity.WARNING
      }

      val message = when (severity) {
        StudyAlertSeverity.COMPLETED ->
          "تم إنهاء مذاكرة جميع المحاضرات (${course.totalTopics}/${course.totalTopics}) بنجاح"
        StudyAlertSeverity.CRITICAL -> {
          val dayText = when (daysUntil) {
            0L -> "اليوم"
            1L -> "غداً"
            else -> "بعد $daysUntil أيام"
          }
          "تنبيه ذكي: متبقي $remaining محاضرة قبل امتحان ${nextExam?.title ?: course.name} ($dayText)"
        }
        StudyAlertSeverity.WARNING ->
          "متبقي $remaining من ${course.totalTopics} محاضرة لإتمام مذاكرة المادة بالكامل"
      }

      CourseStudyAudit(
        course = course,
        remainingLectures = remaining,
        isCompleted = completed,
        nextUpcomingExam = nextExam,
        daysUntilExam = daysUntil,
        severity = severity,
        messageAr = message,
      )
    }.sortedWith(
      compareBy<CourseStudyAudit> {
        when (it.severity) {
          StudyAlertSeverity.CRITICAL -> 0
          StudyAlertSeverity.WARNING -> 1
          StudyAlertSeverity.COMPLETED -> 2
        }
      }.thenBy { it.daysUntilExam ?: Long.MAX_VALUE }
        .thenByDescending { it.remainingLectures }
    )

    val completedCount = audits.count { it.isCompleted }
    val pendingCount = audits.count { !it.isCompleted }
    val totalRemaining = audits.sumOf { it.remainingLectures }
    val critical = audits.firstOrNull { it.severity == StudyAlertSeverity.CRITICAL }
    val topPending = audits.firstOrNull { !it.isCompleted }

    return SmartStudySummary(
      audits = audits,
      completedCoursesCount = completedCount,
      pendingCoursesCount = pendingCount,
      totalRemainingLectures = totalRemaining,
      criticalAlertCourse = critical,
      topPendingCourse = topPending,
    )
  }
}
