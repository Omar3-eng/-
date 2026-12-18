package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.Exam
import com.example.ui.components.formatExamDateAr
import com.example.ui.components.formatExamDayNumber
import com.example.ui.components.formatExamMonthAr
import com.example.ui.components.formatExamTimeAr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

enum class ExportTheme(val labelAr: String) {
  DARK_LIQUID_GLASS("الزجاج الداكن الفاخر"),
  CLEAN_ACADEMIC_PRINT("الأكاديمي للطباعة"),
}

data class ExamExportOptions(
  val theme: ExportTheme = ExportTheme.DARK_LIQUID_GLASS,
  val upcomingOnly: Boolean = true,
  val includeLocationAndSeat: Boolean = true,
  val includeReadiness: Boolean = true,
  val includeSyllabus: Boolean = true,
  val scheduleTitle: String = "جدول الامتحانات الجامعية",
  val studentName: String = "",
)

private data class ExportPalette(
  val isDark: Boolean,
  val bgStart: Int,
  val bgMid: Int,
  val bgEnd: Int,
  val cardFillTop: Int,
  val cardFillBottom: Int,
  val cardBorder: Int,
  val textPrimary: Int,
  val textMuted: Int,
  val pillBg: Int,
  val trackBg: Int,
  val cyan: Int,
  val violet: Int,
  val emerald: Int,
  val amber: Int,
  val rose: Int,
)

private val DarkPalette = ExportPalette(
  isDark = true,
  bgStart = Color.parseColor("#040816"),
  bgMid = Color.parseColor("#0A1532"),
  bgEnd = Color.parseColor("#070F26"),
  cardFillTop = Color.parseColor("#2AFFFFFF"),
  cardFillBottom = Color.parseColor("#AA0C193A"),
  cardBorder = Color.parseColor("#59FFFFFF"),
  textPrimary = Color.parseColor("#F8FAFC"),
  textMuted = Color.parseColor("#C2D2E8"),
  pillBg = Color.parseColor("#22FFFFFF"),
  trackBg = Color.parseColor("#29FFFFFF"),
  cyan = Color.parseColor("#38BDF8"),
  violet = Color.parseColor("#A78BFA"),
  emerald = Color.parseColor("#34D399"),
  amber = Color.parseColor("#FBBF24"),
  rose = Color.parseColor("#FB7185"),
)

private val LightPrintPalette = ExportPalette(
  isDark = false,
  bgStart = Color.parseColor("#F8FAFC"),
  bgMid = Color.parseColor("#EEF4FF"),
  bgEnd = Color.parseColor("#F1F5F9"),
  cardFillTop = Color.parseColor("#FFFFFF"),
  cardFillBottom = Color.parseColor("#F8FAFC"),
  cardBorder = Color.parseColor("#CBD5E1"),
  textPrimary = Color.parseColor("#0F172A"),
  textMuted = Color.parseColor("#475569"),
  pillBg = Color.parseColor("#E2E8F0"),
  trackBg = Color.parseColor("#E2E8F0"),
  cyan = Color.parseColor("#0284C7"),
  violet = Color.parseColor("#6D28D9"),
  emerald = Color.parseColor("#059669"),
  amber = Color.parseColor("#D97706"),
  rose = Color.parseColor("#E11D48"),
)

object ExamScheduleExporter {

  private fun loadCairoTypeface(context: Context): Typeface {
    return runCatching {
      ResourcesCompat.getFont(context, R.font.cairo)
    }.getOrNull() ?: Typeface.DEFAULT
  }

  fun filterExamsForExport(exams: List<Exam>, upcomingOnly: Boolean): List<Exam> {
    val filtered = if (upcomingOnly) exams.filter { !it.completed } else exams
    return filtered.sortedWith(compareBy<Exam> { it.completed }.thenBy { it.examDateMillis })
  }

