package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SecuritySettings
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.WarmBorder
import com.example.ui.theme.WarmMuted
import com.example.ui.theme.WarmPrimary
import com.example.ui.theme.WarmPrimaryDark

@Composable
fun CompactPasswordBar(
    security: SecuritySettings,
    onUpdateMyLoginPassword: (oldOrMaster: String, newPass: String) -> Boolean,
    onUpdateAppPin: (oldOrMasterPin: String, newPin: String) -> Boolean,
    onUpdateChatPin: (oldOrMasterPin: String, newPin: String) -> Boolean,
    onToggleChatLock: (enabled: Boolean, oldOrMasterPin: String) -> Boolean,
    onLockAppNow: () -> Unit
) {
    var showLoginPasswordDialog by remember { mutableStateOf(false) }
    var showAppPinDialog by remember { mutableStateOf(false) }
    var showChatPinDialog by remember { mutableStateOf(false) }

    // Single compact row card (does not take full screen, never shows master passwords)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, WarmBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("account_compact_password_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = { showLoginPasswordDialog = true },
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .testTag("compact_app_login_btn")
            ) {
                Text("🔑 App Login", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            OutlinedButton(
                onClick = { showAppPinDialog = true },
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .testTag("compact_app_lock_btn")
            ) {
                Text("🔒 App Lock", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            OutlinedButton(
                onClick = { showChatPinDialog = true },
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .testTag("compact_chat_lock_btn")
            ) {
                Text("💬 Chat Lock", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }

    if (showLoginPasswordDialog) {
        var oldPass by remember { mutableStateOf("") }
        var newPass by remember { mutableStateOf("") }
        var errorMsg by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showLoginPasswordDialog = false },
            title = { Text("🔑 App Login Password", fontWeight = FontWeight.Bold, color = WarmPrimaryDark) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Password badalne ke liye purana password dalein.",
                        fontSize = 12.sp,
                        color = WarmMuted
                    )
                    OutlinedTextField(
                        value = oldPass,
                        onValueChange = {
                            oldPass = it
                            errorMsg = null
                        },
                        label = { Text("Old Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("old_login_password_input")
                    )
                    OutlinedTextField(
                        value = newPass,
                        onValueChange = {
                            newPass = it
                            errorMsg = null
                        },
                        label = { Text("New Password (min 4 akshar)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_login_password_input")
                    )
                    if (!errorMsg.isNullOrBlank()) {
                        Text(errorMsg.orEmpty(), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = StatusDanger)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newPass.trim().length < 4) {
                            errorMsg = "Naya password kam se kam 4 akshar ka rakhein."
                        } else if (onUpdateMyLoginPassword(oldPass, newPass)) {
                            showLoginPasswordDialog = false
                        } else {
                            errorMsg = "Purana password galat hai."
                        }
                    },
                    enabled = oldPass.isNotBlank() && newPass.isNotBlank(),
                    modifier = Modifier.testTag("save_login_password_btn")
                ) {
                    Text("Change")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showLoginPasswordDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showAppPinDialog) {
        FourDigitPinChangeDialog(
            title = "🔒 App Lock (4-Digit)",
            subtitle = "Purana 4-digit PIN dalkar naya PIN set karein.",
            isLockActive = security.pin.length == 4 || security.lockOnStart,
            showLockNow = true,
            onLockNow = {
                showAppPinDialog = false
                onLockAppNow()
            },
            onSave = { oldPin, newPin ->
                onUpdateAppPin(oldPin, newPin)
            },
            onToggleOff = null,
            onDismiss = { showAppPinDialog = false }
        )
    }

    if (showChatPinDialog) {
        FourDigitPinChangeDialog(
            title = "💬 Chat Lock (4-Digit)",
            subtitle = if (security.lockChat) {
                "Chat Lock ON hai. Badalne ya band karne ke liye purana PIN dalein."
            } else {
                "Chat Lock OFF hai. 4-digit Chat PIN set karein ya Lock ON karein."
            },
            isLockActive = security.lockChat,
            showLockNow = !security.lockChat,
            lockNowLabel = "🔒 Lock ON Karein",
            onLockNow = {
                if (onToggleChatLock(true, "")) {
                    showChatPinDialog = false
                }
            },
            onSave = { oldPin, newPin ->
                onUpdateChatPin(oldPin, newPin)
            },
            onToggleOff = if (security.lockChat) {
                { oldPin -> onToggleChatLock(false, oldPin) }
            } else null,
            onDismiss = { showChatPinDialog = false }
        )
    }
}

@Composable
private fun FourDigitPinChangeDialog(
    title: String,
    subtitle: String,
    isLockActive: Boolean,
    showLockNow: Boolean,
    lockNowLabel: String = "🔒 App Abhi Lock Karein",
    onLockNow: () -> Unit,
    onSave: (oldPin: String, newPin: String) -> Boolean,
    onToggleOff: ((oldPin: String) -> Boolean)?,
    onDismiss: () -> Unit
) {
    var oldPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val oldValid = oldPin.length == 4
    val newValid = newPin.isEmpty() || newPin.length == 4

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold, color = WarmPrimaryDark) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(subtitle, fontSize = 12.sp, color = WarmMuted)

                if (showLockNow) {
                    Button(
                        onClick = onLockNow,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isLockActive) WarmPrimary else StatusSuccess
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(lockNowLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedTextField(
                    value = oldPin,
                    onValueChange = { raw ->
                        oldPin = raw.filter { it.isDigit() }.take(4)
                        errorMsg = null
                    },
                    label = { Text("Old 4-Digit PIN") },
                    placeholder = { Text("4 digit number") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("old_four_digit_pin_input")
                )

                OutlinedTextField(
                    value = newPin,
                    onValueChange = { raw ->
                        newPin = raw.filter { it.isDigit() }.take(4)
                        errorMsg = null
                    },
                    label = { Text("New 4-Digit PIN (Khali = Hatayein)") },
                    placeholder = { Text("4 digit number") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_four_digit_pin_input")
                )

                if (onToggleOff != null) {
                    OutlinedButton(
                        onClick = {
                            if (!oldValid) {
                                errorMsg = "Band karne ke liye purana 4-digit PIN dalein."
                            } else if (onToggleOff(oldPin)) {
                                onDismiss()
                            } else {
                                errorMsg = "Purana PIN galat hai."
                            }
                        },
                        enabled = oldValid,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("🔓 Lock OFF Karein", fontSize = 12.sp, color = StatusDanger)
                    }
                }

                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg.orEmpty(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = StatusDanger
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        !oldValid -> errorMsg = "Purana 4-digit PIN dalein."
                        !newValid -> errorMsg = "Naya PIN exact 4 digit ka dalein."
                        onSave(oldPin, newPin) -> onDismiss()
                        else -> errorMsg = "Purana PIN galat hai."
                    }
                },
                enabled = oldValid && newValid,
                modifier = Modifier.testTag("four_digit_pin_setup_save")
            ) {
                Text(if (newPin.isEmpty()) "PIN Hatayein" else "Save PIN")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
