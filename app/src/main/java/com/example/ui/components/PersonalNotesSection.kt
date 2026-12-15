package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.NoteItem
import com.example.data.PlannerFormatting
import com.example.ui.theme.NoteAmberBg
import com.example.ui.theme.NoteAmberBorder
import com.example.ui.theme.NoteCreamBg
import com.example.ui.theme.NoteCreamBorder
import com.example.ui.theme.NoteLavenderBg
import com.example.ui.theme.NoteLavenderBorder
import com.example.ui.theme.NoteMintBg
import com.example.ui.theme.NoteMintBorder
import com.example.ui.theme.NoteRoseBg
import com.example.ui.theme.NoteRoseBorder
import com.example.ui.theme.NoteSkyBg
import com.example.ui.theme.NoteSkyBorder
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.WarmBg
import com.example.ui.theme.WarmBorder
import com.example.ui.theme.WarmMuted
import com.example.ui.theme.WarmPrimary
import com.example.ui.theme.WarmPrimaryDark
import com.example.ui.theme.WarmText

private data class NoteColorOption(
    val key: String,
    val label: String,
    val bg: Color,
    val border: Color
)

private val NOTE_COLOR_OPTIONS = listOf(
    NoteColorOption("cream", "Cream", NoteCreamBg, NoteCreamBorder),
    NoteColorOption("rose", "Rose", NoteRoseBg, NoteRoseBorder),
    NoteColorOption("mint", "Mint", NoteMintBg, NoteMintBorder),
    NoteColorOption("sky", "Sky", NoteSkyBg, NoteSkyBorder),
    NoteColorOption("amber", "Amber", NoteAmberBg, NoteAmberBorder),
    NoteColorOption("lavender", "Lavender", NoteLavenderBg, NoteLavenderBorder)
)

private fun resolveNoteColor(colorKey: String): NoteColorOption {
    return NOTE_COLOR_OPTIONS.firstOrNull { it.key == colorKey } ?: NOTE_COLOR_OPTIONS.first()
}

