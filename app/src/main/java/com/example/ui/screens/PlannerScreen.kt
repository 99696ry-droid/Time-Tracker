package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SubjectItem
import com.example.ui.PlannerFilter
import com.example.ui.PlannerUiState
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.SubjectEditorDialog
import com.example.ui.theme.HighBadgeBg
import com.example.ui.theme.HighBadgeText
import com.example.ui.theme.StatusDangerBg
import com.example.ui.theme.StatusDangerBorder
import com.example.ui.theme.StatusDangerText
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessBorder
import com.example.ui.theme.StatusSuccessText
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningBorder
import com.example.ui.theme.StatusWarningText
import com.example.ui.theme.WarmBg
import com.example.ui.theme.WarmBorder
import com.example.ui.theme.WarmMuted
import com.example.ui.theme.WarmPrimary
import com.example.ui.theme.WarmPrimaryDark

@Composable
fun PlannerScreen(
    state: PlannerUiState,
    onSetFilter: (PlannerFilter) -> Unit,
    onAddSubject: (String, String, Int) -> Unit,
    onEditSubject: (String, String, String, Int) -> Unit,
    onResetSubject: (String) -> Unit,
    onDeleteSubject: (String) -> Unit,
    onToggleDashboardActive: (String) -> Unit,
    onTogglePlannerClassComplete: (String, Int) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingSubject by remember { mutableStateOf<SubjectItem?>(null) }
    var pendingClassToggle by remember { mutableStateOf<Triple<SubjectItem, Int, Boolean>?>(null) }

    val subjects = state.plannerData.subjects
    val totalSubjects = subjects.size
    val completedCount = subjects.count { it.isFullyComplete() }
    val pendingCount = (totalSubjects - completedCount).coerceAtLeast(0)

    val filtered = remember(subjects, state.plannerFilter) {
        when (state.plannerFilter) {
            PlannerFilter.ALL -> subjects
            PlannerFilter.COMPLETED -> subjects.filter { it.isFullyComplete() }
            PlannerFilter.NON_COMPLETED -> subjects.filter { !it.isFullyComplete() }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmBg),
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, WarmBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "📚 Study Planner",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = WarmPrimaryDark,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { showAddDialog = true },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text("+ Add", fontSize = 11.sp)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatTile(label = "Total Subjects", count = totalSubjects, bg = WarmBg, textColor = WarmPrimaryDark, modifier = Modifier.weight(1f))
                        StatTile(label = "Ho Gaye", count = completedCount, bg = StatusSuccessBg, textColor = StatusSuccessText, modifier = Modifier.weight(1f))
                        StatTile(label = "Bache Hain", count = pendingCount, bg = StatusDangerBg, textColor = StatusDangerText, modifier = Modifier.weight(1f))
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PlannerFilter.entries.forEach { filter ->
                            val selected = state.plannerFilter == filter
                            Surface(
                                shape = CircleShape,
                                color = if (selected) WarmPrimary else Color.White,
                                border = BorderStroke(1.dp, if (selected) WarmPrimary else WarmBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSetFilter(filter) }
                                    .testTag("planner_filter_${filter.name.lowercase()}")
                            ) {
                                Text(
                                    text = filter.label,
                                    color = if (selected) Color.White else WarmMuted,
                                    fontSize = 11.sp,
                                    lineHeight = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, WarmBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Is filter mein koi subject nahi hai.",
                        color = WarmMuted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { sub ->
                MasterSubjectCard(
                    sub = sub,
                    onToggleActive = { onToggleDashboardActive(sub.id) },
                    onEdit = { editingSubject = sub },
                    onClassTap = { idx ->
                        val steps = sub.classSteps.getOrNull(idx) ?: listOf(false, false, false)
                        val currentlyDone = steps[0] && steps[1] && steps[2]
                        pendingClassToggle = Triple(sub, idx, !currentlyDone)
                    }
                )
            }
        }
    }

    if (showAddDialog) {
        SubjectEditorDialog(
            existing = null,
            onSave = { name, prio, total ->
                onAddSubject(name, prio, total)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }

    editingSubject?.let { sub ->
        SubjectEditorDialog(
            existing = sub,
            onSave = { name, prio, total ->
                onEditSubject(sub.id, name, prio, total)
                editingSubject = null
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

    pendingClassToggle?.let { (sub, idx, willComplete) ->
        ConfirmActionDialog(
            title = "📘 Class #${idx + 1} Update Karein?",
            message = "${sub.name} ki Class #${idx + 1} ko ${if (willComplete) "Complete" else "Pending"} mark karein?",
            confirmLabel = if (willComplete) "Mark Complete" else "Mark Pending",
            onConfirm = {
                onTogglePlannerClassComplete(sub.id, idx)
                pendingClassToggle = null
            },
            onDismiss = { pendingClassToggle = null }
        )
    }
}

@Composable
private fun StatTile(
    label: String,
    count: Int,
    bg: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = BorderStroke(1.dp, WarmBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 5.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(count.toString(), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = textColor)
            Text(label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = WarmMuted)
        }
    }
}

@Composable
private fun MasterSubjectCard(
    sub: SubjectItem,
    onToggleActive: () -> Unit,
    onEdit: () -> Unit,
    onClassTap: (Int) -> Unit
) {
    val doneCount = sub.completedClassesCount()
    val fullDone = sub.isFullyComplete()
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, WarmBorder),
        modifier = Modifier.fillMaxWidth()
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
                    Text(sub.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = WarmPrimaryDark, modifier = Modifier.weight(1f, fill = false))
                    Surface(color = HighBadgeBg, shape = CircleShape) {
                        Text(sub.priority, color = HighBadgeText, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp))
                    }
                    Surface(color = if (fullDone) StatusSuccessBg else StatusDangerBg, shape = CircleShape) {
                        Text(
                            if (fullDone) "HO GAYA" else "BACHA",
                            color = if (fullDone) StatusSuccessText else StatusDangerText,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Button(
                        onClick = onToggleActive,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (sub.isActiveOnDashboard) StatusSuccess else WarmPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.height(26.dp)
                    ) {
                        Text(if (sub.isActiveOnDashboard) "✓ Active" else "+ Add", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onEdit,
                        contentPadding = PaddingValues(2.dp),
                        modifier = Modifier.size(28.dp)
                    ) {
                        Text("✏️", fontSize = 12.sp)
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Classes ($doneCount/${sub.totalClasses})", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = WarmMuted)
                Text("Target: ${sub.targetHours}h/d", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = WarmMuted)
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                (0 until sub.totalClasses).chunked(8).forEach { rowIndices ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        rowIndices.forEach { i ->
                            val st = sub.classSteps.getOrNull(i) ?: listOf(false, false, false)
                            val cDone = st.count { it }
                            val bg = when {
                                cDone == 3 -> StatusSuccessBg
                                cDone > 0 -> StatusWarningBg
                                else -> Color(0xFFFFF4F2)
                            }
                            val border = when {
                                cDone == 3 -> StatusSuccessBorder
                                cDone > 0 -> StatusWarningBorder
                                else -> StatusDangerBorder
                            }
                            val tc = when {
                                cDone == 3 -> StatusSuccessText
                                cDone > 0 -> StatusWarningText
                                else -> StatusDangerText
                            }
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = bg,
                                border = BorderStroke(1.dp, border),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onClassTap(i) }
                            ) {
                                Text(
                                    text = "${i + 1}",
                                    color = tc,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 3.dp)
                                )
                            }
                        }
                        repeat(8 - rowIndices.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
