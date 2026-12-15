package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.text.style.TextDecoration
import com.example.data.CallMode
import com.example.data.CallSignal
import com.example.data.DayHistory
import com.example.data.PlannerAppData
import com.example.data.PlannerFormatting
import com.example.data.StudyTaskPlanner
import com.example.data.SubjectItem
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessText
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningText
import com.example.ui.theme.WaCallStageCard
import com.example.ui.theme.WaCallStageDark
import com.example.ui.theme.WarmBorder
import com.example.ui.theme.WarmMuted
import com.example.ui.theme.WarmNavBg
import com.example.ui.theme.WarmNavPill
import com.example.ui.theme.WarmPrimary
import com.example.ui.theme.WarmPrimaryDark
import com.example.ui.theme.WarmText

@Composable
fun rememberDataUrlBitmap(dataUrl: String?): ImageBitmap? {
    return remember(dataUrl) {
        if (dataUrl.isNullOrBlank()) return@remember null
        runCatching {
            val base64Part = (if (dataUrl.contains(",")) dataUrl.substringAfter(",") else dataUrl).trim()
            val bytes = Base64.decode(base64Part, Base64.DEFAULT)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 1440 || bounds.outHeight / sample > 1440) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
        }.getOrNull()
    }
}

@Composable
fun UserAvatar(
    photoDataUrl: String,
    size: Dp,
    fallbackEmoji: String = "👷",
    fallbackText: String? = null,
    backgroundColor: Color = WarmNavBg,
    textColor: Color = WarmPrimaryDark,
    borderColor: Color? = null,
    borderWidth: Dp = 1.5.dp,
    modifier: Modifier = Modifier
) {
    val bmp = rememberDataUrlBitmap(photoDataUrl)
    val baseModifier = modifier
        .size(size)
        .clip(CircleShape)
        .background(backgroundColor)
        .let { m ->
            if (borderColor != null) m.border(borderWidth, borderColor, CircleShape) else m
        }
    Box(
        modifier = baseModifier,
        contentAlignment = Alignment.Center
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = "Profile photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (!fallbackText.isNullOrBlank()) {
            Text(
                text = fallbackText,
                color = textColor,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.42f).sp
            )
        } else {
            Text(text = fallbackEmoji, fontSize = (size.value * 0.48f).sp)
        }
    }
}

