package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AcademicInsights
import com.example.data.CourseStudyAudit
import com.example.data.StudyAlertSeverity
import com.example.data.model.Course
import com.example.data.model.Exam
import com.example.ui.theme.CourseTint
import com.example.ui.theme.GlassBorderHighlight
import com.example.ui.theme.GlassWhiteHigh
import com.example.ui.theme.GlassWhiteMuted
import com.example.ui.theme.LiquidAmber
import com.example.ui.theme.LiquidCyan
import com.example.ui.theme.LiquidEmerald
import com.example.ui.theme.LiquidRose
import com.example.ui.theme.LiquidViolet
import java.util.Locale

/**
 * Interactive Liquid Glass Bar Chart displaying each course's lecture completion %
 * and GPA weight, with tap-to-inspect glass bars.
 */
@Composable
fun InteractiveCourseGlassBarChart(
  courses: List<Course>,
  gradeOverrides: Map<String, String>,
  modifier: Modifier = Modifier,
) {
  if (courses.isEmpty()) return

  var selectedIdx by remember(courses.size) { mutableIntStateOf(0) }
  val safeIdx = selectedIdx.coerceIn(0, courses.lastIndex)
  val selectedCourse = courses[safeIdx]
  val selectedGrade = gradeOverrides[selectedCourse.id] ?: selectedCourse.targetGrade.ifBlank { "A" }
  val selectedPts = AcademicInsights.gradeToGpa4(selectedGrade) ?: 0.0

  val animProgress by animateFloatAsState(
    targetValue = 1f,
    animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
    label = "bar_chart_enter",
  )

  LiquidGlassCard(
    modifier = modifier.fillMaxWidth().testTag("analytics_bar_chart_card"),
    cornerRadius = 28.dp,
    tintColor = LiquidCyan,
    accentIntensity = 0.14f,
    contentPadding = PaddingValues(18.dp),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "نسبة إنجاز المحاضرات بالمواد",
          style = MaterialTheme.typography.titleMedium,
          color = GlassWhiteHigh,
        )
        Text(
          text = "اضغط على عمود للتفاصيل",
          style = MaterialTheme.typography.labelSmall,
          color = GlassWhiteMuted,
        )
      }

      Canvas(
        modifier = Modifier
          .fillMaxWidth()
          .height(176.dp)
          .pointerInput(courses.size) {
            detectTapGestures { offset ->
              val slotW = size.width.toFloat() / courses.size.coerceAtLeast(1)
              val tapped = (offset.x / slotW).toInt().coerceIn(0, courses.lastIndex)
              selectedIdx = tapped
            }
          },
      ) {
        val w = size.width
        val h = size.height
        val gridLines = 4
        for (i in 0..gridLines) {
          val y = h - (h * (i.toFloat() / gridLines))
          drawLine(
            color = Color.White.copy(alpha = if (i == 0) 0.22f else 0.09f),
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = 1.dp.toPx(),
          )
        }

        val count = courses.size.coerceAtLeast(1)
        val slotW = w / count
        val barW = (slotW * 0.56f).coerceIn(18.dp.toPx(), 48.dp.toPx())
        val corner = CornerRadius(12.dp.toPx(), 12.dp.toPx())

        courses.forEachIndexed { idx, course ->
          val tint = CourseTint.fromKey(course.colorKey).primary
          val isSelected = idx == safeIdx
          val frac = (course.progressFraction * animProgress).coerceIn(0.06f, 1f)
          val barH = (h - 12.dp.toPx()) * frac
          val left = idx * slotW + (slotW - barW) * 0.5f
          val top = h - barH

          // Background glass track
          drawRoundRect(
            color = Color.White.copy(alpha = 0.07f),
            topLeft = Offset(left, 6.dp.toPx()),
            size = Size(barW, h - 6.dp.toPx()),
            cornerRadius = corner,
          )

          // Highlight glow halo for selected bar
          if (isSelected) {
            drawRoundRect(
              color = tint.copy(alpha = 0.24f),
              topLeft = Offset(left - 4.dp.toPx(), top - 4.dp.toPx()),
              size = Size(barW + 8.dp.toPx(), barH + 4.dp.toPx()),
              cornerRadius = corner,
            )
          }

          // Glass body gradient
          drawRoundRect(
            brush = Brush.verticalGradient(
              colors = listOf(
                Color.White.copy(alpha = if (isSelected) 0.92f else 0.55f),
                tint.copy(alpha = if (isSelected) 0.95f else 0.72f),
                tint.copy(alpha = if (isSelected) 0.40f else 0.22f),
              ),
              startY = top,
              endY = h,
            ),
            topLeft = Offset(left, top),
            size = Size(barW, barH),
            cornerRadius = corner,
          )

          // Specular rim border
          drawRoundRect(
            color = if (isSelected) Color.White.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.30f),
            topLeft = Offset(left, top),
            size = Size(barW, barH),
            cornerRadius = corner,
            style = Stroke(width = if (isSelected) 1.6.dp.toPx() else 1.dp.toPx()),
          )
        }
      }

      // Interactive course labels row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        courses.forEachIndexed { idx, course ->
          val isSelected = idx == safeIdx
          val tint = CourseTint.fromKey(course.colorKey).primary
          Text(
            text = course.code.ifBlank { course.name },
            style = MaterialTheme.typography.labelSmall.copy(
              fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            ),
            color = if (isSelected) tint else GlassWhiteMuted,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
              .weight(1f)
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(8.dp))
              .clickable { selectedIdx = idx }
              .padding(vertical = 4.dp, horizontal = 2.dp),
          )
        }
      }

      // Selected Bar Inspector Pill
      val tint = CourseTint.fromKey(selectedCourse.colorKey).primary
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(tint.copy(alpha = 0.16f))
          .border(1.dp, tint.copy(alpha = 0.50f), RoundedCornerShape(16.dp))
          .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = selectedCourse.name,
            style = MaterialTheme.typography.titleSmall,
            color = GlassWhiteHigh,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "المحاضرات: ${selectedCourse.completedTopics}/${selectedCourse.totalTopics} (${selectedCourse.progressPercent}%) • ${selectedCourse.creditHours} ساعات",
            style = MaterialTheme.typography.bodySmall,
            color = GlassWhiteMuted,
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = selectedGrade,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = tint,
          )
          Text(
            text = "${String.format(Locale.US, "%.1f", selectedPts)} نقطة",
            style = MaterialTheme.typography.labelSmall,
            color = GlassWhiteMuted,
          )
        }
      }
    }
  }
}

