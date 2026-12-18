package com.example.data

import android.content.Context
import com.example.R
import com.example.data.model.Course
import com.example.data.model.CourseLecture
import com.example.data.model.Exam
import com.example.data.model.StudyPlan
import com.example.data.model.StudyTask
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AcademicRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("يجب تسجيل الدخول بحساب Google قبل حفظ البيانات.")

  fun observeCourses(userId: String): Flow<List<Course>> = flow {
    require(userId.isNotBlank()) { "User ID must not be blank" }
    val path = "users/$userId/courses"
    emitAll(
      db.collection("users").document(userId).collection("courses")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(Course::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeExams(userId: String): Flow<List<Exam>> = flow {
    require(userId.isNotBlank()) { "User ID must not be blank" }
    val path = "users/$userId/exams"
    emitAll(
      db.collection("users").document(userId).collection("exams")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(Exam::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun addCourse(userId: String, course: Course): Result<String> {
    var docPath = "users/$userId/courses"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
      require(course.name.trim().isNotEmpty()) { "اسم المادة مطلوب" }
      require(course.totalTopics in 1L..200L) { "عدد المحاضرات يجب أن يكون بين 1 و 200" }
      require(course.creditHours in 1L..12L) { "الساعات المعتمدة يجب أن تكون بين 1 و 12" }

      val docRef = db.collection("users").document(uid).collection("courses").document()
      docPath = docRef.path
      docRef.set(course.toCreateMap(uid)).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateCourse(userId: String, course: Course): Result<Unit> {
    var docPath = "users/$userId/courses/${course.id}"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
      require(course.id.isNotBlank()) { "Course ID must not be blank" }
      require(course.name.trim().isNotEmpty()) { "اسم المادة مطلوب" }
      require(course.totalTopics in 1L..200L) { "عدد المحاضرات يجب أن يكون بين 1 و 200" }
      require(course.creditHours in 1L..12L) { "الساعات المعتمدة يجب أن تكون بين 1 و 12" }

      val docRef = db.collection("users").document(uid).collection("courses").document(course.id)
      docPath = docRef.path
      docRef.update(course.toEditMap()).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateCourseTopics(
    userId: String,
    courseId: String,
    completedTopics: Long,
    totalTopics: Long,
  ): Result<Unit> {
    var docPath = "users/$userId/courses/$courseId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
      require(courseId.isNotBlank()) { "Course ID must not be blank" }
      val clamped = completedTopics.coerceIn(0L, totalTopics.coerceIn(1L, 200L))
      val docRef = db.collection("users").document(uid).collection("courses").document(courseId)
      docPath = docRef.path
      docRef.update(
        mapOf(
          "completedTopics" to clamped,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteCourseAndExams(
    userId: String,
    courseId: String,
    linkedExamIds: List<String>,
    linkedLectureIds: List<String> = emptyList(),
  ): Result<Unit> {
    var docPath = "users/$userId/courses/$courseId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
      require(courseId.isNotBlank()) { "Course ID must not be blank" }

      val batch = db.batch()
      val userDoc = db.collection("users").document(uid)
      val courseRef = userDoc.collection("courses").document(courseId)
      docPath = courseRef.path
      linkedExamIds.forEach { examId ->
        if (examId.isNotBlank()) {
          batch.delete(userDoc.collection("exams").document(examId))
        }
      }
      linkedLectureIds.forEach { lectureId ->
        if (lectureId.isNotBlank()) {
          batch.delete(userDoc.collection("lectures").document(lectureId))
        }
      }
      batch.delete(courseRef)
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun addExam(userId: String, exam: Exam): Result<String> {
    var docPath = "users/$userId/exams"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
      require(exam.courseId.isNotBlank()) { "يرجى اختيار المادة الدراسية" }
      require(exam.courseName.trim().isNotEmpty()) { "اسم المادة مطلوب" }
      require(exam.title.trim().isNotEmpty()) { "عنوان الامتحان مطلوب" }

      val docRef = db.collection("users").document(uid).collection("exams").document()
      docPath = docRef.path
      docRef.set(exam.toCreateMap(uid)).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateExam(userId: String, exam: Exam): Result<Unit> {
    var docPath = "users/$userId/exams/${exam.id}"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
      require(exam.id.isNotBlank()) { "Exam ID must not be blank" }
      require(exam.courseId.isNotBlank()) { "يرجى اختيار المادة الدراسية" }
      require(exam.title.trim().isNotEmpty()) { "عنوان الامتحان مطلوب" }

      val docRef = db.collection("users").document(uid).collection("exams").document(exam.id)
      docPath = docRef.path
      docRef.update(exam.toEditMap()).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateExamReadiness(
    userId: String,
    examId: String,
    readinessPercent: Long,
  ): Result<Unit> {
    var docPath = "users/$userId/exams/$examId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
      require(examId.isNotBlank()) { "Exam ID must not be blank" }

      val docRef = db.collection("users").document(uid).collection("exams").document(examId)
      docPath = docRef.path
      docRef.update(
        mapOf(
          "readinessPercent" to readinessPercent.coerceIn(0L, 100L),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun toggleExamCompletion(
    userId: String,
    examId: String,
    completed: Boolean,
    scoreObtained: Long,
    maxScore: Long,
    readinessPercent: Long,
  ): Result<Unit> {
    var docPath = "users/$userId/exams/$examId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
      require(examId.isNotBlank()) { "Exam ID must not be blank" }

      val docRef = db.collection("users").document(uid).collection("exams").document(examId)
      docPath = docRef.path
      docRef.update(
        mapOf(
          "completed" to completed,
          "scoreObtained" to scoreObtained.coerceIn(0L, 1000L),
          "maxScore" to maxScore.coerceIn(1L, 1000L),
          "readinessPercent" to readinessPercent.coerceIn(0L, 100L),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteExam(userId: String, examId: String): Result<Unit> {
    var docPath = "users/$userId/exams/$examId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
      require(examId.isNotBlank()) { "Exam ID must not be blank" }

      val docRef = db.collection("users").document(uid).collection("exams").document(examId)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  fun observeStudyPlans(userId: String): Flow<List<StudyPlan>> = flow {
    require(userId.isNotBlank()) { "User ID must not be blank" }
    val path = "users/$userId/studyPlans"
    emitAll(
      db.collection("users").document(userId).collection("studyPlans")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(StudyPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeStudyTasks(userId: String): Flow<List<StudyTask>> = flow {
    require(userId.isNotBlank()) { "User ID must not be blank" }
    val path = "users/$userId/studyTasks"
    emitAll(
      db.collection("users").document(userId).collection("studyTasks")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(StudyTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun createStudyPlanWithTasks(
    userId: String,
    plan: StudyPlan,
    tasks: List<StudyTask>,
  ): Result<String> {
    var docPath = "users/$userId/studyPlans"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
      require(plan.title.trim().isNotEmpty()) { "عنوان الخطة الدراسية مطلوب" }

      val userDoc = db.collection("users").document(uid)
      val planRef = userDoc.collection("studyPlans").document()
      docPath = planRef.path

      val batch = db.batch()
      batch.set(planRef, plan.toCreateMap(uid))
      tasks.take(60).forEachIndexed { index, task ->
        if (task.title.trim().isNotEmpty()) {
          val taskRef = userDoc.collection("studyTasks").document()
          batch.set(
            taskRef,
            task.copy(sortOrder = index.toLong()).toCreateMap(uid, planRef.id),
          )
        }
      }
      batch.commit().await()
      Result.success(planRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateStudyPlan(userId: String, plan: StudyPlan): Result<Unit> {
    var docPath = "users/$userId/studyPlans/${plan.id}"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
      require(plan.id.isNotBlank()) { "Study plan ID must not be blank" }
      require(plan.title.trim().isNotEmpty()) { "عنوان الخطة الدراسية مطلوب" }

      val docRef = db.collection("users").document(uid).collection("studyPlans").document(plan.id)
      docPath = docRef.path
      docRef.update(plan.toEditMap()).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteStudyPlanAndTasks(
    userId: String,
    planId: String,
    linkedTaskIds: List<String>,
  ): Result<Unit> {
    var docPath = "users/$userId/studyPlans/$planId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
      require(planId.isNotBlank()) { "Study plan ID must not be blank" }

      val userDoc = db.collection("users").document(uid)
      val planRef = userDoc.collection("studyPlans").document(planId)
      docPath = planRef.path

      val batch = db.batch()
      linkedTaskIds.forEach { taskId ->
        if (taskId.isNotBlank()) {
          batch.delete(userDoc.collection("studyTasks").document(taskId))
        }
      }
      batch.delete(planRef)
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun addStudyTask(userId: String, task: StudyTask): Result<String> {
    var docPath = "users/$userId/studyTasks"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
      require(task.planId.isNotBlank()) { "معرّف الخطة مطلوب" }
      require(task.title.trim().isNotEmpty()) { "عنوان جلسة المذاكرة مطلوب" }

      val taskRef = db.collection("users").document(uid).collection("studyTasks").document()
      docPath = taskRef.path
      taskRef.set(task.toCreateMap(uid, task.planId)).await()
      Result.success(taskRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateStudyTask(userId: String, task: StudyTask): Result<Unit> {
    var docPath = "users/$userId/studyTasks/${task.id}"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
      require(task.id.isNotBlank()) { "Task ID must not be blank" }
      require(task.title.trim().isNotEmpty()) { "عنوان جلسة المذاكرة مطلوب" }

      val taskRef = db.collection("users").document(uid).collection("studyTasks").document(task.id)
      docPath = taskRef.path
      taskRef.update(task.toEditMap()).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun toggleStudyTaskCompleted(
    userId: String,
    taskId: String,
    completed: Boolean,
  ): Result<Unit> {
    var docPath = "users/$userId/studyTasks/$taskId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
      require(taskId.isNotBlank()) { "Task ID must not be blank" }

      val taskRef = db.collection("users").document(uid).collection("studyTasks").document(taskId)
      docPath = taskRef.path
      taskRef.update(
        mapOf(
          "completed" to completed,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteStudyTask(userId: String, taskId: String): Result<Unit> {
    var docPath = "users/$userId/studyTasks/$taskId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
      require(taskId.isNotBlank()) { "Task ID must not be blank" }

      val taskRef = db.collection("users").document(uid).collection("studyTasks").document(taskId)
      docPath = taskRef.path
      taskRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  fun observeLectures(userId: String): Flow<List<CourseLecture>> = flow {
    require(userId.isNotBlank()) { "User ID must not be blank" }
    val path = "users/$userId/lectures"
    emitAll(
      db.collection("users").document(userId).collection("lectures")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(CourseLecture::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun addLectureWithCourseSync(
    userId: String,
    lecture: CourseLecture,
    newCompletedTopics: Long,
    newTotalTopics: Long,
  ): Result<String> {
    var docPath = "users/$userId/lectures"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
      require(lecture.courseId.isNotBlank()) { "معرّف المادة مطلوب" }
      require(lecture.courseName.trim().isNotEmpty()) { "اسم المادة مطلوب" }
      require(lecture.title.trim().isNotEmpty()) { "عنوان المحاضرة مطلوب" }

      val safeTotal = newTotalTopics.coerceIn(1L, 200L)
      val safeCompleted = newCompletedTopics.coerceIn(0L, safeTotal)

      val userDoc = db.collection("users").document(uid)
      val lectureRef = userDoc.collection("lectures").document()
      val courseRef = userDoc.collection("courses").document(lecture.courseId)
      docPath = lectureRef.path

      val batch = db.batch()
      batch.set(lectureRef, lecture.toCreateMap(uid))
      batch.update(
        courseRef,
        mapOf(
          "completedTopics" to safeCompleted,
          "totalTopics" to safeTotal,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      Result.success(lectureRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun generateLecturesWithCourseSync(
    userId: String,
    course: Course,
    lecturesToCreate: List<CourseLecture>,
    newCompletedTopics: Long,
    newTotalTopics: Long,
  ): Result<Unit> {
    var docPath = "users/$userId/lectures"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
      require(course.id.isNotBlank()) { "Course ID must not be blank" }
      require(lecturesToCreate.isNotEmpty()) { "لا توجد محاضرات لإضافتها" }

      val safeTotal = newTotalTopics.coerceIn(1L, 200L)
      val safeCompleted = newCompletedTopics.coerceIn(0L, safeTotal)

      val userDoc = db.collection("users").document(uid)
      val courseRef = userDoc.collection("courses").document(course.id)
      val batch = db.batch()

      lecturesToCreate.take(200).forEach { item ->
        val lectureRef = userDoc.collection("lectures").document()
        docPath = lectureRef.path
        batch.set(lectureRef, item.toCreateMap(uid))
      }
      batch.update(
        courseRef,
        mapOf(
          "completedTopics" to safeCompleted,
          "totalTopics" to safeTotal,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateLectureWithCourseSync(
    userId: String,
    lecture: CourseLecture,
    newCompletedTopics: Long,
    newTotalTopics: Long,
  ): Result<Unit> {
    var docPath = "users/$userId/lectures/${lecture.id}"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
      require(lecture.id.isNotBlank()) { "Lecture ID must not be blank" }
      require(lecture.courseId.isNotBlank()) { "معرّف المادة مطلوب" }
      require(lecture.title.trim().isNotEmpty()) { "عنوان المحاضرة مطلوب" }

      val safeTotal = newTotalTopics.coerceIn(1L, 200L)
      val safeCompleted = newCompletedTopics.coerceIn(0L, safeTotal)

      val userDoc = db.collection("users").document(uid)
      val lectureRef = userDoc.collection("lectures").document(lecture.id)
      val courseRef = userDoc.collection("courses").document(lecture.courseId)
      docPath = lectureRef.path

      val batch = db.batch()
      batch.update(lectureRef, lecture.toEditMap())
      batch.update(
        courseRef,
        mapOf(
          "completedTopics" to safeCompleted,
          "totalTopics" to safeTotal,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun toggleLectureStudiedWithCourseSync(
    userId: String,
    lectureId: String,
    studied: Boolean,
    courseId: String,
    newCompletedTopics: Long,
    newTotalTopics: Long,
  ): Result<Unit> {
    var docPath = "users/$userId/lectures/$lectureId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
      require(lectureId.isNotBlank()) { "Lecture ID must not be blank" }
      require(courseId.isNotBlank()) { "Course ID must not be blank" }

      val safeTotal = newTotalTopics.coerceIn(1L, 200L)
      val safeCompleted = newCompletedTopics.coerceIn(0L, safeTotal)

      val userDoc = db.collection("users").document(uid)
      val lectureRef = userDoc.collection("lectures").document(lectureId)
      val courseRef = userDoc.collection("courses").document(courseId)
      docPath = lectureRef.path

      val batch = db.batch()
      batch.update(
        lectureRef,
        mapOf(
          "studied" to studied,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.update(
        courseRef,
        mapOf(
          "completedTopics" to safeCompleted,
          "totalTopics" to safeTotal,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun markLecturesStudiedWithCourseSync(
    userId: String,
    courseId: String,
    lectureIdsToMark: List<String>,
    studied: Boolean,
    newCompletedTopics: Long,
    newTotalTopics: Long,
  ): Result<Unit> {
    var docPath = "users/$userId/courses/$courseId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
      require(courseId.isNotBlank()) { "Course ID must not be blank" }

      val safeTotal = newTotalTopics.coerceIn(1L, 200L)
      val safeCompleted = newCompletedTopics.coerceIn(0L, safeTotal)

      val userDoc = db.collection("users").document(uid)
      val courseRef = userDoc.collection("courses").document(courseId)
      val batch = db.batch()

      lectureIdsToMark.take(200).forEach { lectureId ->
        if (lectureId.isNotBlank()) {
          val lectureRef = userDoc.collection("lectures").document(lectureId)
          docPath = lectureRef.path
          batch.update(
            lectureRef,
            mapOf(
              "studied" to studied,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
      }
      batch.update(
        courseRef,
        mapOf(
          "completedTopics" to safeCompleted,
          "totalTopics" to safeTotal,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteLectureWithCourseSync(
    userId: String,
    lectureId: String,
    courseId: String,
    newCompletedTopics: Long,
    newTotalTopics: Long,
  ): Result<Unit> {
    var docPath = "users/$userId/lectures/$lectureId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
      require(lectureId.isNotBlank()) { "Lecture ID must not be blank" }
      require(courseId.isNotBlank()) { "Course ID must not be blank" }

      val safeTotal = newTotalTopics.coerceIn(1L, 200L)
      val safeCompleted = newCompletedTopics.coerceIn(0L, safeTotal)

      val userDoc = db.collection("users").document(uid)
      val lectureRef = userDoc.collection("lectures").document(lectureId)
      val courseRef = userDoc.collection("courses").document(courseId)
      docPath = lectureRef.path

      val batch = db.batch()
      batch.delete(lectureRef)
      batch.update(
        courseRef,
        mapOf(
          "completedTopics" to safeCompleted,
          "totalTopics" to safeTotal,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }
}
