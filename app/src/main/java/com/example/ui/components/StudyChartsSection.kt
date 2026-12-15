package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PlannerAppData
import com.example.data.PlannerFormatting
import com.example.data.StudyAnalytics
import com.example.data.StudyChartPoint
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.WarmBg
import com.example.ui.theme.WarmBorder
import com.example.ui.theme.WarmMuted
import com.example.ui.theme.WarmNavBg
import com.example.ui.theme.WarmNavPill
import com.example.ui.theme.WarmPrimary
import com.example.ui.theme.WarmPrimaryDark
import com.example.ui.theme.WarmText
import java.util.Locale

private val SUBJECT_LINE_COLORS = listOf(
    Color(0xFFD97706), // Amber
    Color(0xFF15803D), // Forest Green
    Color(0xFF0284C7), // Ocean Blue
    Color(0xFF9333EA), // Violet
    Color(0xFFDC2626), // Crimson
    Color(0xFF0D9488)  // Teal
)

private fun formatCompactDuration(seconds: Long): String {
    if (seconds <= 0L) return "0m"
    val hrs = seconds / 3600L
    val mins = (seconds % 3600L) / 60L
    return when {
        hrs > 0L && mins > 0L -> "${hrs}h ${mins}m"
        hrs > 0L -> "${hrs}h"
        mins > 0L -> "${mins}m"
        else -> "${seconds}s"
    }
}

