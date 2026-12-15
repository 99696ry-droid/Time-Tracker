package com.example.ui.screens

import android.content.Intent
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AuthCredentials
import com.example.data.CallMode
import com.example.data.CallSignalStatus
import com.example.data.ChatAttachment
import com.example.data.ChatMessage
import com.example.data.PlannerFormatting
import com.example.ui.PlannerUiState
import com.example.ui.components.PhotoPreviewDialog
import com.example.ui.components.SimpleTextInputDialog
import com.example.ui.components.UserAvatar
import com.example.ui.components.rememberDataUrlBitmap
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.WaBlueTick
import com.example.ui.theme.WaCallStageCard
import com.example.ui.theme.WaCallStageDark
import com.example.ui.theme.WaIncomingBubble
import com.example.ui.theme.WaMarkedBorder
import com.example.ui.theme.WaMarkedBubble
import com.example.ui.theme.WaOutgoingBorder
import com.example.ui.theme.WaOutgoingBubble
import com.example.ui.theme.WaSubtleText
import com.example.ui.theme.WaTealHeader
import com.example.ui.theme.WaWallpaper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private val EMOJI_CHOICES = listOf(
    "😊", "😂", "❤️", "👍", "🙏", "🔥", "🎉", "📚",
    "✍️", "💪", "🤔", "😍", "😢", "✨", "💯", "🌹"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatScreen(
    state: PlannerUiState,
    onStartCall: (CallMode) -> Unit,
    onToggleMute: () -> Unit,
    onToggleCam: () -> Unit,
    onEndCall: () -> Unit,
    onSendMessage: (String) -> Unit,
    onReplyMessage: (ChatMessage) -> Unit,
    onClearReply: () -> Unit,
    onToggleMark: (String) -> Unit,
    onEditMessage: (String, String) -> Unit,
    onAttachUri: (android.content.ContentResolver, android.net.Uri, String) -> Unit,
    onClearAttachment: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUser = state.currentUser.orEmpty()
    val partnerName = AuthCredentials.partnerOf(currentUser)
    val messages = state.chatState.messages
    val listState = rememberLazyListState()

    var inputText by remember { mutableStateOf("") }
    var showEmojiPicker by remember { mutableStateOf(false) }
    var editingMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var previewPhotoUrl by remember { mutableStateOf<String?>(null) }
    var pendingSaveAttachment by remember { mutableStateOf<ChatAttachment?>(null) }

    var showPhotoSourceMenu by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onAttachUri(context.contentResolver, uri, "photo")
    }
    val storagePhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onAttachUri(context.contentResolver, uri, "photo")
    }
    val fallbackPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onAttachUri(context.contentResolver, uri, "photo")
    }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onAttachUri(context.contentResolver, uri, "video")
    }
    val storageVideoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onAttachUri(context.contentResolver, uri, "video")
    }
    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onAttachUri(context.contentResolver, uri, "doc")
    }
    val fallbackDocPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onAttachUri(context.contentResolver, uri, "doc")
    }
    val saveAttachmentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { destUri ->
        val att = pendingSaveAttachment
        pendingSaveAttachment = null
        if (destUri != null && att != null) {
            scope.launch(Dispatchers.IO) {
                runCatching {
                    val b64 = if (att.dataUrl.contains(",")) att.dataUrl.substringAfter(",") else att.dataUrl
                    val bytes = Base64.decode(b64, Base64.DEFAULT)
                    context.contentResolver.openOutputStream(destUri)?.use { it.write(bytes) }
                }.onSuccess {
                    onShowMessage("✅ File saved")
                }.onFailure {
                    onShowMessage("⚠️ File save nahi ho saki")
                }
            }
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WaWallpaper)
    ) {
        // Clean WhatsApp Header: ONLY partner avatar, name, online/offline status, Voice Call & Video Call
        Surface(
            color = WaTealHeader,
            shadowElevation = 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("whatsapp_chat_header")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    UserAvatar(
                        photoDataUrl = state.partnerPhoto,
                        size = 42.dp,
                        fallbackText = partnerName.take(1).uppercase(),
                        backgroundColor = Color.White.copy(alpha = 0.22f),
                        textColor = Color.White,
                        borderColor = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier
                            .clickable(enabled = state.partnerPhoto.isNotBlank()) {
                                previewPhotoUrl = state.partnerPhoto
                            }
                            .testTag("chat_partner_dp")
                    )
                    Column {
                        Text(
                            text = partnerName,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("chat_partner_name")
                        )
                        Text(
                            text = if (state.isPartnerOnline) "online" else "offline",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp,
                            modifier = Modifier.testTag("chat_partner_status")
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = { onStartCall(CallMode.VOICE) },
                        modifier = Modifier.size(48.dp).testTag("chat_voice_call_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Call,
                            contentDescription = "Voice Call",
                            tint = Color.White
                        )
                    }
                    IconButton(
                        onClick = { onStartCall(CallMode.VIDEO) },
                        modifier = Modifier.size(48.dp).testTag("chat_video_call_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Videocam,
                            contentDescription = "Video Call",
                            tint = Color.White
                        )
                    }
                }
            }
        }

        // Active Call Stage (Ringing before pickup -> Connected live timer after partner accepts)
        state.activeCallSignal?.let { callSig ->
            val mode = callSig.mode
            val isRinging = callSig.status == CallSignalStatus.RINGING
            Surface(
                color = WaCallStageDark,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp)
                    .testTag("call_stage_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (mode == CallMode.VIDEO) "📹 Video Call — $partnerName" else "📞 Voice Call — $partnerName",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Surface(
                        color = WaCallStageCard,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            UserAvatar(
                                photoDataUrl = state.partnerPhoto,
                                size = 56.dp,
                                fallbackText = partnerName.take(1).uppercase(),
                                backgroundColor = Color.White.copy(alpha = 0.16f),
                                textColor = Color.White,
                                borderColor = if (isRinging) Color(0xFFFACC15) else StatusSuccess
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = when {
                                    isRinging -> "🔔 Ringing $partnerName..."
                                    mode == CallMode.VIDEO && !state.isCallCamOff -> "🎥 Camera Active"
                                    else -> partnerName
                                },
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (isRinging) "Waiting for answer..." else PlannerFormatting.formatCallDuration(state.callSeconds),
                                color = if (isRinging) Color(0xFFFACC15) else StatusSuccess,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (isRinging) 14.sp else 18.sp,
                                modifier = Modifier.testTag("call_status_or_timer")
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (!isRinging) {
                            OutlinedButton(
                                onClick = onToggleMute,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                            ) {
                                Icon(
                                    imageVector = if (state.isCallMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                                    contentDescription = "Toggle Mute",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (state.isCallMuted) "Unmute" else "Mute", fontSize = 12.sp)
                            }
                            if (mode == CallMode.VIDEO) {
                                OutlinedButton(
                                    onClick = onToggleCam,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                                ) {
                                    Icon(
                                        imageVector = if (state.isCallCamOff) Icons.Filled.VideocamOff else Icons.Filled.Videocam,
                                        contentDescription = "Toggle Camera",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (state.isCallCamOff) "Cam On" else "Cam Off", fontSize = 12.sp)
                                }
                            }
                        }
                        Button(
                            onClick = onEndCall,
                            colors = ButtonDefaults.buttonColors(containerColor = StatusDanger),
                            modifier = Modifier.testTag("call_end_button")
                        ) {
                            Icon(Icons.Filled.CallEnd, contentDescription = "End Call", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isRinging) "Cancel" else "End", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Chat Stream
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillParentMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "💬 Abhi koi message nahi hai.\nNiche se message likhkar bhejein!",
                                fontSize = 13.sp,
                                color = WaSubtleText,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    WhatsAppMessageBubble(
                        msg = msg,
                        isMine = msg.sender == currentUser,
                        onReply = { onReplyMessage(msg) },
                        onToggleMark = { onToggleMark(msg.id) },
                        onEdit = { editingMessage = msg },
                        onOpenPhoto = { url -> previewPhotoUrl = url },
                        onSaveAttachment = { att ->
                            pendingSaveAttachment = att
                            saveAttachmentLauncher.launch(att.name.ifBlank { "attachment" })
                        }
                    )
                }
            }
        }

        // Reply Preview Strip
        state.replyTarget?.let { reply ->
            Surface(
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFD1D5DB)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Replying to ${reply.sender}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = WaTealHeader
                        )
                        Text(
                            text = reply.text,
                            fontSize = 12.sp,
                            color = WaSubtleText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onClearReply, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Cancel reply", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Pending Attachment Strip
        state.pendingAttachment?.let { att ->
            Surface(
                color = Color(0xFFF0FDF4),
                border = BorderStroke(1.dp, Color(0xFF86EFAC)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "📎 ${att.name} (${PlannerFormatting.formatFileSize(att.size)})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onClearAttachment, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Remove attachment", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Emoji Tray
        if (showEmojiPicker) {
            Surface(
                color = Color.White,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EMOJI_CHOICES.forEach { emoji ->
                        Text(
                            text = emoji,
                            fontSize = 22.sp,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { inputText += emoji }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // WhatsApp Bottom Composer Bar (always sits cleanly above IME keyboard)
        Surface(
            color = WaWallpaper,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .testTag("chat_composer_bar")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(24.dp),
                    shadowElevation = 1.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    ) {
                        IconButton(
                            onClick = { showEmojiPicker = !showEmojiPicker },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEmotions,
                                contentDescription = "Emoji",
                                tint = WaSubtleText
                            )
                        }

                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = { Text("Message", color = WaSubtleText, fontSize = 14.sp) },
                            maxLines = 4,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (inputText.isNotBlank() || state.pendingAttachment != null) {
                                        onSendMessage(inputText)
                                        inputText = ""
                                        showEmojiPicker = false
                                    }
                                }
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_message_input")
                        )

                        IconButton(
                            onClick = {
                                runCatching { docPicker.launch(arrayOf("*/*")) }
                                    .onFailure {
                                        runCatching { fallbackDocPicker.launch("*/*") }
                                            .onFailure { onShowMessage("⚠️ Storage picker open nahi ho saka") }
                                    }
                            },
                            modifier = Modifier.size(42.dp).testTag("chat_attach_doc_btn")
                        ) {
                            Icon(Icons.Filled.AttachFile, contentDescription = "Attach document from storage", tint = WaSubtleText)
                        }
                        Box {
                            IconButton(
                                onClick = { showPhotoSourceMenu = true },
                                modifier = Modifier.size(42.dp).testTag("chat_attach_photo_btn")
                            ) {
                                Icon(Icons.Filled.PhotoCamera, contentDescription = "Attach photo", tint = WaSubtleText)
                            }
                            DropdownMenu(
                                expanded = showPhotoSourceMenu,
                                onDismissRequest = { showPhotoSourceMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("🖼️ Gallery (Photo Picker)") },
                                    onClick = {
                                        showPhotoSourceMenu = false
                                        runCatching {
                                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        }.onFailure {
                                            runCatching { storagePhotoPicker.launch(arrayOf("image/*")) }
                                                .onFailure { fallbackPhotoPicker.launch("image/*") }
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("📁 Storage se Photo") },
                                    onClick = {
                                        showPhotoSourceMenu = false
                                        runCatching {
                                            storagePhotoPicker.launch(arrayOf("image/*"))
                                        }.onFailure {
                                            runCatching { fallbackPhotoPicker.launch("image/*") }
                                                .onFailure { onShowMessage("⚠️ Photo picker open nahi ho saka") }
                                        }
                                    }
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                runCatching {
                                    videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                }.onFailure {
                                    runCatching { storageVideoPicker.launch(arrayOf("video/*")) }
                                        .onFailure { onShowMessage("⚠️ Video picker open nahi ho saka") }
                                }
                            },
                            modifier = Modifier.size(42.dp).testTag("chat_attach_video_btn")
                        ) {
                            Icon(Icons.Filled.Videocam, contentDescription = "Attach video", tint = WaSubtleText)
                        }
                    }
                }

                IconButton(
                    onClick = {
                        if (inputText.isNotBlank() || state.pendingAttachment != null) {
                            onSendMessage(inputText)
                            inputText = ""
                            showEmojiPicker = false
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(WaTealHeader)
                        .testTag("chat_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send",
                        tint = Color.White
                    )
                }
            }
        }
    }

    editingMessage?.let { target ->
        SimpleTextInputDialog(
            title = "✏️ Edit Message",
            label = "Message",
            initialValue = target.text,
            confirmLabel = "Save",
            onConfirm = { newText ->
                onEditMessage(target.id, newText)
                editingMessage = null
            },
            onDismiss = { editingMessage = null }
        )
    }

    previewPhotoUrl?.let { url ->
        PhotoPreviewDialog(dataUrl = url, onDismiss = { previewPhotoUrl = null })
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun WhatsAppMessageBubble(
    msg: ChatMessage,
    isMine: Boolean,
    onReply: () -> Unit,
    onToggleMark: () -> Unit,
    onEdit: () -> Unit,
    onOpenPhoto: (String) -> Unit,
    onSaveAttachment: (ChatAttachment) -> Unit
) {
    var showActions by remember { mutableStateOf(false) }
    val bgColor = when {
        msg.marked -> WaMarkedBubble
        isMine -> WaOutgoingBubble
        else -> WaIncomingBubble
    }
    val borderColor = when {
        msg.marked -> WaMarkedBorder
        isMine -> WaOutgoingBorder
        else -> Color(0xFFE2E8F0)
    }
    val photoDataUrl = when {
        msg.attachment?.kind == "photo" -> msg.attachment.dataUrl
        msg.photo.isNotBlank() -> msg.photo
        else -> null
    }
    val canEdit = isMine && msg.editRemainingMs() > 0L

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        Surface(
            color = bgColor,
            shape = RoundedCornerShape(
                topStart = 12.dp,
                topEnd = 12.dp,
                bottomStart = if (isMine) 12.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 12.dp
            ),
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = 1.dp,
            modifier = Modifier
                .widthIn(min = 120.dp, max = 300.dp)
                .combinedClickable(
                    onClick = { showActions = !showActions },
                    onLongClick = { showActions = !showActions }
                )
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                if (!isMine) {
                    Text(
                        text = msg.sender,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = WaTealHeader
                    )
                    Spacer(Modifier.height(2.dp))
                }

                msg.replyTo?.let { rep ->
                    Surface(
                        color = Color.Black.copy(alpha = 0.05f),
                        shape = RoundedCornerShape(7.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                            Text(rep.sender, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = WaTealHeader)
                            Text(rep.text, fontSize = 11.sp, color = WaSubtleText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                if (photoDataUrl != null) {
                    val bmp = rememberDataUrlBitmap(photoDataUrl)
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = "Shared photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 200.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOpenPhoto(photoDataUrl) }
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                }

                if (msg.attachment != null && msg.attachment.kind != "photo") {
                    Surface(
                        color = Color.Black.copy(alpha = 0.06f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSaveAttachment(msg.attachment) }
                            .padding(bottom = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(if (msg.attachment.kind == "video") "🎥" else "📄", fontSize = 16.sp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(msg.attachment.name, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${PlannerFormatting.formatFileSize(msg.attachment.size)} • Tap to save", fontSize = 10.sp, color = WaSubtleText)
                            }
                        }
                    }
                }

                if (msg.text.isNotBlank()) {
                    Text(
                        text = msg.text,
                        fontSize = 14.sp,
                        color = Color(0xFF111B21)
                    )
                }

                Spacer(Modifier.height(3.dp))
                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (msg.marked) {
                        Text("⭐", fontSize = 10.sp)
                    }
                    if (msg.edited) {
                        Text("edited", fontSize = 10.sp, color = WaSubtleText)
                    }
                    Text(msg.time, fontSize = 10.sp, color = WaSubtleText)
                    if (isMine) {
                        Text(
                            text = if (msg.seen) "✓✓" else "✓",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (msg.seen) WaBlueTick else WaSubtleText
                        )
                    }
                }
            }
        }

        if (showActions) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 3.dp)
            ) {
                ActionChip("↩ Reply") {
                    onReply()
                    showActions = false
                }
                ActionChip(if (msg.marked) "☆ Unmark" else "⭐ Mark") {
                    onToggleMark()
                    showActions = false
                }
                if (canEdit) {
                    ActionChip("✏️ Edit") {
                        onEdit()
                        showActions = false
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionChip(label: String, onClick: () -> Unit) {
    Surface(
        color = Color.White,
        shape = CircleShape,
        border = BorderStroke(1.dp, Color(0xFFD1D5DB)),
        modifier = Modifier.clickable { onClick() }
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
