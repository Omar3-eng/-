package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ExamType(val code: String, val labelAr: String) {
  QUIZ("QUIZ", "كويز"),
  MIDTERM("MIDTERM", "منتصف الفصل"),
  FINAL("FINAL", "نهائي"),
  LAB("LAB", "عملي"),
  PROJECT("PROJECT", "مشروع");

  companion object {
    fun fromRaw(raw: String): ExamType =
      entries.firstOrNull { it.code == raw } ?: MIDTERM
  }
}

@Immutable
@Keep
@IgnoreExtraProperties
data class Course(
  @DocumentId val id: String = "",
  val userId: String = "",
  val name: String = "",
  val code: String = "",
  val instructor: String = "",
  val creditHours: Long = 3L,
  val semester: String = "",
  val colorKey: String = "cyan",
  val completedTopics: Long = 0L,
  val totalTopics: Long = 12L,
  val scheduleNote: String = "",
  val targetGrade: String = "A+",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val progressFraction: Float
    get() = if (totalTopics <= 0L) 0f else (completedTopics.toFloat() / totalTopics.toFloat()).coerceIn(0f, 1f)

  val progressPercent: Int
    get() = (progressFraction * 100f).toInt()

  fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
    "userId" to ownerUid,
    "name" to name.trim().take(100),
    "code" to code.trim().take(24),
    "instructor" to instructor.trim().take(80),
    "creditHours" to creditHours.coerceIn(1L, 12L),
    "semester" to semester.trim().take(40),
    "colorKey" to colorKey,
    "completedTopics" to completedTopics.coerceIn(0L, totalTopics.coerceIn(1L, 200L)),
    "totalTopics" to totalTopics.coerceIn(1L, 200L),
    "scheduleNote" to scheduleNote.trim().take(120),
    "targetGrade" to targetGrade.trim().take(10),
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  )

  fun toEditMap(): Map<String, Any> {
    val safeTotal = totalTopics.coerceIn(1L, 200L)
    val safeCompleted = completedTopics.coerceIn(0L, safeTotal)
    return mapOf(
      "name" to name.trim().take(100),
      "code" to code.trim().take(24),
      "instructor" to instructor.trim().take(80),
      "creditHours" to creditHours.coerceIn(1L, 12L),
      "semester" to semester.trim().take(40),
      "colorKey" to colorKey,
      "completedTopics" to safeCompleted,
      "totalTopics" to safeTotal,
      "scheduleNote" to scheduleNote.trim().take(120),
      "targetGrade" to targetGrade.trim().take(10),
      "updatedAt" to FieldValue.serverTimestamp(),
    )
  }
}

@Immutable
@Keep
@IgnoreExtraProperties
data class Exam(
  @DocumentId val id: String = "",
  val userId: String = "",
  val courseId: String = "",
  val courseName: String = "",
  val courseCode: String = "",
  val title: String = "",
  val examType: String = ExamType.MIDTERM.code,
  val examDateMillis: Long = 0L,
  val location: String = "",
  val seatNumber: String = "",
  val syllabusTopics: String = "",
  val readinessPercent: Long = 0L,
  val completed: Boolean = false,
  val scoreObtained: Long = 0L,
  val maxScore: Long = 100L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val parsedType: ExamType
    get() = ExamType.fromRaw(examType)

  fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
    "userId" to ownerUid,
    "courseId" to courseId,
    "courseName" to courseName.trim().take(100),
    "courseCode" to courseCode.trim().take(24),
    "title" to title.trim().take(120),
    "examType" to ExamType.fromRaw(examType).code,
    "examDateMillis" to examDateMillis.coerceAtLeast(0L),
    "location" to location.trim().take(120),
    "seatNumber" to seatNumber.trim().take(40),
    "syllabusTopics" to syllabusTopics.trim().take(300),
    "readinessPercent" to readinessPercent.coerceIn(0L, 100L),
    "completed" to completed,
    "scoreObtained" to scoreObtained.coerceIn(0L, 1000L),
    "maxScore" to maxScore.coerceIn(1L, 1000L),
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  )

  fun toEditMap(): Map<String, Any> = mapOf(
    "courseId" to courseId,
    "courseName" to courseName.trim().take(100),
    "courseCode" to courseCode.trim().take(24),
    "title" to title.trim().take(120),
    "examType" to ExamType.fromRaw(examType).code,
    "examDateMillis" to examDateMillis.coerceAtLeast(0L),
    "location" to location.trim().take(120),
    "seatNumber" to seatNumber.trim().take(40),
    "syllabusTopics" to syllabusTopics.trim().take(300),
    "readinessPercent" to readinessPercent.coerceIn(0L, 100L),
    "completed" to completed,
    "scoreObtained" to scoreObtained.coerceIn(0L, 1000L),
    "maxScore" to maxScore.coerceIn(1L, 1000L),
    "updatedAt" to FieldValue.serverTimestamp(),
  )
}