/**
 * Interactive Cubic Bezier Trajectory Curve Chart showing GPA progression or Exam Readiness trend.
 */
@Composable
fun InteractiveTrajectoryAreaChart(
  priorGpa: Double,
  semesterGpa: Double,
  cumulativeGpa: Double,
  exams: List<Exam>,
  modifier: Modifier = Modifier,
) {
  data class TrajectoryNode(val label: String, val value: Float, val detail: String, val color: Color)

  val upcomingExams = remember(exams) {
    exams.filter { !it.completed }.sortedBy { it.examDateMillis }.take(5)
  }

  val nodes = remember(priorGpa, semesterGpa, cumulativeGpa, upcomingExams) {
    if (upcomingExams.size >= 2) {
      upcomingExams.map { ex ->
        TrajectoryNode(
          label = ex.courseCode.ifBlank { ex.courseName.take(8) },
          value = (ex.readinessPercent / 100f).coerceIn(0f, 1f),
          detail = "${ex.title}: جاهزية ${ex.readinessPercent}%",
          color = LiquidViolet,
        )
      }
    } else {
      val list = mutableListOf<TrajectoryNode>()
      if (priorGpa > 0.0) {
        list += TrajectoryNode(
          label = "السابق",
          value = (priorGpa / 4.0).toFloat().coerceIn(0f, 1f),
          detail = "المعدل التراكمي السابق: ${String.format(Locale.US, "%.2f", priorGpa)} / 4.00",
          color = LiquidCyan,
        )
      }
      list += TrajectoryNode(
        label = "الفصلي",
        value = (semesterGpa / 4.0).toFloat().coerceIn(0f, 1f),
        detail = "معدل الفصل المتوقع: ${String.format(Locale.US, "%.2f", semesterGpa)} / 4.00",
        color = LiquidViolet,
      )
      list += TrajectoryNode(
        label = "التراكمي",
        value = (cumulativeGpa / 4.0).toFloat().coerceIn(0f, 1f),
        detail = "التراكمي النهائي المتوقع: ${String.format(Locale.US, "%.2f", cumulativeGpa)} / 4.00",
        color = LiquidEmerald,
      )
      list += TrajectoryNode(
        label = "الهدف الأعلى",
        value = ((cumulativeGpa + 0.25).coerceAtMost(4.0) / 4.0).toFloat(),
        detail = "مسار التفوق الممكن: ${String.format(Locale.US, "%.2f", (cumulativeGpa + 0.25).coerceAtMost(4.0))}",
        color = LiquidAmber,
      )
      list
    }
  }

  var selectedIdx by remember(nodes.size) { mutableIntStateOf(nodes.lastIndex.coerceAtLeast(0)) }
  val safeIdx = selectedIdx.coerceIn(0, nodes.lastIndex.coerceAtLeast(0))
  val activeNode = nodes.getOrNull(safeIdx)
  val chartTitle = if (upcomingExams.size >= 2) "منحنى الجاهزية للامتحانات القادمة" else "منحنى توقع المعدل التراكمي"

  LiquidGlassCard(
    modifier = modifier.fillMaxWidth().testTag("analytics_trajectory_chart_card"),
    cornerRadius = 28.dp,
    tintColor = LiquidViolet,
    accentIntensity = 0.14f,
    contentPadding = PaddingValues(18.dp),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = chartTitle,
          style = MaterialTheme.typography.titleMedium,
          color = GlassWhiteHigh,
        )
        Text(
          text = "اضغط على نقطة",
          style = MaterialTheme.typography.labelSmall,
          color = GlassWhiteMuted,
        )
      }

      if (nodes.size >= 2) {
        Canvas(
          modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .pointerInput(nodes.size) {
              detectTapGestures { offset ->
                val stepW = size.width.toFloat() / (nodes.size - 1).coerceAtLeast(1)
                val idx = ((offset.x / stepW) + 0.5f).toInt().coerceIn(0, nodes.lastIndex)
                selectedIdx = idx
              }
            },
        ) {
          val padX = 18.dp.toPx()
          val padY = 16.dp.toPx()
          val plotW = (size.width - padX * 2f).coerceAtLeast(1f)
          val plotH = (size.height - padY * 2f).coerceAtLeast(1f)

          val pts = nodes.mapIndexed { i, n ->
            val x = padX + plotW * (i.toFloat() / (nodes.size - 1).coerceAtLeast(1))
            val y = padY + plotH * (1f - n.value.coerceIn(0.05f, 1f))
            Offset(x, y)
          }

          val linePath = Path().apply {
            moveTo(pts.first().x, pts.first().y)
            for (i in 0 until pts.lastIndex) {
              val p0 = pts[i]
              val p1 = pts[i + 1]
              val midX = (p0.x + p1.x) * 0.5f
              cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
            }
          }

          val fillPath = Path().apply {
            addPath(linePath)
            lineTo(pts.last().x, size.height)
            lineTo(pts.first().x, size.height)
            close()
          }

          drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
              colors = listOf(
                LiquidViolet.copy(alpha = 0.36f),
                LiquidCyan.copy(alpha = 0.12f),
                Color.Transparent,
              ),
            ),
          )

          drawPath(
            path = linePath,
            brush = Brush.horizontalGradient(
              colors = listOf(LiquidCyan, LiquidViolet, LiquidEmerald),
            ),
            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
          )

          pts.forEachIndexed { idx, p ->
            val isSelected = idx == safeIdx
            val c = nodes[idx].color
            if (isSelected) {
              drawCircle(
                color = c.copy(alpha = 0.30f),
                radius = 15.dp.toPx(),
                center = p,
              )
            }
            drawCircle(
              color = Color.White,
              radius = if (isSelected) 7.dp.toPx() else 5.dp.toPx(),
              center = p,
            )
            drawCircle(
              color = c,
              radius = if (isSelected) 4.5.dp.toPx() else 3.dp.toPx(),
              center = p,
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          nodes.forEachIndexed { idx, node ->
            val isSelected = idx == safeIdx
            Text(
              text = node.label,
              style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
              ),
              color = if (isSelected) node.color else GlassWhiteMuted,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { selectedIdx = idx }
                .padding(horizontal = 6.dp, vertical = 4.dp),
            )
          }
        }

        activeNode?.let { node ->
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .background(node.color.copy(alpha = 0.16f))
              .border(1.dp, node.color.copy(alpha = 0.50f), RoundedCornerShape(14.dp))
              .padding(horizontal = 12.dp, vertical = 8.dp),
          ) {
            Text(
              text = node.detail,
              style = MaterialTheme.typography.labelLarge,
              color = GlassWhiteHigh,
            )
          }
        }
      }
    }
  }
}