@Composable
fun DashboardSubjectLineGraphCard(
    data: PlannerAppData,
    referenceDateIso: String
) {
    val graphData = remember(data.subjects, data.dailyStudySec, referenceDateIso) {
        StudyAnalytics.dashboardLineGraphData(data, referenceDateIso)
    }
    var selectedSubjectId by remember(graphData.subjectSeries.size) { mutableStateOf<String?>(null) }

    val selectedSeries = graphData.subjectSeries.find { it.subjectId == selectedSubjectId }
    val activeDayValues = selectedSeries?.dailySeconds ?: graphData.totalDailySeconds
    val maxSec = when {
        selectedSeries != null -> (selectedSeries.dailySeconds.maxOrNull() ?: 0L).coerceAtLeast(1800L)
        else -> maxOf(
            graphData.totalDailySeconds.maxOrNull() ?: 0L,
            graphData.subjectSeries.flatMap { it.dailySeconds }.maxOrNull() ?: 0L,
            1800L
        )
    }
    val totalPeriodSec = activeDayValues.sum()

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, WarmBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_subject_line_graph_card")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "📈 Dashboard Subjects & Study Line Graph",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = WarmPrimaryDark
                    )
                    Text(
                        text = "${graphData.subjectSeries.size} Dashboard Subjects • Ending $referenceDateIso",
                        fontSize = 11.sp,
                        color = WarmMuted
                    )
                }
                Surface(color = WarmNavBg, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = formatCompactDuration(totalPeriodSec),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = WarmPrimaryDark,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Interactive filter chips for All vs each Dashboard Subject
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val allSelected = selectedSubjectId == null
                Surface(
                    color = if (allSelected) WarmPrimaryDark else WarmBg,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, if (allSelected) WarmPrimaryDark else WarmBorder),
                    modifier = Modifier
                        .clickable { selectedSubjectId = null }
                        .testTag("line_graph_filter_all")
                ) {
                    Text(
                        text = "All Study",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (allSelected) Color.White else WarmPrimaryDark,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                graphData.subjectSeries.forEachIndexed { idx, series ->
                    val lineColor = SUBJECT_LINE_COLORS[idx % SUBJECT_LINE_COLORS.size]
                    val isSelected = selectedSubjectId == series.subjectId
                    Surface(
                        color = if (isSelected) lineColor.copy(alpha = 0.14f) else WarmBg,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, if (isSelected) lineColor else WarmBorder),
                        modifier = Modifier
                            .clickable {
                                selectedSubjectId = if (isSelected) null else series.subjectId
                            }
                            .testTag("line_graph_filter_${series.subjectId}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(lineColor)
                            )
                            Text(
                                text = series.subjectName,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (isSelected) lineColor else WarmText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Value labels above points for current selection
            Row(modifier = Modifier.fillMaxWidth()) {
                activeDayValues.forEach { sec ->
                    Text(
                        text = if (sec > 0L) formatCompactDuration(sec) else "-",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (sec > 0L) WarmPrimaryDark else WarmMuted,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Compact Line Graph Canvas
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
            ) {
                val count = graphData.dateLabels.size.coerceAtLeast(2)
                val padTop = 10.dp.toPx()
                val padBottom = 10.dp.toPx()
                val padX = 14.dp.toPx()
                val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                val usableH = (size.height - padTop - padBottom).coerceAtLeast(1f)
                val stepX = usableW / (count - 1).toFloat()

                // Horizontal reference grid lines
                listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                    val y = padTop + usableH * (1f - frac)
                    drawLine(
                        color = WarmBorder,
                        start = Offset(padX, y),
                        end = Offset(size.width - padX, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                fun pointsFor(values: List<Long>): List<Offset> {
                    return values.mapIndexed { idx, sec ->
                        val x = padX + idx * stepX
                        val ratio = (sec.toFloat() / maxSec.toFloat()).coerceIn(0f, 1f)
                        val y = padTop + usableH * (1f - ratio)
                        Offset(x, y)
                    }
                }

                fun drawLineSeries(pts: List<Offset>, lineColor: Color, strokeDp: Float, fillUnder: Boolean) {
                    if (pts.isEmpty()) return
                    val strokePath = Path().apply {
                        moveTo(pts.first().x, pts.first().y)
                        for (i in 1 until pts.size) {
                            lineTo(pts[i].x, pts[i].y)
                        }
                    }
                    if (fillUnder && pts.size >= 2) {
                        val fillPath = Path().apply {
                            moveTo(pts.first().x, padTop + usableH)
                            pts.forEach { lineTo(it.x, it.y) }
                            lineTo(pts.last().x, padTop + usableH)
                            close()
                        }
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    lineColor.copy(alpha = 0.24f),
                                    lineColor.copy(alpha = 0.02f)
                                ),
                                startY = padTop,
                                endY = padTop + usableH
                            )
                        )
                    }
                    drawPath(
                        path = strokePath,
                        color = lineColor,
                        style = Stroke(
                            width = strokeDp.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                    pts.forEach { p ->
                        drawCircle(
                            color = Color.White,
                            radius = (strokeDp + 1.5f).dp.toPx(),
                            center = p
                        )
                        drawCircle(
                            color = lineColor,
                            radius = strokeDp.dp.toPx(),
                            center = p
                        )
                    }
                }

                if (selectedSeries != null) {
                    val idx = graphData.subjectSeries.indexOfFirst { it.subjectId == selectedSeries.subjectId }.coerceAtLeast(0)
                    val color = SUBJECT_LINE_COLORS[idx % SUBJECT_LINE_COLORS.size]
                    drawLineSeries(pointsFor(selectedSeries.dailySeconds), color, strokeDp = 3f, fillUnder = true)
                } else {
                    // Draw each Dashboard subject line first, then bold Total Study line
                    graphData.subjectSeries.forEachIndexed { idx, s ->
                        val color = SUBJECT_LINE_COLORS[idx % SUBJECT_LINE_COLORS.size]
                        drawLineSeries(pointsFor(s.dailySeconds), color, strokeDp = 2.2f, fillUnder = false)
                    }
                    drawLineSeries(pointsFor(graphData.totalDailySeconds), WarmPrimaryDark, strokeDp = 3f, fillUnder = true)
                }
            }

            // X-axis Day Labels
            Row(modifier = Modifier.fillMaxWidth()) {
                graphData.dateLabels.forEachIndexed { idx, day ->
                    val isRef = graphData.dateIsos.getOrNull(idx) == referenceDateIso
                    Text(
                        text = day,
                        fontSize = 11.sp,
                        fontWeight = if (isRef) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (isRef) WarmPrimaryDark else WarmMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Dashboard Subjects & Study breakdown table
            if (graphData.subjectSeries.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Dashboard Subjects Record",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = WarmMuted
                    )
                    graphData.subjectSeries.forEachIndexed { idx, s ->
                        val dotColor = SUBJECT_LINE_COLORS[idx % SUBJECT_LINE_COLORS.size]
                        val isPicked = selectedSubjectId == s.subjectId
                        Surface(
                            color = if (isPicked) dotColor.copy(alpha = 0.08f) else WarmBg,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (isPicked) dotColor else WarmBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedSubjectId = if (isPicked) null else s.subjectId
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )
                                    Text(
                                        text = s.subjectName,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = WarmPrimaryDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Text(
                                        text = "(${s.completedClasses}/${s.totalClasses})",
                                        fontSize = 10.sp,
                                        color = WarmMuted
                                    )
                                }
                                Text(
                                    text = "${formatCompactDuration(s.selectedDaySec)} | 7d: ${formatCompactDuration(s.weeklyTotalSec)}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (s.selectedDaySec > 0L) StatusSuccess else WarmPrimaryDark
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WeeklyStudyGraphCard(
    data: PlannerAppData,
    referenceDateIso: String
) {
    val points = remember(data.dailyStudySec, referenceDateIso) {
        StudyAnalytics.weeklyPoints(data, referenceDateIso)
    }
    val totalSec = points.sumOf { it.seconds }
    val activeDays = points.count { it.seconds > 0L }
    val maxSec = (points.maxOfOrNull { it.seconds } ?: 0L).coerceAtLeast(3600L)

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, WarmBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("weekly_study_graph_card")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "📊 Hafte Ka Study Line Graph (7 Days)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = WarmPrimaryDark
                    )
                    Text(
                        text = "Ending: $referenceDateIso • Active: $activeDays/7 days",
                        fontSize = 11.sp,
                        color = WarmMuted
                    )
                }
                Surface(
                    color = WarmNavBg,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = PlannerFormatting.formatHMS(totalSec),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = WarmPrimaryDark,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                points.forEach { pt ->
                    Text(
                        text = if (pt.seconds > 0L) formatCompactDuration(pt.seconds) else "-",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (pt.seconds > 0L) WarmPrimaryDark else WarmMuted,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp)
            ) {
                val count = points.size.coerceAtLeast(2)
                val padTop = 8.dp.toPx()
                val padBottom = 8.dp.toPx()
                val padX = 14.dp.toPx()
                val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                val usableH = (size.height - padTop - padBottom).coerceAtLeast(1f)
                val stepX = usableW / (count - 1).toFloat()

                listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                    val y = padTop + usableH * (1f - frac)
                    drawLine(
                        color = WarmBorder,
                        start = Offset(padX, y),
                        end = Offset(size.width - padX, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val coords = points.mapIndexed { idx, pt ->
                    val x = padX + idx * stepX
                    val ratio = (pt.seconds.toFloat() / maxSec.toFloat()).coerceIn(0f, 1f)
                    Offset(x, padTop + usableH * (1f - ratio))
                }

                if (coords.size >= 2) {
                    val fillPath = Path().apply {
                        moveTo(coords.first().x, padTop + usableH)
                        coords.forEach { lineTo(it.x, it.y) }
                        lineTo(coords.last().x, padTop + usableH)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(WarmPrimary.copy(alpha = 0.28f), WarmPrimary.copy(alpha = 0.02f)),
                            startY = padTop,
                            endY = padTop + usableH
                        )
                    )
                    val linePath = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        for (i in 1 until coords.size) lineTo(coords[i].x, coords[i].y)
                    }
                    drawPath(
                        path = linePath,
                        color = WarmPrimary,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                coords.forEachIndexed { idx, p ->
                    val pt = points[idx]
                    val dotColor = when {
                        pt.dateIso == referenceDateIso -> WarmPrimaryDark
                        pt.seconds >= 3600L -> StatusSuccess
                        pt.seconds > 0L -> StatusWarning
                        else -> WarmBorder
                    }
                    drawCircle(color = Color.White, radius = 5.dp.toPx(), center = p)
                    drawCircle(color = dotColor, radius = 3.5.dp.toPx(), center = p)
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                points.forEach { pt ->
                    val isSelected = pt.dateIso == referenceDateIso
                    Text(
                        text = pt.label,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (isSelected) WarmPrimaryDark else WarmMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun MonthlyStudyGraphCard(
    data: PlannerAppData,
    year: Int,
    monthZeroBased: Int,
    monthTitle: String,
    highlightedDateIso: String
) {
    val points: List<StudyChartPoint> = remember(data.dailyStudySec, year, monthZeroBased) {
        StudyAnalytics.monthlyPoints(data, year, monthZeroBased)
    }
    val totalSec = points.sumOf { it.seconds }
    val activeDays = points.count { it.seconds > 0L }
    val avgSecPerActiveDay = if (activeDays > 0) totalSec / activeDays else 0L
    val maxSec = (points.maxOfOrNull { it.seconds } ?: 0L).coerceAtLeast(3600L)

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, WarmBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("monthly_study_graph_card")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "📈 Mahine Ka Study Line Graph ($monthTitle $year)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = WarmPrimaryDark
                    )
                    Text(
                        text = "Active Days: $activeDays/${points.size} • Avg: ${formatCompactDuration(avgSecPerActiveDay)}/day",
                        fontSize = 11.sp,
                        color = WarmMuted
                    )
                }
                Surface(
                    color = WarmNavBg,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = PlannerFormatting.formatHMS(totalSec),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = WarmPrimaryDark,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp)
            ) {
                val count = points.size.coerceAtLeast(2)
                val padTop = 8.dp.toPx()
                val padBottom = 8.dp.toPx()
                val padX = 8.dp.toPx()
                val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                val usableH = (size.height - padTop - padBottom).coerceAtLeast(1f)
                val stepX = usableW / (count - 1).toFloat()

                listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                    val y = padTop + usableH * (1f - frac)
                    drawLine(
                        color = WarmBorder,
                        start = Offset(padX, y),
                        end = Offset(size.width - padX, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val coords = points.mapIndexed { idx, pt ->
                    val x = padX + idx * stepX
                    val ratio = (pt.seconds.toFloat() / maxSec.toFloat()).coerceIn(0f, 1f)
                    Offset(x, padTop + usableH * (1f - ratio))
                }

                if (coords.size >= 2) {
                    val fillPath = Path().apply {
                        moveTo(coords.first().x, padTop + usableH)
                        coords.forEach { lineTo(it.x, it.y) }
                        lineTo(coords.last().x, padTop + usableH)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(StatusSuccess.copy(alpha = 0.24f), StatusSuccess.copy(alpha = 0.02f)),
                            startY = padTop,
                            endY = padTop + usableH
                        )
                    )
                    val linePath = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        for (i in 1 until coords.size) lineTo(coords[i].x, coords[i].y)
                    }
                    drawPath(
                        path = linePath,
                        color = StatusSuccess,
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                coords.forEachIndexed { idx, p ->
                    val pt = points[idx]
                    if (pt.seconds > 0L || pt.dateIso == highlightedDateIso) {
                        val dotColor = if (pt.dateIso == highlightedDateIso) WarmPrimaryDark else StatusSuccess
                        drawCircle(color = Color.White, radius = 4.dp.toPx(), center = p)
                        drawCircle(color = dotColor, radius = 2.6.dp.toPx(), center = p)
                    }
                }
            }

            val lastDay = points.size
            val milestones = listOf(1, 5, 10, 15, 20, 25, lastDay).distinct()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                milestones.forEach { day ->
                    Text(
                        text = String.format(Locale.US, "%d", day),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = WarmMuted
                    )
                }
            }

            Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = WarmBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, WarmBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Total Month", fontSize = 10.sp, color = WarmMuted)
                        Text(
                            formatCompactDuration(totalSec),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = WarmPrimaryDark
                        )
                    }
                }
                Surface(
                    color = WarmBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, WarmBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Best Day", fontSize = 10.sp, color = WarmMuted)
                        Text(
                            formatCompactDuration(points.maxOfOrNull { it.seconds } ?: 0L),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = StatusSuccess
                        )
                    }
                }
            }
        }
    }
}
