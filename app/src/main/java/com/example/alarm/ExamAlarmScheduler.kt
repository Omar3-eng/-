package com.example.alarm

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.compose.runtime.Immutable
import com.example.data.model.Exam
import org.json.JSONArray
import org.json.JSONObject

@Immutable
data class ExamAlarmRecord(
  val examId: String,
  val courseName: String,
  val examTitle: String,
  val location: String,
  val examDateMillis: Long,
  val leadMinutes: Long,
  val triggerAtMillis: Long,
)

enum class ExamLeadOption(val minutes: Long, val labelAr: String) {
  MIN_30(30L, "قبل 30 د"),
  HOUR_1(60L, "قبل ساعة"),
  HOUR_3(180L, "قبل 3 ساعات"),
  HOUR_12(720L, "قبل 12 ساعة"),
  DAY_1(1440L, "قبل 24 ساعة");

  companion object {
    fun labelForMinutes(minutes: Long): String =
      entries.firstOrNull { it.minutes == minutes }?.labelAr ?: "قبل $minutes دقيقة"
  }
}

sealed interface ScheduleAlarmResult {
  data class Scheduled(val record: ExamAlarmRecord, val immediateFallback: Boolean) : ScheduleAlarmResult
  data object ExamAlreadyPassed : ScheduleAlarmResult
}

object ExamAlarmScheduler {
  const val CHANNEL_ID = "mawadi_exam_alarms"
  const val ACTION_EXAM_ALARM = "com.example.action.EXAM_ALARM"
  const val EXTRA_EXAM_ID = "extra_exam_id"
  const val EXTRA_COURSE_NAME = "extra_course_name"
  const val EXTRA_EXAM_TITLE = "extra_exam_title"
  const val EXTRA_EXAM_LOCATION = "extra_exam_location"
  const val EXTRA_EXAM_DATE_MILLIS = "extra_exam_date_millis"
  const val EXTRA_LEAD_MINUTES = "extra_lead_minutes"
  const val EXTRA_IS_TEST = "extra_is_test"

  private const val PREFS_NAME = "mawadi_exam_alarms"
  private const val KEY_ALARMS_JSON = "alarms_json"

  fun ensureNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
    if (manager.getNotificationChannel(CHANNEL_ID) != null) return

    val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
      ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    val audioAttrs = AudioAttributes.Builder()
      .setUsage(AudioAttributes.USAGE_ALARM)
      .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
      .build()

