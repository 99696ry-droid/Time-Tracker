package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MediaUriHelper
import com.example.data.PlannerFormatting
import com.example.ui.PlannerUiState
import com.example.ui.components.CompactPasswordBar
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.PersonalNotesCard
import com.example.ui.components.PhotoPreviewDialog
import com.example.ui.components.SimpleTextInputDialog
import com.example.ui.components.UserAvatar
import com.example.ui.components.WhatsAppReportPreviewDialog
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.WaTealHeader
import com.example.ui.theme.WarmBg
import com.example.ui.theme.WarmBorder
import com.example.ui.theme.WarmMuted
import com.example.ui.theme.WarmNavBg
import com.example.ui.theme.WarmPrimary
import com.example.ui.theme.WarmPrimaryDark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AccountScreen(
    state: PlannerUiState,
    unreadChatCount: Int,
    onOpenChat: () -> Unit,
    onLogout: () -> Unit,
    onUpdateProfile: (name: String, photoDataUrl: String?) -> Unit,
    onUpdateMyLoginPassword: (oldOrMaster: String, newPass: String) -> Boolean,
    onUpdateSecurityPin: (oldOrMasterPin: String, newPin: String) -> Boolean,
    onUpdateChatPin: (oldOrMasterPin: String, newPin: String) -> Boolean,
    onToggleChatLock: (enabled: Boolean, oldOrMasterPin: String) -> Boolean,
    onLockNow: () -> Unit,
    onAddNote: (title: String, content: String, colorKey: String) -> Unit,
    onUpdateNote: (id: String, title: String, content: String, colorKey: String) -> Unit,
    onDeleteNote: (id: String) -> Unit,
    onUpdateSyncId: (String) -> Unit,
    onManualCloudPush: () -> Unit,
    onManualCloudPull: () -> Unit,
    buildWhatsAppReportText: () -> String,
    exportPlannerJson: () -> String,
    importPlannerJson: (String) -> Unit,
    onPushChatCloud: () -> Unit,
    exportChatJson: () -> String,
    importChatJson: (String) -> Unit,
    onResetPlannerData: () -> Unit,
    onResetChatData: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showProfileDialog by remember { mutableStateOf(false) }
    var showProfilePhotoPreview by remember { mutableStateOf(false) }
    var showFirebaseDialog by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var showSyncIdDialog by remember { mutableStateOf(false) }
    var showWhatsAppDialog by remember { mutableStateOf(false) }
    var showRulesDialog by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }
    var showResetPlannerConfirm by remember { mutableStateOf(false) }
    var showResetChatConfirm by remember { mutableStateOf(false) }

    var tempPhotoUrl by remember { mutableStateOf<String?>(null) }

    fun handlePickedProfileUri(uri: Uri?) {
        if (uri == null) return
        scope.launch {
            val dataUrl = withContext(Dispatchers.IO) {
                runCatching {
                    MediaUriHelper.encodeImageUriAsDataUrl(
                        contentResolver = context.contentResolver,
                        uri = uri,
                        maxDim = 512,
                        jpegQuality = 82
                    )
                }.getOrNull()
            }
            if (dataUrl != null) {
                tempPhotoUrl = dataUrl
                onShowMessage("✅ DP photo chuni gayi, ab Save karein")
            } else {
                onShowMessage("⚠️ Photo load nahi ho saki")
            }
        }
    }

    val profilePhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        handlePickedProfileUri(uri)
    }
    val profileStoragePhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        handlePickedProfileUri(uri)
    }
    val profileFallbackPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        handlePickedProfileUri(uri)
    }

    fun launchStorageProfilePhotoPicker() {
        runCatching {
            profileStoragePhotoPicker.launch(arrayOf("image/*"))
        }.onFailure {
            runCatching { profileFallbackPhotoPicker.launch("image/*") }
                .onFailure { onShowMessage("⚠️ Photo picker open nahi ho saka") }
        }
    }

    fun launchGalleryProfilePhotoPicker() {
        runCatching {
            profilePhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }.onFailure {
            launchStorageProfilePhotoPicker()
        }
    }

    val exportPlannerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use {
                        it.write(exportPlannerJson().toByteArray(Charsets.UTF_8))
                    }
                }.onSuccess { onShowMessage("✅ Planner backup export ho gaya") }
                    .onFailure { onShowMessage("⚠️ Export fail ho gaya") }
            }
        }
    }

    val importPlannerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val raw = runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
                if (raw != null) {
                    launch(Dispatchers.Main) { importPlannerJson(raw) }
                } else {
                    onShowMessage("❌ Backup file read nahi hui")
                }
            }
        }
    }

    val exportChatLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use {
                        it.write(exportChatJson().toByteArray(Charsets.UTF_8))
                    }
                }.onSuccess { onShowMessage("✅ Chat JSON backup download ho gaya") }
                    .onFailure { onShowMessage("⚠️ Chat export fail ho gaya") }
            }
        }
    }

    val importChatLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val raw = runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
                if (raw != null) {
                    launch(Dispatchers.Main) { importChatJson(raw) }
                } else {
                    onShowMessage("❌ Chat backup file read nahi hui")
                }
            }
        }
    }

    val data = state.plannerData

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmBg),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile, Session & Logout Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, WarmBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    tempPhotoUrl = null
                                    showProfileDialog = true
                                }
                                .testTag("account_profile_edit_area")
                        ) {
                            UserAvatar(
                                photoDataUrl = data.profile.photo,
                                size = 56.dp,
                                fallbackText = state.currentUser.orEmpty().take(1).uppercase(),
                                borderColor = WarmPrimary,
                                modifier = Modifier
                                    .clickable {
                                        if (data.profile.photo.isNotBlank()) {
                                            showProfilePhotoPreview = true
                                        } else {
                                            tempPhotoUrl = null
                                            showProfileDialog = true
                                        }
                                    }
                                    .testTag("account_profile_avatar")
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = data.profile.name.ifBlank { state.currentUser.orEmpty() },
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        color = WarmPrimaryDark
                                    )
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = "Edit Profile",
                                        tint = WarmPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = "Logged in as ${state.currentUser.orEmpty()}",
                                    fontSize = 12.sp,
                                    color = WarmMuted
                                )
                                Text(
                                    text = "Tap profile to edit name & DP",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = WarmMuted
                                )
                            }
                        }

                        Button(
                            onClick = { showLogoutConfirm = true },
                            colors = ButtonDefaults.buttonColors(containerColor = StatusDanger),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("account_logout_button")
                        ) {
                            Text("🚪 Logout", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Single-line compact Password & Lock controls (App Login | App Lock | Chat Lock)
        item {
            CompactPasswordBar(
                security = data.security,
                onUpdateMyLoginPassword = onUpdateMyLoginPassword,
                onUpdateAppPin = onUpdateSecurityPin,
                onUpdateChatPin = onUpdateChatPin,
                onToggleChatLock = onToggleChatLock,
                onLockAppNow = onLockNow
            )
        }

        // Single-line compact Firebase | Backup | WhatsApp controls (uses minimal screen space)
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.dp, WarmBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("account_compact_sync_backup_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { showFirebaseDialog = true },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .testTag("compact_firebase_btn")
                    ) {
                        Text("☁️ Firebase", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    OutlinedButton(
                        onClick = { showBackupDialog = true },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .testTag("compact_backup_btn")
                    ) {
                        Text("💾 Backups", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    OutlinedButton(
                        onClick = { showWhatsAppDialog = true },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .testTag("compact_whatsapp_btn")
                    ) {
                        Text("📤 WhatsApp", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Chat Launcher Button right below compact utilities bar (DP & name hidden for privacy; opens Chat with Chat Lock)
        item {
            val isLocked = data.security.lockChat
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = WaTealHeader,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenChat() }
                    .testTag("account_open_chat_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "💬 Chat",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = Color.White,
                            maxLines = 1
                        )
                        Text(
                            text = if (isLocked) "🔒 Password protected • Tap to open" else "Tap to open chat & calls",
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (unreadChatCount > 0) {
                            Badge(containerColor = StatusDanger, contentColor = Color.White) {
                                Text(unreadChatCount.coerceAtMost(99).toString(), fontSize = 10.sp)
                            }
                        }
                        Surface(
                            color = Color.White.copy(alpha = 0.2f),
                            shape = CircleShape
                        ) {
                            Text(
                                text = if (isLocked) "🔒 Open" else "Open →",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        // Personal Notes Card (placed at bottom of Login tab as requested)
        item {
            PersonalNotesCard(
                notes = data.notes,
                onAddNote = onAddNote,
                onUpdateNote = onUpdateNote,
                onDeleteNote = onDeleteNote
            )
        }
    }

    if (showProfilePhotoPreview && data.profile.photo.isNotBlank()) {
        PhotoPreviewDialog(
            dataUrl = data.profile.photo,
            onChangePhoto = {
                showProfilePhotoPreview = false
                tempPhotoUrl = null
                showProfileDialog = true
            },
            onDismiss = { showProfilePhotoPreview = false }
        )
    }

    if (showProfileDialog) {
        var profileName by remember(data.profile.name) { mutableStateOf(data.profile.name) }
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            title = { Text("👤 Profile Edit Karein", fontWeight = FontWeight.Bold, color = WarmPrimaryDark) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    UserAvatar(photoDataUrl = tempPhotoUrl ?: data.profile.photo, size = 64.dp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { launchGalleryProfilePhotoPicker() },
                            modifier = Modifier.weight(1f).testTag("profile_pick_gallery_btn")
                        ) {
                            Text("📷 Gallery", fontSize = 12.sp, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { launchStorageProfilePhotoPicker() },
                            modifier = Modifier.weight(1f).testTag("profile_pick_storage_btn")
                        ) {
                            Text("📁 Storage", fontSize = 12.sp, maxLines = 1)
                        }
                    }
                    OutlinedTextField(
                        value = profileName,
                        onValueChange = { profileName = it },
                        label = { Text("Aapka Naam") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateProfile(profileName, tempPhotoUrl)
                    showProfileDialog = false
                }) {
                    Text("Save Profile")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showProfileDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showFirebaseDialog) {
        AlertDialog(
            onDismissRequest = { showFirebaseDialog = false },
            title = { Text("☁️ Firebase Cloud Sync", fontWeight = FontWeight.Bold, color = WarmPrimaryDark) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        color = WarmBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, WarmBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Active Sync ID", fontSize = 11.sp, color = WarmMuted)
                                Text(state.cloudSyncId, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = WarmPrimaryDark)
                            }
                            OutlinedButton(onClick = { showSyncIdDialog = true }) {
                                Text("Badlein", fontSize = 11.sp)
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onManualCloudPush, modifier = Modifier.weight(1f)) {
                            Text("⬆️ Save", fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = onManualCloudPull, modifier = Modifier.weight(1f)) {
                            Text("⬇️ Load", fontSize = 12.sp)
                        }
                    }
                    OutlinedButton(onClick = { showRulesDialog = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("⚙️ Database Rules Dekhein", fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showFirebaseDialog = false }) { Text("Band Karein") }
            }
        )
    }

    if (showBackupDialog) {
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            title = { Text("💾 Planner & Chat Backups", fontWeight = FontWeight.Bold, color = WarmPrimaryDark) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Planner Backup", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = WarmMuted)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { exportPlannerLauncher.launch("Civil_JE_Backup_${PlannerFormatting.todayIso()}.json") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("💾 Export", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = { importPlannerLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("📂 Restore", fontSize = 12.sp)
                        }
                    }
                    Text("💬 Chat Cloud & JSON Backup", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = WarmMuted)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onPushChatCloud, modifier = Modifier.weight(1f)) {
                            Text("☁️ Sync", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = { exportChatLauncher.launch("Civil_JE_Chat_Backup_${PlannerFormatting.todayIso()}.json") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("💾 Export", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = { importChatLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("📂 Import", fontSize = 11.sp)
                        }
                    }
                    Text("🔄 Saved Data Reset", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = StatusDanger)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                showBackupDialog = false
                                showResetPlannerConfirm = true
                            },
                            modifier = Modifier.weight(1f).testTag("reset_planner_data_button")
                        ) {
                            Text("🔄 Planner", fontSize = 11.sp, color = StatusDanger, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                showBackupDialog = false
                                showResetChatConfirm = true
                            },
                            modifier = Modifier.weight(1f).testTag("reset_chat_data_button")
                        ) {
                            Text("🗑️ Chat", fontSize = 11.sp, color = StatusDanger, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showBackupDialog = false }) { Text("Band Karein") }
            }
        )
    }

    if (showSyncIdDialog) {
        SimpleTextInputDialog(
            title = "☁️ Cloud Sync ID Badlein",
            label = "Sync ID",
            initialValue = state.cloudSyncId,
            confirmLabel = "Save & Load",
            onConfirm = {
                onUpdateSyncId(it)
                showSyncIdDialog = false
            },
            onDismiss = { showSyncIdDialog = false }
        )
    }

    if (showWhatsAppDialog) {
        WhatsAppReportPreviewDialog(
            initialReport = buildWhatsAppReportText(),
            onShare = { finalMsg ->
                showWhatsAppDialog = false
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/?text=${Uri.encode(finalMsg)}"))
                runCatching { context.startActivity(intent) }.onFailure {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, finalMsg)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share Study Report"))
                }
            },
            onDismiss = { showWhatsAppDialog = false }
        )
    }

    if (showRulesDialog) {
        AlertDialog(
            onDismissRequest = { showRulesDialog = false },
            title = { Text("⚙️ Firebase Realtime Database Rules", fontWeight = FontWeight.Bold, color = WarmPrimaryDark) },
            text = {
                Surface(color = WarmNavBg, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "{\n  \"rules\": {\n    \".read\": true,\n    \".write\": true\n  }\n}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showRulesDialog = false }) { Text("Samajh Gaya") }
            }
        )
    }

    if (showResetPlannerConfirm) {
        ConfirmActionDialog(
            title = "🔄 Planner Data Reset Karein?",
            message = "Saara saved study time, tasks, notes aur history clear ho kar Planner mein 1 fresh subject bachega.",
            confirmLabel = "Haan, Reset Karein",
            isDestructive = true,
            onConfirm = {
                showResetPlannerConfirm = false
                onResetPlannerData()
            },
            onDismiss = { showResetPlannerConfirm = false }
        )
    }

    if (showResetChatConfirm) {
        ConfirmActionDialog(
            title = "🗑️ Chat Reset Karein?",
            message = "Saari purani chat messages aur notifications dono devices se clear ho jayengi.",
            confirmLabel = "Haan, Reset Karein",
            isDestructive = true,
            onConfirm = {
                showResetChatConfirm = false
                onResetChatData()
            },
            onDismiss = { showResetChatConfirm = false }
        )
    }

    if (showLogoutConfirm) {
        ConfirmActionDialog(
            title = "🚪 Confirm Logout",
            message = "Kya aap is device se logout karna chahte hain? Doosre logged-in devices par iska koi asar nahi padega.",
            confirmLabel = "Haan, Logout Karein",
            isDestructive = true,
            onConfirm = {
                showLogoutConfirm = false
                onLogout()
            },
            onDismiss = { showLogoutConfirm = false }
        )
    }
}
