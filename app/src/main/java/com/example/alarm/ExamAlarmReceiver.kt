package com.example.alarm

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.ui.components.formatExamTimeAr

class ExamAlarmReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val action = intent.action ?: return
    when (action) {
      Intent.ACTION_BOOT_COMPLETED,
      Intent.ACTION_MY_PACKAGE_REPLACED -> {
        ExamAlarmScheduler.rescheduleAllStoredAlarms(context)
      }
      ExamAlarmScheduler.ACTION_EXAM_ALARM -> {
        val examId = intent.getStringExtra(ExamAlarmScheduler.EXTRA_EXAM_ID).orEmpty()
        val courseName = intent.getStringExtra(ExamAlarmScheduler.EXTRA_COURSE_NAME).orEmpty()
        val examTitle = intent.getStringExtra(ExamAlarmScheduler.EXTRA_EXAM_TITLE).orEmpty()
        val location = intent.getStringExtra(ExamAlarmScheduler.EXTRA_EXAM_LOCATION).orEmpty()
        val examDateMillis = intent.getLongExtra(ExamAlarmScheduler.EXTRA_EXAM_DATE_MILLIS, 0L)
        val leadMinutes = intent.getLongExtra(ExamAlarmScheduler.EXTRA_LEAD_MINUTES, 60L)
        val isTest = intent.getBooleanExtra(ExamAlarmScheduler.EXTRA_IS_TEST, false)

        if (!isTest && examId.isNotBlank()) {
          ExamAlarmScheduler.markAlarmFired(context, examId)
        }
        showAlarmNotification(
          context = context,
          examId = examId,
          courseName = courseName,
          examTitle = examTitle,
          location = location,
          examDateMillis = examDateMillis,
          leadMinutes = leadMinutes,
          isTest = isTest,
        )
      }
    }
  }

  private fun showAlarmNotification(
    context: Context,
    examId: String,
    courseName: String,
    examTitle: String,
    location: String,
    examDateMillis: Long,
    leadMinutes: Long,
    isTest: Boolean,
  ) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) return
    }

    ExamAlarmScheduler.ensureNotificationChannel(context)

    val launchIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val contentIntent = PendingIntent.getActivity(
      context,
      ExamAlarmScheduler.requestCodeFor(examId.ifBlank { "default" }, isTest),
      launchIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val titleText = if (isTest) {
      "منبه الامتحانات • معاينة تجريبية"
    } else {
      "منبه الامتحان: ${courseName.ifBlank { examTitle }}"
    }

    val leadLabel = ExamLeadOption.labelForMinutes(leadMinutes)
    val timeLabel = if (examDateMillis > 0L) formatExamTimeAr(examDateMillis) else ""
    val bodyText = buildString {
      if (examTitle.isNotBlank()) append(examTitle)
      if (!isTest) {
        if (isNotEmpty()) append(" • ")
        append(leadLabel)
      }
      if (timeLabel.isNotBlank()) {
        if (isNotEmpty()) append(" • ")
        append("الساعة $timeLabel")
      }
      if (location.isNotBlank()) {
        if (isNotEmpty()) append("\n")
        append("القاعة: $location")
      }
    }.ifBlank { "اقترب موعد امتحانك، استعد وراجع أهم النقاط!" }

    val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
      ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

    val notification = NotificationCompat.Builder(context, ExamAlarmScheduler.CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle(titleText)
      .setContentText(bodyText)
      .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
      .setCategory(NotificationCompat.CATEGORY_ALARM)
      .setPriority(NotificationCompat.PRIORITY_MAX)
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .setSound(alarmSound)
      .setVibrate(longArrayOf(0L, 450L, 220L, 450L, 220L, 600L))
      .setAutoCancel(true)
      .setContentIntent(contentIntent)
      .build()

    NotificationManagerCompat.from(context).notify(
      ExamAlarmScheduler.requestCodeFor(examId.ifBlank { "alarm" }, isTest),
      notification,
    )
  }
}