    val channel = NotificationChannel(
      CHANNEL_ID,
      "منبه الامتحانات",
      NotificationManager.IMPORTANCE_HIGH,
    ).apply {
      description = "تنبيهات ومنبهات ذكية لمواعيد الامتحانات الجامعية"
      enableLights(true)
      enableVibration(true)
      vibrationPattern = longArrayOf(0L, 450L, 220L, 450L, 220L, 600L)
      setSound(alarmSound, audioAttrs)
    }
    manager.createNotificationChannel(channel)
  }

  fun scheduleExamAlarm(
    context: Context,
    exam: Exam,
    leadMinutes: Long,
    nowMillis: Long = System.currentTimeMillis(),
  ): ScheduleAlarmResult {
    if (exam.completed || exam.examDateMillis <= nowMillis) {
      cancelExamAlarm(context, exam.id)
      return ScheduleAlarmResult.ExamAlreadyPassed
    }

    ensureNotificationChannel(context)

    val safeLead = leadMinutes.coerceIn(1L, 10_080L)
    val desiredTrigger = exam.examDateMillis - safeLead * 60_000L
    val immediateFallback = desiredTrigger <= nowMillis + 5_000L
    val effectiveTrigger = if (immediateFallback) {
      nowMillis + 5_000L
    } else {
      desiredTrigger
    }

    val record = ExamAlarmRecord(
      examId = exam.id,
      courseName = exam.courseName,
      examTitle = exam.title,
      location = exam.location,
      examDateMillis = exam.examDateMillis,
      leadMinutes = safeLead,
      triggerAtMillis = effectiveTrigger,
    )

    val map = loadStoredAlarms(context).toMutableMap()
    map[exam.id] = record
    saveStoredAlarms(context, map)
    dispatchToAlarmManager(context, record, isTest = false)

    return ScheduleAlarmResult.Scheduled(record, immediateFallback)
  }

  fun scheduleAllUpcomingAlarms(
    context: Context,
    exams: List<Exam>,
    leadMinutes: Long,
    nowMillis: Long = System.currentTimeMillis(),
  ): Int {
    var scheduledCount = 0
    exams.filter { !it.completed && it.examDateMillis > nowMillis }.forEach { exam ->
      if (scheduleExamAlarm(context, exam, leadMinutes, nowMillis) is ScheduleAlarmResult.Scheduled) {
        scheduledCount += 1
      }
    }
    return scheduledCount
  }

  fun scheduleTestAlarm(
    context: Context,
    delaySeconds: Long = 3L,
    nowMillis: Long = System.currentTimeMillis(),
  ) {
    ensureNotificationChannel(context)
    val testRecord = ExamAlarmRecord(
      examId = "test_exam_alarm",
      courseName = "تجربة المنبه الذكي",
      examTitle = "منبه امتحان قادم (معاينة صوتية)",
      location = "القاعة الرئيسية",
      examDateMillis = nowMillis + 60L * 60L * 1000L,
      leadMinutes = 60L,
      triggerAtMillis = nowMillis + delaySeconds.coerceIn(1L, 30L) * 1000L,
    )
    dispatchToAlarmManager(context, testRecord, isTest = true)
  }

  fun cancelExamAlarm(context: Context, examId: String) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
    val pending = buildPendingIntent(
      context = context,
      record = ExamAlarmRecord(examId, "", "", "", 0L, 60L, 0L),
      isTest = false,
      flags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
    )
    if (pending != null) {
      alarmManager?.cancel(pending)
      pending.cancel()
    }

    val map = loadStoredAlarms(context).toMutableMap()
    if (map.remove(examId) != null) {
      saveStoredAlarms(context, map)
    }
  }

  fun cancelAllAlarms(context: Context) {
    val map = loadStoredAlarms(context)
    map.keys.toList().forEach { cancelExamAlarm(context, it) }
  }

  fun getScheduledAlarms(context: Context, nowMillis: Long = System.currentTimeMillis()): Map<String, ExamAlarmRecord> {
    val stored = loadStoredAlarms(context)
    val active = stored.filterValues { it.examDateMillis > nowMillis }
    if (active.size != stored.size) {
      saveStoredAlarms(context, active)
    }
    return active
  }

  fun syncWithExams(context: Context, exams: List<Exam>, nowMillis: Long = System.currentTimeMillis()): Map<String, ExamAlarmRecord> {
    val examById = exams.associateBy { it.id }
    val stored = loadStoredAlarms(context).toMutableMap()
    var changed = false
    val iterator = stored.entries.iterator()
    while (iterator.hasNext()) {
      val entry = iterator.next()
      val exam = examById[entry.key]
      if (exam == null || exam.completed || exam.examDateMillis <= nowMillis) {
        cancelPendingOnly(context, entry.key)
        iterator.remove()
        changed = true
      } else if (exam.examDateMillis != entry.value.examDateMillis ||
        exam.title != entry.value.examTitle ||
        exam.courseName != entry.value.courseName
      ) {
        val updatedTrigger = (exam.examDateMillis - entry.value.leadMinutes * 60_000L)
          .coerceAtLeast(nowMillis + 5_000L)
        val updated = entry.value.copy(
          courseName = exam.courseName,
          examTitle = exam.title,
          location = exam.location,
          examDateMillis = exam.examDateMillis,
          triggerAtMillis = updatedTrigger,
        )
        entry.setValue(updated)
        dispatchToAlarmManager(context, updated, isTest = false)
        changed = true
      }
    }
    if (changed) {
      saveStoredAlarms(context, stored)
    }
    return stored
  }

  fun rescheduleAllStoredAlarms(context: Context, nowMillis: Long = System.currentTimeMillis()) {
    ensureNotificationChannel(context)
    val active = getScheduledAlarms(context, nowMillis)
    active.values.forEach { record ->
      if (record.triggerAtMillis > nowMillis) {
        dispatchToAlarmManager(context, record, isTest = false)
      }
    }
  }

  fun markAlarmFired(context: Context, examId: String) {
    val map = loadStoredAlarms(context).toMutableMap()
    if (map.remove(examId) != null) {
      saveStoredAlarms(context, map)
    }
  }

  private fun cancelPendingOnly(context: Context, examId: String) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
    val pending = buildPendingIntent(
      context = context,
      record = ExamAlarmRecord(examId, "", "", "", 0L, 60L, 0L),
      isTest = false,
      flags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
    )
    if (pending != null) {
      alarmManager?.cancel(pending)
      pending.cancel()
    }
  }

  private fun dispatchToAlarmManager(
    context: Context,
    record: ExamAlarmRecord,
    isTest: Boolean,
  ) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val pending = buildPendingIntent(
      context = context,
      record = record,
      isTest = isTest,
      flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    ) ?: return
    alarmManager.setAndAllowWhileIdle(
      AlarmManager.RTC_WAKEUP,
      record.triggerAtMillis,
      pending,
    )
  }

  private fun buildPendingIntent(
    context: Context,
    record: ExamAlarmRecord,
    isTest: Boolean,
    flags: Int,
  ): PendingIntent? {
    val intent = Intent(context, ExamAlarmReceiver::class.java).apply {
      action = ACTION_EXAM_ALARM
      putExtra(EXTRA_EXAM_ID, record.examId)
      putExtra(EXTRA_COURSE_NAME, record.courseName)
      putExtra(EXTRA_EXAM_TITLE, record.examTitle)
      putExtra(EXTRA_EXAM_LOCATION, record.location)
      putExtra(EXTRA_EXAM_DATE_MILLIS, record.examDateMillis)
      putExtra(EXTRA_LEAD_MINUTES, record.leadMinutes)
      putExtra(EXTRA_IS_TEST, isTest)
    }
    val reqCode = requestCodeFor(record.examId, isTest)
    return PendingIntent.getBroadcast(context, reqCode, intent, flags)
  }

  fun requestCodeFor(examId: String, isTest: Boolean = false): Int {
    val raw = if (isTest) "test_${examId}".hashCode() else examId.hashCode()
    return (raw and 0x7FFFFFFF).coerceAtLeast(1)
  }

  private fun loadStoredAlarms(context: Context): Map<String, ExamAlarmRecord> {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val raw = prefs.getString(KEY_ALARMS_JSON, null) ?: return emptyMap()
    return try {
      val array = JSONArray(raw)
      val out = LinkedHashMap<String, ExamAlarmRecord>(array.length())
      for (i in 0 until array.length()) {
        val obj = array.getJSONObject(i)
        val examId = obj.optString("examId")
        if (examId.isNotBlank()) {
          out[examId] = ExamAlarmRecord(
            examId = examId,
            courseName = obj.optString("courseName"),
            examTitle = obj.optString("examTitle"),
            location = obj.optString("location"),
            examDateMillis = obj.optLong("examDateMillis"),
            leadMinutes = obj.optLong("leadMinutes", 60L),
            triggerAtMillis = obj.optLong("triggerAtMillis"),
          )
        }
      }
      out
    } catch (_: Exception) {
      emptyMap()
    }
  }

  private fun saveStoredAlarms(context: Context, map: Map<String, ExamAlarmRecord>) {
    val array = JSONArray()
    map.values.forEach { rec ->
      val obj = JSONObject().apply {
        put("examId", rec.examId)
        put("courseName", rec.courseName)
        put("examTitle", rec.examTitle)
        put("location", rec.location)
        put("examDateMillis", rec.examDateMillis)
        put("leadMinutes", rec.leadMinutes)
        put("triggerAtMillis", rec.triggerAtMillis)
      }
      array.put(obj)
    }
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_ALARMS_JSON, array.toString())
      .apply()
  }
}