@Composable
fun PersonalNotesCard(
    notes: List<NoteItem>,
    onAddNote: (title: String, content: String, colorKey: String) -> Unit,
    onUpdateNote: (id: String, title: String, content: String, colorKey: String) -> Unit,
    onDeleteNote: (id: String) -> Unit
) {
    var showComposer by remember { mutableStateOf(notes.isEmpty()) }
    var draftTitle by remember { mutableStateOf("") }
    var draftContent by remember { mutableStateOf("") }
    var draftColorKey by remember { mutableStateOf("cream") }
    var editingNote by remember { mutableStateOf<NoteItem?>(null) }
    var deletingNote by remember { mutableStateOf<NoteItem?>(null) }

    val orderedNotes = remember(notes) { notes.sortedByDescending { it.updatedAt } }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, WarmBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("account_notes_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.NoteAdd,
                        contentDescription = "Personal Notes",
                        tint = WarmPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Mere Vichar & Notes (${orderedNotes.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = WarmPrimaryDark
                        )
                        Text(
                            text = "Color ke saath apna vichar aur note likhein",
                            fontSize = 11.sp,
                            color = WarmMuted
                        )
                    }
                }

                Button(
                    onClick = { showComposer = !showComposer },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("add_note_button")
                ) {
                    Icon(
                        imageVector = if (showComposer) Icons.Filled.Close else Icons.Filled.Add,
                        contentDescription = if (showComposer) "Close New Note" else "New Note",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(
                        text = if (showComposer) "Band" else "New Note",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Inline New Note Composer (no emoji tray; color picker preserved)
            AnimatedVisibility(visible = showComposer) {
                val theme = resolveNoteColor(draftColorKey)
                Surface(
                    color = theme.bg,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, theme.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("inline_note_composer")
                ) {
                    NoteComposerBody(
                        title = draftTitle,
                        onTitleChange = { draftTitle = it },
                        content = draftContent,
                        onContentChange = { draftContent = it },
                        selectedColorKey = draftColorKey,
                        onSelectColor = { draftColorKey = it },
                        actionLabel = "Save Note",
                        onSave = {
                            onAddNote(draftTitle, draftContent, draftColorKey)
                            draftTitle = ""
                            draftContent = ""
                            draftColorKey = "cream"
                            showComposer = false
                        }
                    )
                }
            }

            // Saved Notes Stream (newest on top, older notes shift below)
            if (orderedNotes.isEmpty()) {
                Surface(
                    color = WarmBg,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, WarmBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = "No notes",
                            tint = WarmMuted,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "Abhi koi note ya vichar save nahi hai",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = WarmPrimaryDark
                        )
                        Text(
                            text = "Upar Title aur Notes likhkar 'Save Note' dabayein, aapka vichar yahan neeche dikhega.",
                            fontSize = 11.sp,
                            color = WarmMuted
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    orderedNotes.forEach { note ->
                        val noteTheme = resolveNoteColor(note.colorKey)
                        Surface(
                            color = noteTheme.bg,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.5.dp, noteTheme.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingNote = note }
                                .testTag("note_item_${note.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = note.title,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        color = WarmPrimaryDark,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { editingNote = note },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("edit_note_${note.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Edit,
                                                contentDescription = "Edit Note",
                                                tint = WarmPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { deletingNote = note },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("delete_note_${note.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Delete,
                                                contentDescription = "Delete Note",
                                                tint = StatusDanger,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                if (note.content.isNotBlank()) {
                                    Text(
                                        text = note.content,
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp,
                                        color = WarmText
                                    )
                                }

                                val stamp = PlannerFormatting.formatNoteTimestamp(note.updatedAt)
                                if (stamp.isNotBlank()) {
                                    Text(
                                        text = "Updated: $stamp IST",
                                        fontSize = 10.sp,
                                        color = WarmMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingNote?.let { note ->
        NoteEditorDialog(
            dialogTitle = "Note Edit Karein",
            initialTitle = note.title,
            initialContent = note.content,
            initialColorKey = note.colorKey,
            confirmLabel = "Update Note",
            onConfirm = { t, c, colorKey ->
                onUpdateNote(note.id, t, c, colorKey)
                editingNote = null
            },
            onDismiss = { editingNote = null }
        )
    }

    deletingNote?.let { note ->
        ConfirmActionDialog(
            title = "Note Delete Karein?",
            message = "\"${note.title}\" ko delete karna chahte hain?",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                onDeleteNote(note.id)
                deletingNote = null
            },
            onDismiss = { deletingNote = null }
        )
    }
}

@Composable
private fun NoteComposerBody(
    title: String,
    onTitleChange: (String) -> Unit,
    content: String,
    onContentChange: (String) -> Unit,
    selectedColorKey: String,
    onSelectColor: (String) -> Unit,
    actionLabel: String?,
    onSave: (() -> Unit)?
) {
    Column(
        modifier = Modifier.padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = onTitleChange,
            label = { Text("Title (Jaise: Aaj ka Vichar)") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White.copy(alpha = 0.85f),
                unfocusedContainerColor = Color.White.copy(alpha = 0.65f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("note_title_input")
        )

        OutlinedTextField(
            value = content,
            onValueChange = onContentChange,
            label = { Text("Notes / Apna vichar likhein...") },
            minLines = 3,
            maxLines = 6,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White.copy(alpha = 0.85f),
                unfocusedContainerColor = Color.White.copy(alpha = 0.65f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 104.dp)
                .testTag("note_content_input")
        )

        // Color swatches
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Note Color:",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = WarmMuted
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NOTE_COLOR_OPTIONS.forEach { option ->
                    val selected = option.key == selectedColorKey
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(option.bg)
                            .border(
                                width = if (selected) 2.5.dp else 1.5.dp,
                                color = if (selected) WarmPrimaryDark else option.border,
                                shape = CircleShape
                            )
                            .clickable { onSelectColor(option.key) }
                            .testTag("note_color_${option.key}"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "${option.label} selected",
                                tint = WarmPrimaryDark,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        if (actionLabel != null && onSave != null) {
            Button(
                onClick = onSave,
                enabled = title.isNotBlank() || content.isNotBlank(),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("save_note_button")
            ) {
                Text(actionLabel, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun NoteEditorDialog(
    dialogTitle: String,
    initialTitle: String,
    initialContent: String,
    initialColorKey: String,
    confirmLabel: String,
    onConfirm: (title: String, content: String, colorKey: String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember(initialTitle) { mutableStateOf(initialTitle) }
    var content by remember(initialContent) { mutableStateOf(initialContent) }
    var colorKey by remember(initialColorKey) { mutableStateOf(initialColorKey) }
    val theme = resolveNoteColor(colorKey)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = theme.bg,
        title = { Text(dialogTitle, fontWeight = FontWeight.Bold, color = WarmPrimaryDark) },
        text = {
            NoteComposerBody(
                title = title,
                onTitleChange = { title = it },
                content = content,
                onContentChange = { content = it },
                selectedColorKey = colorKey,
                onSelectColor = { colorKey = it },
                actionLabel = null,
                onSave = null
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, content, colorKey) },
                enabled = title.isNotBlank() || content.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = WarmPrimary),
                modifier = Modifier.testTag("dialog_save_note_button")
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
