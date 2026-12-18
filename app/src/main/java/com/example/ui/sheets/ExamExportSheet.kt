package com.example.ui.sheets

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Exam
import com.example.export.ExamExportOptions
import com.example.export.ExamScheduleExporter
import com.example.export.ExportTheme
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassPrimaryButton
import com.example.ui.theme.DeepSapphire
import com.example.ui.theme.GlassBorderHighlight
import com.example.ui.theme.GlassBorderMid
import com.example.ui.theme.GlassSheetScrim
import com.example.ui.theme.GlassWhiteHigh
import com.example.ui.theme.GlassWhiteMuted
import com.example.ui.theme.GlassWhiteSubtle
import com.example.ui.theme.LiquidCyan
import com.example.ui.theme.LiquidEmerald
import com.example.ui.theme.LiquidViolet
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamExportSheet(
  exams: List<Exam>,
  studentName: String,
  onDismiss: () -> Unit,
  onMessage: (String) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var options by remember(studentName) {
    mutableStateOf(
      ExamExportOptions(
        theme = ExportTheme.DARK_LIQUID_GLASS,
        upcomingOnly = exams.any { !it.completed },
        includeLocationAndSeat = true,
        includeReadiness = true,
        includeSyllabus = true,
        scheduleTitle = "جدول الامتحانات الجامعية",
        studentName = studentName,
      )
    )
  }

  var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
  var isRenderingPreview by remember { mutableStateOf(true) }
  var isExporting by remember { mutableStateOf(false) }

  val filteredCount = remember(exams, options.upcomingOnly) {
    ExamScheduleExporter.filterExamsForExport(exams, options.upcomingOnly).size
  }

  LaunchedEffect(exams, options) {
    isRenderingPreview = true
    previewBitmap = ExamScheduleExporter.renderScheduleBitmap(
      context = context,
      exams = exams,
      options = options,
    )
    isRenderingPreview = false
  }

  val savePngLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("image/png"),
  ) { uri ->
    if (uri == null) return@rememberLauncherForActivityResult
    scope.launch {
      isExporting = true
      runCatching {
        val rendered = ExamScheduleExporter.renderScheduleBitmap(context, exams, options)
        try {
          context.contentResolver.openOutputStream(uri)?.use { out ->
            ExamScheduleExporter.writePngToStream(rendered, out)
          } ?: error("تعذّر فتح مسار الحفظ")
        } finally {
          rendered.recycle()
        }
      }.onSuccess {
        onMessage("تم حفظ صورة جدول الامتحانات بنجاح")
      }.onFailure { err ->
        onMessage(err.localizedMessage ?: "تعذّر حفظ الصورة")
      }
      isExporting = false
    }
  }

  val savePdfLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/pdf"),
  ) { uri ->
    if (uri == null) return@rememberLauncherForActivityResult
    scope.launch {
      isExporting = true
      runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
          ExamScheduleExporter.writePdfToStream(context, exams, options, out)
        } ?: error("تعذّر فتح مسار الحفظ")
      }.onSuccess {
        onMessage("تم حفظ ملف PDF لجدول الامتحانات بنجاح")
      }.onFailure { err ->
        onMessage(err.localizedMessage ?: "تعذّر حفظ ملف PDF")
      }
      isExporting = false
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = DeepSapphire,
    contentColor = GlassWhiteHigh,
    scrimColor = GlassSheetScrim,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 600.dp)
        .align(Alignment.CenterHorizontally)
        .navigationBarsPadding()
        .imePadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.AutoAwesome,
              contentDescription = null,
              tint = LiquidCyan,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "تصدير جدول الامتحانات",
              style = MaterialTheme.typography.headlineSmall,
              color = GlassWhiteHigh,
            )
          }
          Text(
            text = "معاينة حيّة بصيغة صورة فائقة الدقة أو ملف PDF للطباعة ($filteredCount امتحان)",
            style = MaterialTheme.typography.bodySmall,
            color = GlassWhiteMuted,
          )
        }
      }

      // Live Preview Card
      LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        tintColor = if (options.theme == ExportTheme.DARK_LIQUID_GLASS) LiquidCyan else LiquidViolet,
        accentIntensity = 0.14f,
        contentPadding = PaddingValues(10.dp),
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 190.dp, max = 320.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, GlassBorderHighlight.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .background(Color.Black.copy(alpha = 0.25f)),
          contentAlignment = Alignment.Center,
        ) {
          val bmp = previewBitmap
          if (bmp != null) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            ) {
              Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "معاينة جدول الامتحانات المنسق",
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }
          if (isRenderingPreview) {
            Box(
              modifier = Modifier
                .matchParentSize()
                .background(DeepSapphire.copy(alpha = 0.55f)),
              contentAlignment = Alignment.Center,
            ) {
              CircularProgressIndicator(color = LiquidCyan)
            }
          }
        }
      }

      // Editable poster title
      OutlinedTextField(
        value = options.scheduleTitle,
        onValueChange = { if (it.length <= 80) options = options.copy(scheduleTitle = it) },
        label = { Text("عنوان الجدول المصدّر", color = GlassWhiteMuted) },
        placeholder = { Text("جدول الامتحانات الجامعية", color = GlassWhiteSubtle) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().testTag("export_title_input"),
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = LiquidCyan,
          unfocusedBorderColor = GlassBorderMid,
          focusedContainerColor = Color.White.copy(alpha = 0.06f),
          unfocusedContainerColor = Color.White.copy(alpha = 0.04f),
          focusedTextColor = GlassWhiteHigh,
          unfocusedTextColor = GlassWhiteHigh,
          cursorColor = LiquidCyan,
        ),
      )

      // Design Theme Selector
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "نمط التصميم",
          style = MaterialTheme.typography.titleSmall,
          color = GlassWhiteMuted,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ExportTheme.entries.forEach { theme ->
            val accent = if (theme == ExportTheme.DARK_LIQUID_GLASS) LiquidCyan else LiquidViolet
            LiquidGlassChip(
              text = theme.labelAr,
              selected = options.theme == theme,
              accentColor = accent,
              onClick = { options = options.copy(theme = theme) },
              modifier = Modifier.weight(1f).testTag("export_theme_${theme.name.lowercase()}"),
            )
          }
        }
      }

      // Scope & Detail Options
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "خيارات المحتوى والتفاصيل",
          style = MaterialTheme.typography.titleSmall,
          color = GlassWhiteMuted,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          LiquidGlassChip(
            text = "القادمة فقط",
            selected = options.upcomingOnly,
            accentColor = LiquidEmerald,
            onClick = { options = options.copy(upcomingOnly = true) },
            modifier = Modifier.weight(1f).testTag("export_scope_upcoming"),
          )
          LiquidGlassChip(
            text = "جميع الامتحانات",
            selected = !options.upcomingOnly,
            accentColor = LiquidEmerald,
            onClick = { options = options.copy(upcomingOnly = false) },
            modifier = Modifier.weight(1f).testTag("export_scope_all"),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          LiquidGlassChip(
            text = "القاعة والمقعد",
            selected = options.includeLocationAndSeat,
            accentColor = LiquidCyan,
            icon = Icons.Rounded.LocationOn,
            onClick = { options = options.copy(includeLocationAndSeat = !options.includeLocationAndSeat) },
          )
          LiquidGlassChip(
            text = "نسبة الجاهزية",
            selected = options.includeReadiness,
            accentColor = LiquidViolet,
            icon = Icons.Rounded.Speed,
            onClick = { options = options.copy(includeReadiness = !options.includeReadiness) },
          )
          LiquidGlassChip(
            text = "المنهج المطلوب",
            selected = options.includeSyllabus,
            accentColor = LiquidEmerald,
            icon = Icons.AutoMirrored.Rounded.MenuBook,
            onClick = { options = options.copy(includeSyllabus = !options.includeSyllabus) },
          )
        }
      }

      // Primary Share Buttons
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        LiquidGlassPrimaryButton(
          text = if (isExporting) "جارٍ التجهيز..." else "مشاركة صورة",
          icon = Icons.Rounded.Share,
          accentColor = LiquidCyan,
          enabled = !isExporting,
          onClick = {
            scope.launch {
              isExporting = true
              runCatching {
                val uri = ExamScheduleExporter.createShareablePngUri(context, exams, options)
                ExamScheduleExporter.launchShareIntent(
                  context = context,
                  uri = uri,
                  mimeType = "image/png",
                  chooserTitle = "مشاركة جدول الامتحانات كصورة",
                )
              }.onFailure { err ->
                onMessage(err.localizedMessage ?: "تعذّر مشاركة الصورة")
              }
              isExporting = false
            }
          },
          modifier = Modifier.weight(1f).testTag("export_share_png_button"),
        )

        LiquidGlassPrimaryButton(
          text = if (isExporting) "جارٍ التجهيز..." else "مشاركة PDF",
          icon = Icons.Rounded.PictureAsPdf,
          accentColor = LiquidViolet,
          enabled = !isExporting,
          onClick = {
            scope.launch {
              isExporting = true
              runCatching {
                val uri = ExamScheduleExporter.createShareablePdfUri(context, exams, options)
                ExamScheduleExporter.launchShareIntent(
                  context = context,
                  uri = uri,
                  mimeType = "application/pdf",
                  chooserTitle = "مشاركة جدول الامتحانات بصيغة PDF",
                )
              }.onFailure { err ->
                onMessage(err.localizedMessage ?: "تعذّر مشاركة ملف PDF")
              }
              isExporting = false
            }
          },
          modifier = Modifier.weight(1f).testTag("export_share_pdf_button"),
        )
      }

      // Secondary Save-to-Device Buttons (SAF)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = { savePngLauncher.launch("جدول_الامتحانات.png") },
          enabled = !isExporting,
          modifier = Modifier.weight(1f).height(48.dp).testTag("export_save_png_button"),
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, LiquidCyan.copy(alpha = 0.6f)),
        ) {
          Icon(Icons.Rounded.Image, contentDescription = null, tint = LiquidCyan, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "حفظ PNG",
            color = GlassWhiteHigh,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        OutlinedButton(
          onClick = { savePdfLauncher.launch("جدول_الامتحانات.pdf") },
          enabled = !isExporting,
          modifier = Modifier.weight(1f).height(48.dp).testTag("export_save_pdf_button"),
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, LiquidEmerald.copy(alpha = 0.6f)),
        ) {
          Icon(Icons.Rounded.Download, contentDescription = null, tint = LiquidEmerald, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "حفظ PDF",
            color = GlassWhiteHigh,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
    }
  }
}
