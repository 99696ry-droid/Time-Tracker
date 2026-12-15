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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DayHistory
import com.example.data.PlannerFormatting
import com.example.data.SubjectItem
import com.example.ui.CloudSyncStatus
import com.example.ui.PlannerUiState
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.SimpleTextInputDialog
import com.example.ui.components.SubjectEditorDialog
import com.example.ui.components.UserAvatar
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import com.example.ui.theme.HighBadgeBg
import com.example.ui.theme.HighBadgeText
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerBg
import com.example.ui.theme.StatusDangerBorder
import com.example.ui.theme.StatusDangerText
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessBorder
import com.example.ui.theme.StatusSuccessText
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningBorder
import com.example.ui.theme.StatusWarningText
import com.example.ui.theme.WarmBg
import com.example.ui.theme.WarmBorder
import com.example.ui.theme.WarmMuted
import com.example.ui.theme.WarmNavBg
import com.example.ui.theme.WarmNavPill
import com.example.ui.theme.WarmPrimary
import com.example.ui.theme.WarmPrimaryDark
import com.example.ui.theme.WarmText

private data class DashboardConfirmRequest(
    val title: String,
    val message: String,
    val confirmLabel: String = "Confirm",
    val isDestructive: Boolean = false,
    val action: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: PlannerUiState,
    onEditExamTitle: (String) -> Unit,
    onManualCloudPull: () -> Unit,
    onPickDate: (String) -> Unit,
    onSelectSubjectTimer: (String) -> Unit,
    onStartTimer: () -> Unit,
    onPauseTimer: () -> Unit,
    onSaveStudyTime: () -> Unit,
    onResetTimer: () -> Unit,
    onUpdateTargetHours: (Double) -> Unit,
    onEditSubject: (String, String, String, Int) -> Unit,
    onResetSubject: (String) -> Unit,
    onDeleteSubject: (String) -> Unit,
    onToggleClassStep: (String, Int) -> Unit,
    onToggleRevision: (String, String) -> Unit,
    onToggleWeak: (String) -> Unit,
    onSelectClassNumber: (String, Int) -> Unit,
    onSaveSubjectNote: (String, String) -> Unit,
    onToggleDailyTask: (String) -> Unit,
    onAddDailyTask: (String) -> Unit,
    onDeleteDailyTask: (String) -> Unit,
    onLockApp: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    var showExamDialog by remember { mutableStateOf(false) }
    var showDateDialog by remember { mutableStateOf(false) }
    var showTargetDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showSaveTimeConfirm by remember { mutableStateOf(false) }
    var editingSubject by remember { mutableStateOf<SubjectItem?>(null) }
    var showAddTaskDialog by remember { mutableStateOf(false) }
    var pendingConfirm by remember { mutableStateOf<DashboardConfirmRequest?>(null) }

    val data = state.plannerData
    val activeSubs = data.subjects.filter { it.isActiveOnDashboard }
    val activeTimerSub = data.subjects.find { it.id == state.activeTimerSubId }
    val dayHistory = data.dailyHistory[state.selectedDate] ?: DayHistory()
    val dailyTasks = data.dailyTasksByDate[state.selectedDate] ?: emptyList()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmBg)
    ) {
        // Top Header Bar
        Surface(
            color = Color.White,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showExamDialog = true },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UserAvatar(photoDataUrl = data.profile.photo, size = 32.dp)
                        Text(
                            text = data.examTitle,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = WarmPrimaryDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val (pillBg, pillTextColor, pillBorder, pillLabel) = when (state.cloudSyncStatus) {
                            CloudSyncStatus.SYNCED -> listOf(StatusSuccessBg, StatusSuccessText, StatusSuccessBorder, "☁️ Synced")
                            CloudSyncStatus.ERROR -> listOf(StatusDangerBg, StatusDangerText, StatusDangerBorder, "☁️ Offline")
                            CloudSyncStatus.SYNCING -> listOf(StatusWarningBg, StatusWarningText, StatusWarningBorder, "☁️ Saving...")
                            CloudSyncStatus.CONNECTING -> listOf(StatusWarningBg, StatusWarningText, StatusWarningBorder, "☁️ Sync...")
                        }
                        Surface(
                            color = pillBg as Color,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, pillBorder as Color),
                            modifier = Modifier.clickable {
                                pendingConfirm = DashboardConfirmRequest(
                                    title = "☁️ Cloud Data Load?",
                                    message = "Cloud se latest study data load karein?"
                                ) { onManualCloudPull() }
                            }
                        ) {
                            Text(
                                text = pillLabel as String,
                                color = pillTextColor as Color,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            color = WarmNavPill,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, WarmBorder),
                            modifier = Modifier
                                .clickable { onLockApp() }
                                .testTag("dashboard_lock_button")
                        ) {
                            Text(
                                text = "🔒 Lock",
                                color = WarmPrimaryDark,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = WarmBorder)

                val liveDateStr = PlannerFormatting.formatLiveDate(state.liveClockMillis)
                val liveTimeStr = PlannerFormatting.formatLiveTime(state.liveClockMillis)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(liveDateStr, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = WarmText)
                        Text(liveTimeStr, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = WarmPrimary)
                    }
                    Surface(
                        color = WarmBg,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, WarmBorder),
                        modifier = Modifier.clickable { showDateDialog = true }
                    ) {
                        Text(
                            text = "📅 ${state.selectedDate}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Study Timer Card (compact)
            item {
                val targetHours = activeTimerSub?.targetHours ?: 2.0
                val isRunning = data.timerSession.running
                Card(
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFFE4CFC0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(Color(0xFFFBF4ED), Color(0xFFF4E5D8))))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            color = Color.White,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, Color(0xFFDCC5B4))
                        ) {
                            Text(
                                text = activeTimerSub?.let { "⏱️ Timer: ${it.name}" } ?: "⏱️ Timer Subject: -",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                color = WarmPrimaryDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Target: $targetHours Hr (${PlannerFormatting.formatHMS((targetHours * 3600).toLong())})",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = WarmMuted
                            )
                            TextButton(
                                onClick = { showTargetDialog = true },
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                modifier = Modifier.height(26.dp)
                            ) {
                                Text("✏️ Edit", fontSize = 11.sp)
                            }
                        }

                        Text(
                            text = PlannerFormatting.formatHMS(state.timerDisplaySeconds),
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            color = WarmPrimaryDark,
                            modifier = Modifier.testTag("timer_display")
                        )

                        if (isRunning) {
                            Spacer(Modifier.height(3.dp))
                            Surface(
                                color = StatusSuccessBg,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, StatusSuccessBorder)
                            ) {
                                Text(
                                    text = "🔆 Screen Off Mein Bhi Timer Chalega",
                                    color = StatusSuccessText,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!isRunning) {
                                Button(
                                    onClick = {
                                        pendingConfirm = DashboardConfirmRequest(
                                            title = "▶ Timer Start Karein?",
                                            message = "${activeTimerSub?.name ?: "Study"} ke liye timer start karein?"
                                        ) { onStartTimer() }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.height(36.dp).testTag("timer_start_button")
                                ) {
                                    Text("▶ Start", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            } else {
                                Button(
                                    onClick = {
                                        pendingConfirm = DashboardConfirmRequest(
                                            title = "⏸ Timer Pause Karein?",
                                            message = "Kya aap chalta hua timer pause karna chahte hain?"
                                        ) { onPauseTimer() }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = StatusWarning),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.height(36.dp).testTag("timer_pause_button")
                                ) {
                                    Text("⏸ Pause", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                            Button(
                                onClick = {
                                    if (state.timerDisplaySeconds <= 0L) {
                                        onShowMessage("⚠️ Pehle timer chalayein")
                                    } else {
                                        showSaveTimeConfirm = true
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = WarmPrimary),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Text("💾 Save", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { showResetConfirm = true },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Text("↺ Reset", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            // Daily Task Done Checklist Card (directly below Timer)
            item {
                val doneCount = dailyTasks.count { it.done }
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFDFB)),
                    border = BorderStroke(1.2.dp, Color(0xFFE4CFC0)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_daily_tasks_card")
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "☑️ Task Done Daily (${state.selectedDate})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = WarmPrimaryDark,
                                modifier = Modifier.weight(1f)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(color = WarmNavPill, shape = CircleShape) {
                                    Text(
                                        "$doneCount / ${dailyTasks.size}",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 10.sp,
                                        color = WarmPrimaryDark,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                                Button(
                                    onClick = { showAddTaskDialog = true },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    modifier = Modifier.height(28.dp)
                                ) {
                                    Text("+ Task", fontSize = 11.sp)
                                }
                            }
                        }

                        if (dailyTasks.isEmpty()) {
                            Text("Koi daily task nahi hai. \"+ Task\" par tap karein.", fontSize = 11.sp, color = WarmMuted)
                        } else {
                            dailyTasks.forEach { task ->
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (task.done) Color(0xFFF0FDF4) else Color.White,
                                    border = BorderStroke(1.dp, if (task.done) Color(0xFF86EFAC) else WarmBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val willBeDone = !task.done
                                            pendingConfirm = DashboardConfirmRequest(
                                                title = if (willBeDone) "☑️ Task Complete Karein?" else "⚠️ Task Pending Karein?",
                                                message = "\"${task.title}\" ko ${if (willBeDone) "Complete" else "Pending"} mark karein?"
                                            ) { onToggleDailyTask(task.id) }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(RoundedCornerShape(5.dp))
                                                    .background(if (task.done) StatusSuccessBg else Color.White)
                                                    .border(
                                                        1.5.dp,
                                                        if (task.done) StatusSuccess else WarmPrimary,
                                                        RoundedCornerShape(5.dp)
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (task.done) {
                                                    Text("✓", color = StatusSuccess, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                                }
                                            }
                                            Text(
                                                text = task.title,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = if (task.done) StatusSuccessText else WarmText,
                                                textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None
                                            )
                                        }
                                        TextButton(
                                            onClick = {
                                                pendingConfirm = DashboardConfirmRequest(
                                                    title = "🗑️ Task Hatayein?",
                                                    message = "Kya aap \"${task.title}\" ko delete karna chahte hain?",
                                                    confirmLabel = "Haan, Delete Karein",
                                                    isDestructive = true
                                                ) { onDeleteDailyTask(task.id) }
                                            },
                                            contentPadding = PaddingValues(2.dp),
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Text("✕", color = WarmMuted, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Current Active Subjects Card (compact & neat)
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, WarmBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("🔥 Current Active Subjects", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = WarmPrimaryDark)

                        if (activeSubs.isEmpty()) {
                            Text(
                                "Koi active subject nahi hai. Planner tab se subject add ya active karein.",
                                color = WarmMuted,
                                fontSize = 12.sp
                            )
                        } else {
                            activeSubs.forEach { sub ->
                                ActiveSubjectCard(
                                    sub = sub,
                                    isSelectedTimer = sub.id == state.activeTimerSubId,
                                    savedNote = dayHistory.smsComments[sub.id].orEmpty(),
                                    onSelectTimer = {
                                        if (sub.id != state.activeTimerSubId) {
                                            pendingConfirm = DashboardConfirmRequest(
                                                title = "⏱️ Timer Subject Select Karein?",
                                                message = "Timer ke liye \"${sub.name}\" select karein?"
                                            ) { onSelectSubjectTimer(sub.id) }
                                        }
                                    },
                                    onEditSubject = { editingSubject = sub },
                                    onStepClick = { stepIdx ->
                                        val cIdx = sub.currentClassIdx.coerceIn(0, sub.totalClasses - 1)
                                        val steps = sub.classSteps.getOrNull(cIdx) ?: listOf(false, false, false)
                                        val stepLabels = listOf("1. PW Lecture", "2. Short Notes", "3. PYQ / Practice")
                                        if (!steps.getOrElse(stepIdx) { false } && stepIdx > 0 && !steps.getOrElse(stepIdx - 1) { false }) {
                                            onShowMessage("⚠️ Pehle ${stepLabels[stepIdx - 1]} complete karein!")
                                        } else {
                                            val willBeDone = !steps.getOrElse(stepIdx) { false }
                                            pendingConfirm = DashboardConfirmRequest(
                                                title = if (willBeDone) "✅ Confirm Complete" else "⚠️ Confirm Undo",
                                                message = "${sub.name} (Class #${cIdx + 1}) ka ${stepLabels[stepIdx]} ${if (willBeDone) "Complete" else "Pending"} mark karein?"
                                            ) { onToggleClassStep(sub.id, stepIdx) }
                                        }
                                    },
                                    onRevisionClick = { rk ->
                                        val nextVal = !(sub.revisions[rk] ?: false)
                                        pendingConfirm = DashboardConfirmRequest(
                                            title = "🔁 Revision ($rk)",
                                            message = "${sub.name} ka $rk revision ${if (nextVal) "Complete" else "Pending"} mark karein?"
                                        ) { onToggleRevision(sub.id, rk) }
                                    },
                                    onWeakClick = {
                                        val nextVal = !sub.weakTopic
                                        pendingConfirm = DashboardConfirmRequest(
                                            title = "🚩 Weak Topic Mark",
                                            message = "${sub.name} ko Weak Topic ${if (nextVal) "mark karein" else "se hatayein"}?"
                                        ) { onToggleWeak(sub.id) }
                                    },
                                    onClassClick = { cIdx ->
                                        if (cIdx != sub.currentClassIdx) {
                                            pendingConfirm = DashboardConfirmRequest(
                                                title = "📘 Class #${cIdx + 1} Active Karein?",
                                                message = "${sub.name} mein Class #${cIdx + 1} select karein?"
                                            ) { onSelectClassNumber(sub.id, cIdx) }
                                        }
                                    },
                                    onSaveNote = { noteVal ->
                                        pendingConfirm = DashboardConfirmRequest(
                                            title = "📝 Save Note — ${sub.name}",
                                            message = "${state.selectedDate} ke liye note save karein:\n\"${noteVal.ifBlank { "(Empty Note)" }}\""
                                        ) { onSaveSubjectNote(sub.id, noteVal) }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExamDialog) {
        SimpleTextInputDialog(
            title = "✏️ Exam Heading Edit Karein",
            label = "Exam Title",
            initialValue = data.examTitle,
            onConfirm = { newTitle ->
                showExamDialog = false
                if (newTitle.isNotBlank()) {
                    pendingConfirm = DashboardConfirmRequest(
                        title = "✏️ Exam Title Save Karein?",
                        message = "Exam heading \"${newTitle.trim()}\" save karein?"
                    ) { onEditExamTitle(newTitle) }
                }
            },
            onDismiss = { showExamDialog = false }
        )
    }

    if (showDateDialog) {
        val utcTz = remember { TimeZone.getTimeZone("UTC") }
        val initialUtcMillis = remember(state.selectedDate) {
            runCatching {
                val parts = state.selectedDate.split("-")
                val cal = Calendar.getInstance(utcTz).apply {
                    set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt(), 0, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                cal.timeInMillis
            }.getOrNull() ?: System.currentTimeMillis()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
        DatePickerDialog(
            onDismissRequest = { showDateDialog = false },
            confirmButton = {
                Button(
                    onClick = {
                        val pickedMs = datePickerState.selectedDateMillis
                        showDateDialog = false
                        if (pickedMs != null) {
                            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                                timeZone = utcTz
                            }
                            val pickedIso = fmt.format(Date(pickedMs))
                            if (pickedIso != state.selectedDate) {
                                pendingConfirm = DashboardConfirmRequest(
                                    title = "📅 Date Select Karein?",
                                    message = "Active date ko $pickedIso par set karein?"
                                ) { onPickDate(pickedIso) }
                            }
                        }
                    },
                    modifier = Modifier.testTag("dashboard_calendar_confirm_btn")
                ) {
                    Text("Select Date")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDateDialog = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTargetDialog) {
        SimpleTextInputDialog(
            title = "⏱️ Target Time (Hours)",
            label = "Kitne Ghante (0.5 - 12)",
            initialValue = (activeTimerSub?.targetHours ?: 2.0).toString(),
            onConfirm = { raw ->
                showTargetDialog = false
                raw.toDoubleOrNull()?.let { hrs ->
                    pendingConfirm = DashboardConfirmRequest(
                        title = "⏱️ Target Time Save Karein?",
                        message = "Target time $hrs Hours set karein?"
                    ) { onUpdateTargetHours(hrs) }
                }
            },
            onDismiss = { showTargetDialog = false }
        )
    }

    if (showResetConfirm) {
        ConfirmActionDialog(
            title = "⚠️ Confirm Timer Reset",
            message = "Kya aap waqai timer ko 00:00:00 par reset karna chahte hain?",
            confirmLabel = "Confirm Reset",
            isDestructive = true,
            onConfirm = {
                onResetTimer()
                showResetConfirm = false
            },
            onDismiss = { showResetConfirm = false }
        )
    }

    if (showSaveTimeConfirm) {
        val formatted = PlannerFormatting.formatHMS(state.timerDisplaySeconds)
        ConfirmActionDialog(
            title = "💾 Confirm Save Study Time",
            message = "${state.selectedDate} ke liye ${activeTimerSub?.name ?: "Subject"} mein $formatted study time save karein?",
            confirmLabel = "Confirm & Save",
            onConfirm = {
                onSaveStudyTime()
                showSaveTimeConfirm = false
            },
            onDismiss = { showSaveTimeConfirm = false }
        )
    }

    editingSubject?.let { sub ->
        SubjectEditorDialog(
            existing = sub,
            onSave = { name, prio, total ->
                editingSubject = null
                pendingConfirm = DashboardConfirmRequest(
                    title = "✏️ Subject Save Karein?",
                    message = "\"$name\" ($prio, $total classes) update karein?"
                ) { onEditSubject(sub.id, name, prio, total) }
            },
            onReset = {
                onResetSubject(sub.id)
                editingSubject = null
            },
            onDelete = {
                onDeleteSubject(sub.id)
                editingSubject = null
            },
            onDismiss = { editingSubject = null }
        )
    }

    if (showAddTaskDialog) {
        SimpleTextInputDialog(
            title = "➕ Naya Daily Task Add Karein",
            label = "Daily Task Ka Naam",
            initialValue = "",
            placeholder = "e.g. SOM Numerical Practice",
            confirmLabel = "Next",
            onConfirm = { rawTitle ->
                showAddTaskDialog = false
                val trimmed = rawTitle.trim()
                if (trimmed.isNotBlank()) {
                    pendingConfirm = DashboardConfirmRequest(
                        title = "➕ Task Add Karein?",
                        message = "Kya aap \"$trimmed\" ko Daily Task mein add karna chahte hain?"
                    ) { onAddDailyTask(trimmed) }
                }
            },
            onDismiss = { showAddTaskDialog = false }
        )
    }

    pendingConfirm?.let { req ->
        ConfirmActionDialog(
            title = req.title,
            message = req.message,
            confirmLabel = req.confirmLabel,
            isDestructive = req.isDestructive,
            onConfirm = {
                req.action()
                pendingConfirm = null
            },
            onDismiss = { pendingConfirm = null }
        )
    }
}

@Composable
private fun ActiveSubjectCard(
    sub: SubjectItem,
    isSelectedTimer: Boolean,
    savedNote: String,
    onSelectTimer: () -> Unit,
    onEditSubject: () -> Unit,
    onStepClick: (Int) -> Unit,
    onRevisionClick: (String) -> Unit,
    onWeakClick: () -> Unit,
    onClassClick: (Int) -> Unit,
    onSaveNote: (String) -> Unit
) {
    var noteInput by remember(sub.id, savedNote) { mutableStateOf(savedNote) }
    val cIdx = sub.currentClassIdx.coerceIn(0, (sub.totalClasses - 1).coerceAtLeast(0))
    val steps = sub.classSteps.getOrNull(cIdx) ?: listOf(false, false, false)
    val completedCount = sub.completedClassesCount()
    val isComplete = sub.isFullyComplete()
    val stepLabels = listOf("1. Lecture", "2. Notes", "3. PYQ")

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isSelectedTimer) Color(0xFFFFFBF8) else Color.White,
        border = BorderStroke(if (isSelectedTimer) 1.8.dp else 1.dp, if (isSelectedTimer) WarmPrimary else WarmBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelectTimer() }
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        sub.name,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = WarmPrimaryDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(color = HighBadgeBg, shape = CircleShape) {
                        Text(sub.priority, color = HighBadgeText, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp))
                    }
                    Surface(
                        color = if (isComplete) Color(0xFFF0FDF4) else Color(0xFFFFF5F5),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, if (isComplete) Color(0xFF86EFAC) else Color(0xFFFCA5A5))
                    ) {
                        Text(
                            text = if (isComplete) "DONE" else "$completedCount/${sub.totalClasses}",
                            color = if (isComplete) StatusSuccess else StatusDanger,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
                OutlinedButton(
                    onClick = onEditSubject,
                    contentPadding = PaddingValues(2.dp),
                    modifier = Modifier.size(30.dp)
                ) {
                    Text("✏️", fontSize = 12.sp)
                }
            }

            // 3 Compact Step Boxes
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                (0..2).forEach { stIdx ->
                    val done = steps.getOrElse(stIdx) { false }
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = if (done) StatusSuccessBg else Color(0xFFFFF4F2),
                        border = BorderStroke(1.dp, if (done) StatusSuccessBorder else Color(0xFFF4A49C)),
                        modifier = Modifier
                            .weight(1f)
                            .height(30.dp)
                            .clickable { onStepClick(stIdx) }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 3.dp)) {
                            Text(
                                text = "${if (done) "✓ " else ""}${stepLabels[stIdx]}",
                                color = if (done) StatusSuccessText else StatusDangerText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Revision Chips + Weak Flag
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("1d", "3d", "7d", "15d").forEach { rk ->
                        val done = sub.revisions[rk] == true
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (done) StatusSuccessBg else Color.White,
                            border = BorderStroke(1.dp, if (done) StatusSuccessBorder else Color(0xFFD6C8C0)),
                            modifier = Modifier.clickable { onRevisionClick(rk) }
                        ) {
                            Text(
                                rk,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (done) StatusSuccessText else WarmText,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (sub.weakTopic) Color(0xFFFFE4E6) else Color(0xFFFFF5F7),
                    border = BorderStroke(1.dp, if (sub.weakTopic) HighBadgeText else Color(0xFFFECDD3)),
                    modifier = Modifier.clickable { onWeakClick() }
                ) {
                    Text(
                        "🚩 Weak",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = HighBadgeText,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            // Full-Width Class Grid (1..N visible without horizontal scroll)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Classes (1–${sub.totalClasses})", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = WarmMuted)
                Text("Active: #${cIdx + 1}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = WarmPrimaryDark)
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                (0 until sub.totalClasses).chunked(7).forEach { rowIndices ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        rowIndices.forEach { i ->
                            val st = sub.classSteps.getOrNull(i) ?: listOf(false, false, false)
                            val doneCount = st.count { it }
                            val bg = when {
                                doneCount == 3 -> StatusSuccessBg
                                doneCount > 0 -> StatusWarningBg
                                else -> Color(0xFFFFF4F2)
                            }
                            val border = when {
                                i == cIdx -> Color(0xFF5C3A2E)
                                doneCount == 3 -> StatusSuccessBorder
                                doneCount > 0 -> StatusWarningBorder
                                else -> Color(0xFFF4A49C)
                            }
                            val textColor = when {
                                doneCount == 3 -> StatusSuccessText
                                doneCount > 0 -> StatusWarningText
                                else -> StatusDangerText
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = bg,
                                border = BorderStroke(if (i == cIdx) 1.8.dp else 1.dp, border),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onClassClick(i) }
                            ) {
                                Text(
                                    text = "${i + 1}",
                                    color = textColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }
                        }
                        repeat(7 - rowIndices.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // Compact Note Input + Save Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    placeholder = { Text("📝 Note...", fontSize = 11.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = { onSaveNote(noteInput) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.height(38.dp)
                ) {
                    Text("Save", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