/**
 * Interactive Liquid Glass Donut Chart for Lecture & Study Completion Status.
 */
@Composable
fun InteractiveStudyDonutChart(
  audits: List<CourseStudyAudit>,
  modifier: Modifier = Modifier,
) {
  if (audits.isEmpty()) return

  data class DonutSlice(
    val title: String,
    val count: Int,
    val color: Color,
  )

  val slices = remember(audits) {
    listOf(
      DonutSlice("مكتملة المذاكرة", audits.count { it.severity == StudyAlertSeverity.COMPLETED }, LiquidEmerald),
      DonutSlice("قيد المذاكرة", audits.count { it.severity == StudyAlertSeverity.WARNING }, LiquidAmber),
      DonutSlice("تحتاج تنبيه عاجل", audits.count { it.severity == StudyAlertSeverity.CRITICAL }, LiquidRose),
    ).filter { it.count > 0 }
  }

  var selectedIdx by remember(slices.size) { mutableIntStateOf(0) }
  val safeIdx = selectedIdx.coerceIn(0, slices.lastIndex.coerceAtLeast(0))
  val total = audits.size.coerceAtLeast(1)
  val selectedSlice = slices.getOrNull(safeIdx)

  LiquidGlassCard(
    modifier = modifier.fillMaxWidth().testTag("analytics_donut_chart_card"),
    cornerRadius = 28.dp,
    tintColor = LiquidEmerald,
    accentIntensity = 0.13f,
    contentPadding = PaddingValues(18.dp),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Text(
        text = "توزيع جاهزية وإنهاء مذاكرة المواد",
        style = MaterialTheme.typography.titleMedium,
        color = GlassWhiteHigh,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Box(
          modifier = Modifier.size(126.dp),
          contentAlignment = Alignment.Center,
        ) {
          Canvas(modifier = Modifier.size(126.dp)) {
            val strokePx = 16.dp.toPx()
            drawArc(
              color = Color.White.copy(alpha = 0.08f),
              startAngle = 0f,
              sweepAngle = 360f,
              useCenter = false,
              style = Stroke(width = strokePx),
            )
            var startAngle = -90f
            slices.forEachIndexed { idx, slice ->
              val sweep = (slice.count.toFloat() / total.toFloat()) * 360f
              val isSelected = idx == safeIdx
              drawArc(
                color = slice.color,
                startAngle = startAngle + 2f,
                sweepAngle = (sweep - 4f).coerceAtLeast(2f),
                useCenter = false,
                style = Stroke(
                  width = if (isSelected) strokePx + 5.dp.toPx() else strokePx,
                  cap = StrokeCap.Round,
                ),
              )
              startAngle += sweep
            }
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = "${selectedSlice?.count ?: 0} / $total",
              style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
              color = GlassWhiteHigh,
            )
            Text(
              text = "مادة",
              style = MaterialTheme.typography.labelSmall,
              color = GlassWhiteMuted,
            )
          }
        }

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          slices.forEachIndexed { idx, slice ->
            val isSelected = idx == safeIdx
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(14.dp))
                .background(if (isSelected) slice.color.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.05f))
                .border(
                  1.dp,
                  if (isSelected) slice.color.copy(alpha = 0.7f) else GlassBorderHighlight.copy(alpha = 0.25f),
                  RoundedCornerShape(14.dp),
                )
                .clickable { selectedIdx = idx }
                .padding(horizontal = 10.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(slice.color),
                )
                Text(
                  text = slice.title,
                  style = MaterialTheme.typography.labelMedium,
                  color = GlassWhiteHigh,
                )
              }
              Text(
                text = "${((slice.count.toFloat() / total) * 100).toInt()}%",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = slice.color,
              )
            }
          }
        }
      }
    }
  }
}
