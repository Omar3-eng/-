package com.example.ui.components

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class CountdownParts(
  val days: Long,
  val hours: Long,
  val minutes: Long,
  val seconds: Long,
  val isPast: Boolean,
)

fun computeCountdown(examDateMillis: Long, nowMillis: Long): CountdownParts {
  val diff = examDateMillis - nowMillis
  if (diff <= 0L) {
    return CountdownParts(days = 0L, hours = 0L, minutes = 0L, seconds = 0L, isPast = true)
  }
  val totalSeconds = diff / 1000L
  val days = totalSeconds / (60L * 60L * 24L)
  val hours = (totalSeconds % (60L * 60L * 24L)) / (60L * 60L)
  val minutes = (totalSeconds % (60L * 60L)) / 60L
  val seconds = totalSeconds % 60L
  return CountdownParts(days = days, hours = hours, minutes = minutes, seconds = seconds, isPast = false)
}

fun formatShortCountdownAr(examDateMillis: Long, completed: Boolean, nowMillis: Long): String {
  if (completed) return "مكتمل"
  val parts = computeCountdown(examDateMillis, nowMillis)
  if (parts.isPast) return "حان الموعد"
  return when {
    parts.days > 0L -> "متبقي ${parts.days} يوم و ${parts.hours} س"
    parts.hours > 0L -> "متبقي ${parts.hours} ساعة و ${parts.minutes} د"
    parts.minutes > 0L -> "متبقي ${parts.minutes} دقيقة"
    else -> "متبقي ${parts.seconds} ثانية"
  }
}

fun formatExamDateAr(millis: Long): String {
  if (millis <= 0L) return "غير محدد"
  val formatter = SimpleDateFormat("EEEE، d MMMM yyyy", Locale.forLanguageTag("ar"))
  return formatter.format(Date(millis))
}

fun formatExamTimeAr(millis: Long): String {
  if (millis <= 0L) return "--:--"
  val formatter = SimpleDateFormat("h:mm a", Locale.forLanguageTag("ar"))
  return formatter.format(Date(millis))
}

fun formatExamDayNumber(millis: Long): String {
  if (millis <= 0L) return "--"
  val formatter = SimpleDateFormat("d", Locale.ENGLISH)
  return formatter.format(Date(millis))
}

fun formatExamMonthAr(millis: Long): String {
  if (millis <= 0L) return "-"
  val formatter = SimpleDateFormat("MMM", Locale.forLanguageTag("ar"))
  return formatter.format(Date(millis))
}

fun greetingArForHour(hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): String =
  when (hourOfDay) {
    in 5..11 -> "صباح الإنجاز"
    in 12..16 -> "طاب يومك الدراسي"
    else -> "مساء التركيز"
  }