@Immutable
@Keep
@IgnoreExtraProperties
data class StudyPlan(
  @DocumentId val id: String = "",
  val userId: String = "",
  val title: String = "",
  val goalNote: String = "",
  val dailyHours: Long = 3L,
  val totalDays: Long = 7L,
  val startDateMillis: Long = 0L,
  val autoGenerated: Boolean = false,
  val colorKey: String = "cyan",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
    "userId" to ownerUid,
    "title" to title.trim().take(120),
    "goalNote" to goalNote.trim().take(240),
    "dailyHours" to dailyHours.coerceIn(1L, 12L),
    "totalDays" to totalDays.coerceIn(1L, 90L),
    "startDateMillis" to startDateMillis.coerceAtLeast(0L),
    "autoGenerated" to autoGenerated,
    "colorKey" to colorKey,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  )

  fun toEditMap(): Map<String, Any> = mapOf(
    "title" to title.trim().take(120),
    "goalNote" to goalNote.trim().take(240),
    "dailyHours" to dailyHours.coerceIn(1L, 12L),
    "totalDays" to totalDays.coerceIn(1L, 90L),
    "startDateMillis" to startDateMillis.coerceAtLeast(0L),
    "autoGenerated" to autoGenerated,
    "colorKey" to colorKey,
    "updatedAt" to FieldValue.serverTimestamp(),
  )
}

@Immutable
@Keep
@IgnoreExtraProperties
data class StudyTask(
  @DocumentId val id: String = "",
  val userId: String = "",
  val planId: String = "",
  val courseId: String = "",
  val courseName: String = "",
  val colorKey: String = "cyan",
  val title: String = "",
  val dayOffset: Long = 0L,
  val durationMinutes: Long = 60L,
  val completed: Boolean = false,
  val sortOrder: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(ownerUid: String, parentPlanId: String): Map<String, Any> = mapOf(
    "userId" to ownerUid,
    "planId" to parentPlanId,
    "courseId" to courseId,
    "courseName" to courseName.trim().take(100),
    "colorKey" to colorKey,
    "title" to title.trim().take(140),
    "dayOffset" to dayOffset.coerceIn(0L, 90L),
    "durationMinutes" to durationMinutes.coerceIn(10L, 480L),
    "completed" to completed,
    "sortOrder" to sortOrder.coerceIn(0L, 500L),
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  )

  fun toEditMap(): Map<String, Any> = mapOf(
    "courseId" to courseId,
    "courseName" to courseName.trim().take(100),
    "colorKey" to colorKey,
    "title" to title.trim().take(140),
    "dayOffset" to dayOffset.coerceIn(0L, 90L),
    "durationMinutes" to durationMinutes.coerceIn(10L, 480L),
    "completed" to completed,
    "sortOrder" to sortOrder.coerceIn(0L, 500L),
    "updatedAt" to FieldValue.serverTimestamp(),
  )
}

@Immutable
@Keep
@IgnoreExtraProperties
data class CourseLecture(
  @DocumentId val id: String = "",
  val userId: String = "",
  val courseId: String = "",
  val courseName: String = "",
  val lectureNumber: Long = 1L,
  val title: String = "",
  val notes: String = "",
  val studied: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
    "userId" to ownerUid,
    "courseId" to courseId,
    "courseName" to courseName.trim().take(100),
    "lectureNumber" to lectureNumber.coerceIn(1L, 200L),
    "title" to title.trim().take(140),
    "notes" to notes.trim().take(300),
    "studied" to studied,
    "createdAt" to FieldValue.serverTimestamp(),
    "updatedAt" to FieldValue.serverTimestamp(),
  )

  fun toEditMap(): Map<String, Any> = mapOf(
    "courseName" to courseName.trim().take(100),
    "lectureNumber" to lectureNumber.coerceIn(1L, 200L),
    "title" to title.trim().take(140),
    "notes" to notes.trim().take(300),
    "studied" to studied,
    "updatedAt" to FieldValue.serverTimestamp(),
  )
}