  suspend fun renderScheduleBitmap(
    context: Context,
    exams: List<Exam>,
    options: ExamExportOptions,
    nowMillis: Long = System.currentTimeMillis(),
  ): Bitmap = withContext(Dispatchers.Default) {
    val palette = if (options.theme == ExportTheme.DARK_LIQUID_GLASS) DarkPalette else LightPrintPalette
    val typeface = loadCairoTypeface(context)
    val sortedExams = filterExamsForExport(exams, options.upcomingOnly)

    val width = 1200
    val padX = 56f
    val headerHeight = 290f
    val footerHeight = 96f
    val cardGap = 24f

    val cardHeights = sortedExams.map { exam ->
      estimateCardHeight(exam, options, scale = 1f)
    }
    val emptyCardHeight = if (sortedExams.isEmpty()) 260f else 0f
    val totalCardsHeight = if (cardHeights.isEmpty()) {
      emptyCardHeight
    } else {
      cardHeights.sum() + cardGap * (cardHeights.size - 1)
    }

    val totalHeight = (padX + headerHeight + 30f + totalCardsHeight + footerHeight + 24f)
      .toInt()
      .coerceIn(720, 6400)

    val bitmap = Bitmap.createBitmap(width, totalHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    drawBackdrop(canvas, width.toFloat(), totalHeight.toFloat(), palette)

    var cursorY = padX
    drawPosterHeader(
      canvas = canvas,
      left = padX,
      top = cursorY,
      width = width - padX * 2f,
      height = headerHeight,
      exams = sortedExams,
      options = options,
      palette = palette,
      typeface = typeface,
      nowMillis = nowMillis,
      scale = 1f,
    )
    cursorY += headerHeight + 30f

    if (sortedExams.isEmpty()) {
      drawEmptyCard(
        canvas = canvas,
        left = padX,
        top = cursorY,
        width = width - padX * 2f,
        height = emptyCardHeight,
        palette = palette,
        typeface = typeface,
        scale = 1f,
      )
      cursorY += emptyCardHeight
    } else {
      sortedExams.forEachIndexed { idx, exam ->
        val cardH = cardHeights[idx]
        drawExamCard(
          canvas = canvas,
          exam = exam,
          left = padX,
          top = cursorY,
          width = width - padX * 2f,
          height = cardH,
          options = options,
          palette = palette,
          typeface = typeface,
          nowMillis = nowMillis,
          scale = 1f,
        )
        cursorY += cardH + cardGap
      }
    }

    drawPosterFooter(
      canvas = canvas,
      width = width.toFloat(),
      bottomY = totalHeight - 28f,
      pageLabel = "موادي • جدول الامتحانات المنسق",
      palette = palette,
      typeface = typeface,
      scale = 1f,
    )

    bitmap
  }

  suspend fun writePngToStream(
    bitmap: Bitmap,
    outputStream: OutputStream,
  ): Unit = withContext(Dispatchers.IO) {
    bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
    outputStream.flush()
  }

  suspend fun createShareablePngUri(
    context: Context,
    exams: List<Exam>,
    options: ExamExportOptions,
  ): Uri = withContext(Dispatchers.IO) {
    val bitmap = renderScheduleBitmap(context, exams, options)
    try {
      val dir = File(context.cacheDir, "exports").apply { mkdirs() }
      val file = File(dir, "mawadi_exams_schedule.png")
      FileOutputStream(file).use { out ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        out.flush()
      }
      FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    } finally {
      bitmap.recycle()
    }
  }

  suspend fun writePdfToStream(
    context: Context,
    exams: List<Exam>,
    options: ExamExportOptions,
    outputStream: OutputStream,
    nowMillis: Long = System.currentTimeMillis(),
  ): Unit = withContext(Dispatchers.Default) {
    val document = buildPdfDocument(context, exams, options, nowMillis)
    try {
      withContext(Dispatchers.IO) {
        document.writeTo(outputStream)
        outputStream.flush()
      }
    } finally {
      document.close()
    }
  }

  suspend fun createShareablePdfUri(
    context: Context,
    exams: List<Exam>,
    options: ExamExportOptions,
  ): Uri = withContext(Dispatchers.IO) {
    val dir = File(context.cacheDir, "exports").apply { mkdirs() }
    val file = File(dir, "mawadi_exams_schedule.pdf")
    FileOutputStream(file).use { out ->
      writePdfToStream(context, exams, options, out)
    }
    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
  }

  fun launchShareIntent(
    context: Context,
    uri: Uri,
    mimeType: String,
    chooserTitle: String,
  ) {
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = mimeType
      putExtra(Intent.EXTRA_STREAM, uri)
      putExtra(Intent.EXTRA_SUBJECT, "جدول الامتحانات - تطبيق موادي")
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(intent, chooserTitle).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(chooser)
  }

  private fun buildPdfDocument(
    context: Context,
    exams: List<Exam>,
    options: ExamExportOptions,
    nowMillis: Long,
  ): PdfDocument {
    val palette = if (options.theme == ExportTheme.DARK_LIQUID_GLASS) DarkPalette else LightPrintPalette
    val typeface = loadCairoTypeface(context)
    val sortedExams = filterExamsForExport(exams, options.upcomingOnly)

    val pageWidth = 595
    val pageHeight = 842
    val scale = 0.50f
    val padX = 28f
    val contentW = pageWidth - padX * 2f
    val headerH = 148f
    val footerReserved = 42f
    val cardGap = 12f

    // Group exam indices into A4 pages cleanly
    val pages = mutableListOf<List<Int>>()
    if (sortedExams.isEmpty()) {
      pages.add(emptyList())
    } else {
      var currentBatch = mutableListOf<Int>()
      var yUsed = padX + headerH + 16f
      sortedExams.forEachIndexed { idx, exam ->
        val cardH = estimateCardHeight(exam, options, scale)
        if (yUsed + cardH > pageHeight - footerReserved && currentBatch.isNotEmpty()) {
          pages += currentBatch
          currentBatch = mutableListOf()
          yUsed = padX + 16f
        }
        currentBatch += idx
        yUsed += cardH + cardGap
      }
      if (currentBatch.isNotEmpty()) pages += currentBatch
    }

    val pdf = PdfDocument()
    val totalPages = pages.size.coerceAtLeast(1)

    pages.forEachIndexed { pageIndex, indices ->
      val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex + 1).create()
      val page = pdf.startPage(pageInfo)
      val canvas = page.canvas

      drawBackdrop(canvas, pageWidth.toFloat(), pageHeight.toFloat(), palette)

      var y = padX
      if (pageIndex == 0) {
        drawPosterHeader(
          canvas = canvas,
          left = padX,
          top = y,
          width = contentW,
          height = headerH,
          exams = sortedExams,
          options = options,
          palette = palette,
          typeface = typeface,
          nowMillis = nowMillis,
          scale = scale,
        )
        y += headerH + 16f
      } else {
        y += 8f
      }

      if (indices.isEmpty()) {
        drawEmptyCard(
          canvas = canvas,
          left = padX,
          top = y,
          width = contentW,
          height = 130f,
          palette = palette,
          typeface = typeface,
          scale = scale,
        )
      } else {
        indices.forEach { examIdx ->
          val exam = sortedExams[examIdx]
          val cardH = estimateCardHeight(exam, options, scale)
          drawExamCard(
            canvas = canvas,
            exam = exam,
            left = padX,
            top = y,
            width = contentW,
            height = cardH,
            options = options,
            palette = palette,
            typeface = typeface,
            nowMillis = nowMillis,
            scale = scale,
          )
          y += cardH + cardGap
        }
      }

      drawPosterFooter(
        canvas = canvas,
        width = pageWidth.toFloat(),
        bottomY = pageHeight - 16f,
        pageLabel = "موادي • صفحة ${pageIndex + 1} من $totalPages",
        palette = palette,
        typeface = typeface,
        scale = scale,
      )

      pdf.finishPage(page)
    }

    return pdf
  }