@Composable
fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmLabel: String = "Confirm",
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold, color = WarmPrimaryDark) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDestructive) StatusDanger else WarmPrimary
                )
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun SimpleTextInputDialog(
    title: String,
    label: String,
    initialValue: String,
    placeholder: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    confirmLabel: String = "Confirm Save",
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var value by remember(initialValue) { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold, color = WarmPrimaryDark) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(label) },
                placeholder = { if (placeholder.isNotBlank()) Text(placeholder) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = { onConfirm(value) }) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun SubjectEditorDialog(
    existing: SubjectItem?,
    onSave: (name: String, priority: String, totalClasses: Int) -> Unit,
    onReset: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var priority by remember(existing) { mutableStateOf(existing?.priority ?: "HIGH") }
    var classesText by remember(existing) { mutableStateOf((existing?.totalClasses ?: 25).toString()) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    if (showResetConfirm && onReset != null) {
        ConfirmActionDialog(
            title = "↺ Subject Reset Karein?",
            message = "${existing?.name ?: "Is subject"} ki saari completed classes, revisions aur saved study time 0 par reset ho jayegi.",
            confirmLabel = "Haan, Reset Karein",
            isDestructive = true,
            onConfirm = {
                showResetConfirm = false
                onReset()
            },
            onDismiss = { showResetConfirm = false }
        )
        return
    }

    if (showDeleteConfirm && onDelete != null) {
        ConfirmActionDialog(
            title = "⚠️ Confirm Delete",
            message = "Kya aap waqai ${existing?.name ?: "is subject"} ko delete karna chahte hain?",
            confirmLabel = "Haan, Delete Karein",
            isDestructive = true,
            onConfirm = {
                showDeleteConfirm = false
                onDelete()
            },
            onDismiss = { showDeleteConfirm = false }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (existing == null) "➕ Naya Subject Add Karein" else "✏️ Edit: ${existing.name}",
                fontWeight = FontWeight.Bold,
                color = WarmPrimaryDark
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Subject Name") },
                    placeholder = { Text("e.g. Concrete Technology") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Priority", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("HIGH", "MEDIUM", "LOW").forEach { p ->
                        val selected = priority == p
                        OutlinedButton(
                            onClick = { priority = p },
                            colors = if (selected) {
                                ButtonDefaults.outlinedButtonColors(
                                    containerColor = WarmPrimary,
                                    contentColor = Color.White
                                )
                            } else ButtonDefaults.outlinedButtonColors(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(p, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                OutlinedTextField(
                    value = classesText,
                    onValueChange = { classesText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Total Classes") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (existing != null && onReset != null) {
                    OutlinedButton(
                        onClick = { showResetConfirm = true }
                    ) {
                        Text("↺ Reset", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (existing != null && onDelete != null) {
                    Button(
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = StatusDanger)
                    ) {
                        Text("🗑️")
                    }
                }
                Button(
                    onClick = {
                        val total = classesText.toIntOrNull()?.coerceIn(1, 500) ?: 10
                        if (name.isNotBlank()) {
                            onSave(name, priority, total)
                        }
                    }
                ) {
                    Text(if (existing == null) "Add" else "Save")
                }
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun SecurityLockDialog(
    title: String = "🔒 App Security Lock",
    subtitle: String = "Unlock karne ke liye 4-digit PIN dalein.",
    onVerify: (String) -> Boolean,
    onCancel: (() -> Unit)? = null
) {
    var pinInput by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = { onCancel?.invoke() }) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = WarmPrimaryDark)
                Spacer(Modifier.height(6.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { raw ->
                        val digitsOnly = raw.filter { it.isDigit() }.take(4)
                        pinInput = digitsOnly
                        showError = false
                    },
                    label = { Text("4-Digit Numeric PIN") },
                    placeholder = { Text("4 digit number dalein") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("security_pin_input")
                )
                if (showError) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Galat PIN! 4-digit PIN dobara dalein.",
                        color = StatusDanger,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    if (onCancel != null) {
                        OutlinedButton(onClick = onCancel) {
                            Text("Wapas")
                        }
                    }
                    Button(
                        onClick = {
                            if (pinInput.length != 4 || !onVerify(pinInput)) {
                                showError = true
                            }
                        },
                        enabled = pinInput.length == 4,
                        modifier = Modifier.testTag("security_unlock_button")
                    ) {
                        Text("🔓 Unlock")
                    }
                }
            }
        }
    }
}

@Composable
fun DateDetailDialog(
    dateStr: String,
    data: PlannerAppData,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🗓️ Roj Ki Detail — $dateStr", fontWeight = FontWeight.Bold, color = WarmPrimaryDark) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DateDetailContent(dateStr = dateStr, data = data)
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Band Karein")
            }
        }
    )
}

@Composable
fun DateDetailContent(
    dateStr: String,
    data: PlannerAppData
) {
    val daySecs = data.dailyStudySec[dateStr] ?: emptyMap()
    val hist = data.dailyHistory[dateStr] ?: DayHistory()
    val dayTasks = remember(dateStr, data) {
        data.dailyTasksByDate[dateStr]
            ?: if (dateStr == PlannerFormatting.todayIso()) {
                StudyTaskPlanner.ensureTasksForDate(data, dateStr).dailyTasksByDate[dateStr].orEmpty()
            } else {
                emptyList()
            }
    }
    val doneTasksCount = dayTasks.count { it.done }
    val totalDaySec = daySecs.values.sum()

    Surface(
        color = WarmNavBg,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "⏱️ Total Study Time ($dateStr): ${PlannerFormatting.formatHMS(totalDaySec)}",
            fontWeight = FontWeight.ExtraBold,
            fontSize = 13.sp,
            modifier = Modifier.padding(10.dp)
        )
    }

    // Daily Tasks breakdown in Study Day popup
    Surface(
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, WarmBorder),
        color = Color.White,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("date_detail_tasks_card")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "☑️ Daily Tasks",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = WarmPrimaryDark
                )
                if (dayTasks.isNotEmpty()) {
                    val allDone = doneTasksCount == dayTasks.size
                    Surface(
                        color = if (allDone) StatusSuccessBg else WarmNavPill,
                        shape = CircleShape
                    ) {
                        Text(
                            text = "$doneTasksCount / ${dayTasks.size} Done",
                            color = if (allDone) StatusSuccessText else WarmPrimaryDark,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (dayTasks.isEmpty()) {
                Text(
                    text = "Is date ke liye koi daily task record nahi hai.",
                    fontSize = 12.sp,
                    color = WarmMuted
                )
            } else {
                dayTasks.forEach { task ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (task.done) Color(0xFFF0FDF4) else Color(0xFFFFFAF5),
                        border = BorderStroke(
                            1.dp,
                            if (task.done) Color(0xFF86EFAC) else WarmBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (task.done) "✓" else "○",
                                    color = if (task.done) StatusSuccess else WarmPrimaryDark,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = task.title,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (task.done) StatusSuccessText else WarmText,
                                    textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None
                                )
                            }
                            Surface(
                                color = if (task.done) StatusSuccessBg else StatusWarningBg,
                                shape = CircleShape
                            ) {
                                Text(
                                    text = if (task.done) "Done" else "Pending",
                                    color = if (task.done) StatusSuccessText else StatusWarningText,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    Text(
        text = if (hist.completedLog.isNotEmpty()) {
            "✅ Completed Items: ${hist.completedLog.joinToString(", ")}"
        } else {
            "✅ Completed Items: Is date ka koi log nahi hai."
        },
        fontSize = 12.sp,
        color = if (hist.completedLog.isNotEmpty()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
    )

    val activeOrLogged = data.subjects.filter { sub ->
        val sec = daySecs[sub.id] ?: 0L
        val note = hist.smsComments[sub.id].orEmpty()
        sec > 0L || note.isNotBlank() || sub.isActiveOnDashboard
    }

    if (activeOrLogged.isEmpty()) {
        Text("Is date ke liye koi record nahi mila.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
        activeOrLogged.forEach { sub ->
            val sec = daySecs[sub.id] ?: 0L
            val note = hist.smsComments[sub.id].orEmpty()
            Surface(
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, WarmBorder),
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(sub.name, fontWeight = FontWeight.Bold, color = WarmPrimaryDark, fontSize = 13.sp)
                    Text(
                        "⏱️ Timer: ${PlannerFormatting.formatHMS(sec)} • 📚 Classes: ${sub.completedClassesCount()}/${sub.totalClasses}",
                        fontSize = 12.sp
                    )
                    if (note.isNotBlank()) {
                        Text("📝 Note: $note", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun WhatsAppReportPreviewDialog(
    initialReport: String,
    onShare: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var reportText by remember(initialReport) { mutableStateOf(initialReport) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("📤 Share Report WhatsApp", fontWeight = FontWeight.Bold, color = WarmPrimaryDark) },
        text = {
            OutlinedTextField(
                value = reportText,
                onValueChange = { reportText = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = 280.dp),
                textStyle = MaterialTheme.typography.bodySmall
            )
        },
        confirmButton = {
            Button(
                onClick = { onShare(reportText) },
                colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess)
            ) {
                Text("Confirm & Share")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun PhotoPreviewDialog(
    dataUrl: String,
    onChangePhoto: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val bmp = rememberDataUrlBitmap(dataUrl)
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("🖼️ Photo Preview", fontWeight = FontWeight.Bold, color = WarmPrimaryDark)
                Spacer(Modifier.height(10.dp))
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = "Full photo preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                } else {
                    Text("Image preview unavailable")
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (onChangePhoto != null) {
                        Button(onClick = onChangePhoto) {
                            Text("📷 DP Badlein")
                        }
                    }
                    TextButton(onClick = onDismiss) {
                        Text("Band Karein")
                    }
                }
            }
        }
    }
}

@Composable
fun IncomingCallDialog(
    signal: CallSignal,
    callerPhoto: String = "",
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    val isVideo = signal.mode == CallMode.VIDEO
    Dialog(onDismissRequest = {}) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = WaCallStageDark,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("incoming_call_dialog")
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isVideo) "📹 Incoming Video Call" else "📞 Incoming Voice Call",
                    color = StatusSuccess,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                UserAvatar(
                    photoDataUrl = callerPhoto,
                    size = 76.dp,
                    fallbackText = signal.caller.take(1).uppercase(),
                    backgroundColor = WaCallStageCard,
                    textColor = Color.White,
                    borderColor = StatusSuccess
                )
                Text(
                    text = signal.caller,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp
                )
                Text(
                    text = "🔔 Ringing...",
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onDecline,
                        colors = ButtonDefaults.buttonColors(containerColor = StatusDanger),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("incoming_call_decline_button")
                    ) {
                        Text("📵 Decline", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Button(
                        onClick = onAccept,
                        colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("incoming_call_accept_button")
                    ) {
                        Text("📞 Receive", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
