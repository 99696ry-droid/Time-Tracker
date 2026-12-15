package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PlannerFormatting
import com.example.ui.PlannerUiState
import com.example.ui.components.DateDetailDialog
import com.example.ui.components.MonthlyStudyGraphCard
import com.example.ui.components.WeeklyStudyGraphCard
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerBg
import com.example.ui.theme.StatusDangerText
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessText
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningText
import com.example.ui.theme.WarmBg
import com.example.ui.theme.WarmBorder
import com.example.ui.theme.WarmMuted
import com.example.ui.theme.WarmNavBg
import com.example.ui.theme.WarmNavPill
import com.example.ui.theme.WarmPrimary
import com.example.ui.theme.WarmPrimaryDark
import java.util.Calendar
import java.util.Locale

private val MONTH_NAMES = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December"
)

private fun formatMicroDuration(seconds: Long): String {
    if (seconds <= 0L) return ""
    val hrs = seconds / 3600L
    val mins = (seconds % 3600L) / 60L
    return when {
        hrs > 0L -> "${hrs}h"
        mins > 0L -> "${mins}m"
        else -> "1m"
    }
}

@Composable
fun StudyDayScreen(
    state: PlannerUiState,
    onChangeMonth: (Int) -> Unit,
    onSelectCalendarDate: (String) -> Unit
) {
    var showDetailPopup by remember { mutableStateOf(false) }

    val year = state.calendarYear
    val month = state.calendarMonth.coerceIn(0, 11)
    val todayIso = PlannerFormatting.todayIso()
    val data = state.plannerData

    val firstDayOffset = remember(year, month) {
        PlannerFormatting.istCalendar().apply {
            set(year, month, 1)
        }.get(Calendar.DAY_OF_WEEK) - 1
    }
    val daysInMonth = remember(year, month) {
        PlannerFormatting.istCalendar().apply {
            set(year, month, 1)
        }.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    val totalCells = firstDayOffset + daysInMonth
    val rowsCount = (totalCells + 6) / 7

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmBg),
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Polished Monthly Calendar Card (tapping a date opens Roj Ki Detail popup)
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, WarmBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("study_day_calendar_card")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "📅 ${MONTH_NAMES[month]} $year",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = WarmPrimaryDark
                            )
                            Text(
                                "Date par tap karke us din ki detail dekhein",
                                fontSize = 10.sp,
                                color = WarmMuted
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { onChangeMonth(-1) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text("◀ Prev", fontSize = 11.sp)
                            }
                            OutlinedButton(
                                onClick = { onChangeMonth(1) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text("Next ▶", fontSize = 11.sp)
                            }
                        }
                    }

                    // Legend Chips
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LegendPill("🟢 1hr+ / Done", StatusSuccessBg, StatusSuccessText)
                        LegendPill("🟡 In-Progress", StatusWarningBg, StatusWarningText)
                        LegendPill("🔴 Pending", StatusDangerBg, StatusDangerText)
                    }

                    // Weekday headers inside warm header bar
                    Surface(
                        color = WarmNavBg,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp)
                        ) {
                            listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEachIndexed { idx, d ->
                                Text(
                                    text = d,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (idx == 0) StatusDangerText else WarmPrimaryDark,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Month days grid
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        for (r in 0 until rowsCount) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                for (c in 0 until 7) {
                                    val cellIdx = r * 7 + c
                                    val dayNum = cellIdx - firstDayOffset + 1
                                    if (dayNum < 1 || dayNum > daysInMonth) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    } else {
                                        val dateStr = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayNum)
                                        val totalSec = (data.dailyStudySec[dateStr] ?: emptyMap()).values.sum()
                                        val hist = data.dailyHistory[dateStr]
                                        val hasNotes = hist?.smsComments?.values?.any { it.isNotBlank() } == true
                                        val hasCompleted = hist?.completedLog?.isNotEmpty() == true
                                        val hasTasksDone = data.dailyTasksByDate[dateStr]?.any { it.done } == true

                                        val dotColor = when {
                                            totalSec >= 3600L || hasCompleted -> StatusSuccess
                                            totalSec > 0L || hasNotes || hasTasksDone -> StatusWarning
                                            dateStr <= todayIso -> StatusDanger
                                            else -> WarmBorder
                                        }
                                        val isToday = dateStr == todayIso
                                        val isSelected = dateStr == state.inspectedCalendarDate
                                        val microTime = formatMicroDuration(totalSec)

                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    when {
                                                        isSelected -> WarmNavPill
                                                        isToday -> Color(0xFFFFF8F3)
                                                        else -> Color(0xFFFAF7F4)
                                                    }
                                                )
                                                .border(
                                                    width = if (isSelected || isToday) 1.8.dp else 1.dp,
                                                    color = when {
                                                        isSelected -> WarmPrimaryDark
                                                        isToday -> WarmPrimary
                                                        else -> WarmBorder
                                                    },
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                                .clickable {
                                                    onSelectCalendarDate(dateStr)
                                                    showDetailPopup = true
                                                }
                                                .padding(vertical = 5.dp)
                                                .testTag("calendar_day_$dateStr")
                                        ) {
                                            Text(
                                                text = dayNum.toString(),
                                                fontSize = 12.sp,
                                                fontWeight = if (isSelected || isToday) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                color = if (isSelected) WarmPrimaryDark else Color(0xFF2C2420)
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            if (microTime.isNotEmpty()) {
                                                Text(
                                                    text = microTime,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (totalSec >= 3600L) StatusSuccessText else StatusWarningText,
                                                    maxLines = 1
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(dotColor)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Weekly Study Graph (with Dashboard Subjects / Total toggle)
        item {
            WeeklyStudyGraphCard(
                data = data,
                referenceDateIso = state.inspectedCalendarDate.ifBlank { todayIso }
            )
        }

        // Monthly Study Graph
        item {
            MonthlyStudyGraphCard(
                data = data,
                year = year,
                monthZeroBased = month,
                monthTitle = MONTH_NAMES[month],
                highlightedDateIso = state.inspectedCalendarDate
            )
        }
    }

    if (showDetailPopup) {
        DateDetailDialog(
            dateStr = state.inspectedCalendarDate,
            data = data,
            onDismiss = { showDetailPopup = false }
        )
    }
}

@Composable
private fun LegendPill(text: String, bg: Color, textColor: Color) {
    Surface(color = bg, shape = CircleShape) {
        Text(
            text = text,
            color = textColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