  private fun estimateCardHeight(
    exam: Exam,
    options: ExamExportOptions,
    scale: Float,
  ): Float {
    var base = 176f
    if (options.includeLocationAndSeat && (exam.location.isNotBlank() || exam.seatNumber.isNotBlank())) {
      base += 40f
    }
    if (options.includeSyllabus && exam.syllabusTopics.isNotBlank()) {
      base += 44f
    }
    return base * scale
  }

  private fun drawBackdrop(
    canvas: Canvas,
    width: Float,
    height: Float,
    palette: ExportPalette,
  ) {
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader = LinearGradient(
        0f,
        0f,
        width,
        height,
        intArrayOf(palette.bgStart, palette.bgMid, palette.bgEnd),
        floatArrayOf(0f, 0.55f, 1f),
        Shader.TileMode.CLAMP,
      )
    }
    canvas.drawRect(0f, 0f, width, height, bgPaint)

    if (palette.isDark) {
      val orb1R = width * 0.65f
      val orb1Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
          width * 0.18f,
          height * 0.14f,
          orb1R,
          intArrayOf(Color.parseColor("#4438BDF8"), Color.TRANSPARENT),
          floatArrayOf(0f, 1f),
          Shader.TileMode.CLAMP,
        )
      }
      canvas.drawCircle(width * 0.18f, height * 0.14f, orb1R, orb1Paint)

      val orb2R = width * 0.72f
      val orb2Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
          width * 0.88f,
          height * 0.52f,
          orb2R,
          intArrayOf(Color.parseColor("#3CA78BFA"), Color.TRANSPARENT),
          floatArrayOf(0f, 1f),
          Shader.TileMode.CLAMP,
        )
      }
      canvas.drawCircle(width * 0.88f, height * 0.52f, orb2R, orb2Paint)
    }
  }

  private fun drawGlassBox(
    canvas: Canvas,
    rect: RectF,
    radius: Float,
    accentColor: Int,
    palette: ExportPalette,
    scale: Float,
  ) {
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader = LinearGradient(
        rect.left,
        rect.top,
        rect.right,
        rect.bottom,
        if (palette.isDark) {
          intArrayOf(blendAlpha(accentColor, 58), palette.cardFillBottom)
        } else {
          intArrayOf(palette.cardFillTop, palette.cardFillBottom)
        },
        null,
        Shader.TileMode.CLAMP,
      )
    }
    canvas.drawRoundRect(rect, radius, radius, fillPaint)

    if (palette.isDark) {
      val topSheen = RectF(rect.left + 2f, rect.top + 2f, rect.right - 2f, rect.top + rect.height() * 0.34f)
      val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
          topSheen.left,
          topSheen.top,
          topSheen.left,
          topSheen.bottom,
          intArrayOf(Color.parseColor("#36FFFFFF"), Color.TRANSPARENT),
          null,
          Shader.TileMode.CLAMP,
        )
      }
      canvas.drawRoundRect(topSheen, radius, radius, sheenPaint)
    }

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = (1.6f * scale).coerceAtLeast(0.8f)
      color = if (palette.isDark) palette.cardBorder else blendAlpha(accentColor, 90)
    }
    canvas.drawRoundRect(rect, radius, radius, borderPaint)
  }

  private fun drawPosterHeader(
    canvas: Canvas,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    exams: List<Exam>,
    options: ExamExportOptions,
    palette: ExportPalette,
    typeface: Typeface,
    nowMillis: Long,
    scale: Float,
  ) {
    val rect = RectF(left, top, left + width, top + height)
    drawGlassBox(canvas, rect, 32f * scale, palette.cyan, palette, scale)

    val innerPad = 30f * scale
    val rightEdge = rect.right - innerPad
    val textW = (width - innerPad * 2f).toInt().coerceAtLeast(100)

    // Badge
    val badgePaint = makeTextPaint(typeface, 20f * scale, palette.cyan, bold = true)
    drawRtlText(
      canvas = canvas,
      text = "موادي • الجدول الرسمي للامتحانات",
      x = rect.left + innerPad,
      y = rect.top + innerPad,
      width = textW,
      paint = badgePaint,
    )

    // Main title
    val titlePaint = makeTextPaint(typeface, 42f * scale, palette.textPrimary, bold = true)
    drawRtlText(
      canvas = canvas,
      text = options.scheduleTitle.ifBlank { "جدول الامتحانات الجامعية" },
      x = rect.left + innerPad,
      y = rect.top + innerPad + 34f * scale,
      width = textW,
      paint = titlePaint,
    )

    // Student & export date line
    val dateLabel = SimpleDateFormat("d MMMM yyyy", Locale.forLanguageTag("ar")).format(Date(nowMillis))
    val studentLine = buildString {
      if (options.studentName.isNotBlank()) {
        append("الطالب: ${options.studentName.trim()}  •  ")
      }
      append("تاريخ الإصدار: $dateLabel")
    }
    val subPaint = makeTextPaint(typeface, 22f * scale, palette.textMuted, bold = false)
    drawRtlText(
      canvas = canvas,
      text = studentLine,
      x = rect.left + innerPad,
      y = rect.top + innerPad + 94f * scale,
      width = textW,
      paint = subPaint,
    )

    // Summary stats pills row
    val upcomingCount = exams.count { !it.completed }
    val completedCount = exams.count { it.completed }
    val avgReadiness = if (exams.isEmpty()) 0 else exams.map { it.readinessPercent }.average().toInt()
    val statsText = if (options.upcomingOnly) {
      "إجمالي الامتحانات القادمة: $upcomingCount  •  متوسط الجاهزية: $avgReadiness%"
    } else {
      "الكل: ${exams.size}  •  قادمة: $upcomingCount  •  مكتملة: $completedCount"
    }
    val pillH = 48f * scale
    val pillRect = RectF(rect.left + innerPad, rect.bottom - innerPad - pillH, rightEdge, rect.bottom - innerPad)
    val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.pillBg }
    canvas.drawRoundRect(pillRect, 16f * scale, 16f * scale, pillPaint)

    val statsPaint = makeTextPaint(typeface, 21f * scale, palette.textPrimary, bold = true)
    drawRtlText(
      canvas = canvas,
      text = statsText,
      x = pillRect.left + 16f * scale,
      y = pillRect.top + 10f * scale,
      width = (pillRect.width() - 32f * scale).toInt().coerceAtLeast(60),
      paint = statsPaint,
    )
  }

  private fun drawExamCard(
    canvas: Canvas,
    exam: Exam,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    options: ExamExportOptions,
    palette: ExportPalette,
    typeface: Typeface,
    nowMillis: Long,
    scale: Float,
  ) {
    val accent = urgencyArgb(exam, palette, nowMillis)
    val rect = RectF(left, top, left + width, top + height)
    drawGlassBox(canvas, rect, 26f * scale, accent, palette, scale)

    val pad = 24f * scale
    // Accent bar on RTL right edge
    val barW = 7f * scale
    val barRect = RectF(rect.right - pad * 0.5f - barW, rect.top + pad, rect.right - pad * 0.5f, rect.bottom - pad)
    val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
    canvas.drawRoundRect(barRect, barW, barW, barPaint)

    // Date Pill on RTL right side
    val dateBoxW = 112f * scale
    val dateBoxH = 104f * scale
    val dateBoxRight = barRect.left - 14f * scale
    val dateRect = RectF(dateBoxRight - dateBoxW, rect.top + pad, dateBoxRight, rect.top + pad + dateBoxH)
    val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = blendAlpha(accent, if (palette.isDark) 52 else 36) }
    canvas.drawRoundRect(dateRect, 20f * scale, 20f * scale, datePaint)
    val dateBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = (1.2f * scale).coerceAtLeast(0.7f)
      color = blendAlpha(accent, 140)
    }
    canvas.drawRoundRect(dateRect, 20f * scale, 20f * scale, dateBorder)

    val dayPaint = makeTextPaint(typeface, 36f * scale, palette.textPrimary, bold = true, align = Layout.Alignment.ALIGN_CENTER)
    drawStaticText(
      canvas = canvas,
      text = formatExamDayNumber(exam.examDateMillis),
      x = dateRect.left,
      y = dateRect.top + 14f * scale,
      width = dateRect.width().toInt().coerceAtLeast(30),
      paint = dayPaint,
      align = Layout.Alignment.ALIGN_CENTER,
    )
    val monthPaint = makeTextPaint(typeface, 19f * scale, palette.textMuted, bold = true, align = Layout.Alignment.ALIGN_CENTER)
    drawStaticText(
      canvas = canvas,
      text = formatExamMonthAr(exam.examDateMillis),
      x = dateRect.left,
      y = dateRect.top + 60f * scale,
      width = dateRect.width().toInt().coerceAtLeast(30),
      paint = monthPaint,
      align = Layout.Alignment.ALIGN_CENTER,
    )

    // Readiness / Status badge on RTL left side
    val statusW = if (options.includeReadiness) 186f * scale else 0f
    if (options.includeReadiness) {
      val statusLeft = rect.left + pad
      val statusTop = rect.top + pad
      val statusText = when {
        exam.completed && exam.scoreObtained > 0L -> "منجز (${exam.scoreObtained}/${exam.maxScore})"
        exam.completed -> "مكتمل ✓"
        else -> "جاهزية ${exam.readinessPercent}%"
      }
      val statusPaint = makeTextPaint(typeface, 20f * scale, accent, bold = true)
      drawStaticText(
        canvas = canvas,
        text = statusText,
        x = statusLeft,
        y = statusTop + 4f * scale,
        width = statusW.toInt().coerceAtLeast(40),
        paint = statusPaint,
        align = Layout.Alignment.ALIGN_NORMAL,
      )

      if (!exam.completed) {
        val trackRect = RectF(statusLeft, statusTop + 38f * scale, statusLeft + statusW - 10f * scale, statusTop + 49f * scale)
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.trackBg }
        canvas.drawRoundRect(trackRect, 8f * scale, 8f * scale, trackPaint)
        val fillFrac = (exam.readinessPercent / 100f).coerceIn(0.03f, 1f)
        val progRect = RectF(trackRect.left, trackRect.top, trackRect.left + trackRect.width() * fillFrac, trackRect.bottom)
        val progPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        canvas.drawRoundRect(progRect, 8f * scale, 8f * scale, progPaint)
      }
    }

    // Center RTL content area
    val contentLeft = rect.left + pad + (if (options.includeReadiness) statusW + 12f * scale else 0f)
    val contentRight = dateRect.left - 18f * scale
    val contentW = (contentRight - contentLeft).toInt().coerceAtLeast(80)
    var lineY = rect.top + pad

    val courseTag = buildString {
      append(exam.parsedType.labelAr)
      append("  •  ")
      if (exam.courseCode.isNotBlank()) {
        append("${exam.courseCode} - ")
      }
      append(exam.courseName)
    }
    val tagPaint = makeTextPaint(typeface, 20f * scale, accent, bold = true)
    drawRtlText(canvas, courseTag, contentLeft, lineY, contentW, tagPaint, maxLines = 1)
    lineY += 32f * scale

    val titlePaint = makeTextPaint(typeface, 29f * scale, palette.textPrimary, bold = true)
    drawRtlText(canvas, exam.title, contentLeft, lineY, contentW, titlePaint, maxLines = 1)
    lineY += 42f * scale

    val dateTimeText = "${formatExamDateAr(exam.examDateMillis)}  •  ${formatExamTimeAr(exam.examDateMillis)}"
    val dtPaint = makeTextPaint(typeface, 21f * scale, palette.textMuted, bold = false)
    drawRtlText(canvas, dateTimeText, contentLeft, lineY, contentW, dtPaint, maxLines = 1)
    lineY += 34f * scale

    if (options.includeLocationAndSeat && (exam.location.isNotBlank() || exam.seatNumber.isNotBlank())) {
      val locText = buildString {
        if (exam.location.isNotBlank()) append("المكان: ${exam.location}")
        if (exam.location.isNotBlank() && exam.seatNumber.isNotBlank()) append("  •  ")
        if (exam.seatNumber.isNotBlank()) append("المقعد: ${exam.seatNumber}")
      }
      val locPaint = makeTextPaint(typeface, 20f * scale, palette.textPrimary, bold = false)
      drawRtlText(canvas, locText, contentLeft, lineY, contentW, locPaint, maxLines = 1)
      lineY += 34f * scale
    }

    if (options.includeSyllabus && exam.syllabusTopics.isNotBlank()) {
      val sylPaint = makeTextPaint(typeface, 19f * scale, palette.textMuted, bold = false)
      drawRtlText(canvas, "المطلوب: ${exam.syllabusTopics}", contentLeft, lineY, contentW, sylPaint, maxLines = 2)
    }
  }

  private fun drawEmptyCard(
    canvas: Canvas,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    palette: ExportPalette,
    typeface: Typeface,
    scale: Float,
  ) {
    val rect = RectF(left, top, left + width, top + height)
    drawGlassBox(canvas, rect, 28f * scale, palette.cyan, palette, scale)
    val paint = makeTextPaint(typeface, 26f * scale, palette.textMuted, bold = true, align = Layout.Alignment.ALIGN_CENTER)
    drawStaticText(
      canvas = canvas,
      text = "لا توجد امتحانات مطابقة لخيارات التصدير المحددة حالياً.",
      x = rect.left + 24f * scale,
      y = rect.centerY() - 20f * scale,
      width = (rect.width() - 48f * scale).toInt().coerceAtLeast(60),
      paint = paint,
      align = Layout.Alignment.ALIGN_CENTER,
    )
  }

  private fun drawPosterFooter(
    canvas: Canvas,
    width: Float,
    bottomY: Float,
    pageLabel: String,
    palette: ExportPalette,
    typeface: Typeface,
    scale: Float,
  ) {
    val footerPaint = makeTextPaint(typeface, 19f * scale, palette.textMuted, bold = false, align = Layout.Alignment.ALIGN_CENTER)
    drawStaticText(
      canvas = canvas,
      text = pageLabel,
      x = 24f * scale,
      y = bottomY - 26f * scale,
      width = (width - 48f * scale).toInt().coerceAtLeast(80),
      paint = footerPaint,
      align = Layout.Alignment.ALIGN_CENTER,
    )
  }

  private fun urgencyArgb(exam: Exam, palette: ExportPalette, nowMillis: Long): Int {
    if (exam.completed) return palette.emerald
    val diffDays = (exam.examDateMillis - nowMillis) / (1000L * 60L * 60L * 24L)
    return when {
      exam.examDateMillis < nowMillis || diffDays <= 2L -> palette.rose
      diffDays <= 7L -> palette.amber
      else -> palette.cyan
    }
  }

  private fun blendAlpha(rgb: Int, alpha: Int): Int {
    return Color.argb(alpha.coerceIn(0, 255), Color.red(rgb), Color.green(rgb), Color.blue(rgb))
  }

  private fun makeTextPaint(
    typeface: Typeface,
    textSizePx: Float,
    colorInt: Int,
    bold: Boolean,
    align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
  ): TextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
    this.typeface = if (bold) Typeface.create(typeface, Typeface.BOLD) else typeface
    this.textSize = textSizePx
    this.color = colorInt
  }

  private fun drawRtlText(
    canvas: Canvas,
    text: String,
    x: Float,
    y: Float,
    width: Int,
    paint: TextPaint,
    maxLines: Int = 2,
  ) {
    val layout = StaticLayout.Builder
      .obtain(text, 0, text.length, paint, width.coerceAtLeast(20))
      .setAlignment(Layout.Alignment.ALIGN_NORMAL)
      .setTextDirection(TextDirectionHeuristics.RTL)
      .setMaxLines(maxLines)
      .setEllipsize(android.text.TextUtils.TruncateAt.END)
      .build()
    canvas.save()
    canvas.translate(x, y)
    layout.draw(canvas)
    canvas.restore()
  }

  private fun drawStaticText(
    canvas: Canvas,
    text: String,
    x: Float,
    y: Float,
    width: Int,
    paint: TextPaint,
    align: Layout.Alignment,
  ) {
    val layout = StaticLayout.Builder
      .obtain(text, 0, text.length, paint, width.coerceAtLeast(20))
      .setAlignment(align)
      .setTextDirection(TextDirectionHeuristics.ANYRTL_LTR)
      .setMaxLines(2)
      .build()
    canvas.save()
    canvas.translate(x, y)
    layout.draw(canvas)
    canvas.restore()
  }
}
