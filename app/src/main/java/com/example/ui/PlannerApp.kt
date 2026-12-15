package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.IncomingCallDialog
import com.example.ui.components.SecurityLockDialog
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.PlannerScreen
import com.example.ui.screens.StudyDayScreen
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.WarmBg
import com.example.ui.theme.WarmBorder
import com.example.ui.theme.WarmMuted
import com.example.ui.theme.WarmNavBg
import com.example.ui.theme.WarmNavPill
import com.example.ui.theme.WarmPrimaryDark

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlannerApp(
    openChatTrigger: Int = 0,
    viewModel: PlannerViewModel = viewModel()
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val imeVisible = WindowInsets.isImeVisible
    var askedNotifPerm by remember { mutableStateOf(false) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(state.currentUser) {
        if (state.currentUser != null &&
            !askedNotifPerm &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) {
            askedNotifPerm = true
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(openChatTrigger, state.currentUser) {
        if (openChatTrigger > 0 && state.currentUser != null) {
            viewModel.openChatFromNotification()
        }
    }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    if (state.currentUser != null && state.activeTab != AppTab.DASHBOARD && !state.isPinLocked) {
        BackHandler {
            val backTarget = if (state.activeTab == AppTab.CHAT) AppTab.LOGIN else AppTab.DASHBOARD
            viewModel.switchTab(backTarget)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (state.currentUser == null) {
            LoginScreen(
                errorMessage = state.loginError,
                onLogin = { mobile, password -> viewModel.login(mobile, password) }
            )
        } else if (state.isPinLocked) {
            // Completely opaque full-screen lock: ZERO app UI rendered in background
            FullScreenAppLockScreen(
                hasCustomPin = state.plannerData.security.pin.length == 4,
                onVerifyPin = viewModel::verifyPin,
                onVerifyLoginPassword = viewModel::verifyUnlockWithLoginPassword
            )
        } else {
            val currentUser = state.currentUser.orEmpty()
            val unreadChatCount = state.chatState.messages.count { it.sender != currentUser && !it.seen }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(WarmBg)
                    .systemBarsPadding()
                    .imePadding()
            ) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (state.activeTab) {
                        AppTab.DASHBOARD -> DashboardScreen(
                            state = state,
                            onEditExamTitle = viewModel::updateExamTitle,
                            onManualCloudPull = viewModel::manualCloudPull,
                            onPickDate = viewModel::selectDate,
                            onSelectSubjectTimer = viewModel::selectSubjectForTimer,
                            onStartTimer = { viewModel.startTimer() },
                            onPauseTimer = viewModel::pauseTimer,
                            onSaveStudyTime = viewModel::saveStudyTime,
                            onResetTimer = viewModel::resetTimer,
                            onUpdateTargetHours = viewModel::updateTimerTargetHours,
                            onEditSubject = viewModel::editSubject,
                            onResetSubject = viewModel::resetSingleSubject,
                            onDeleteSubject = viewModel::deleteSubject,
                            onToggleClassStep = viewModel::toggleCurrentClassStep,
                            onToggleRevision = viewModel::toggleRevisionTag,
                            onToggleWeak = viewModel::toggleWeakTopic,
                            onSelectClassNumber = viewModel::selectClassNumber,
                            onSaveSubjectNote = viewModel::saveSubjectNote,
                            onToggleDailyTask = viewModel::toggleDailyTask,
                            onAddDailyTask = viewModel::addDailyTask,
                            onDeleteDailyTask = viewModel::deleteDailyTask,
                            onLockApp = viewModel::lockNow,
                            onShowMessage = viewModel::showToast
                        )

                        AppTab.PLANNER -> PlannerScreen(
                            state = state,
                            onSetFilter = viewModel::setPlannerFilter,
                            onAddSubject = viewModel::addSubject,
                            onEditSubject = viewModel::editSubject,
                            onResetSubject = viewModel::resetSingleSubject,
                            onDeleteSubject = viewModel::deleteSubject,
                            onToggleDashboardActive = viewModel::toggleDashboardActive,
                            onTogglePlannerClassComplete = viewModel::togglePlannerClassComplete
                        )

                        AppTab.STUDY_DAY -> StudyDayScreen(
                            state = state,
                            onChangeMonth = viewModel::changeCalendarMonth,
                            onSelectCalendarDate = viewModel::selectCalendarDate
                        )

                        AppTab.CHAT -> {
                            if (state.plannerData.security.lockChat && !state.isChatUnlocked) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(WarmBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "🔒 Chat Locked",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = WarmPrimaryDark
                                    )
                                }
                            } else {
                                ChatScreen(
                                    state = state,
                                    onStartCall = viewModel::startCall,
                                    onToggleMute = viewModel::toggleCallMute,
                                    onToggleCam = viewModel::toggleCallCam,
                                    onEndCall = { viewModel.stopCall(recordSummary = true) },
                                    onSendMessage = viewModel::sendChatMessage,
                                    onReplyMessage = viewModel::setReplyTarget,
                                    onClearReply = { viewModel.setReplyTarget(null) },
                                    onToggleMark = viewModel::toggleMarkMessage,
                                    onEditMessage = viewModel::editChatMessage,
                                    onAttachUri = viewModel::attachUri,
                                    onClearAttachment = viewModel::clearPendingAttachment,
                                    onShowMessage = viewModel::showToast
                                )
                            }
                        }

                        AppTab.LOGIN -> AccountScreen(
                            state = state,
                            unreadChatCount = unreadChatCount,
                            onOpenChat = { viewModel.switchTab(AppTab.CHAT) },
                            onLogout = viewModel::logout,
                            onUpdateProfile = viewModel::updateProfile,
                            onUpdateMyLoginPassword = viewModel::updateMyLoginPassword,
                            onUpdateSecurityPin = viewModel::updateSecurityPin,
                            onUpdateChatPin = viewModel::updateChatPin,
                            onToggleChatLock = viewModel::toggleChatLock,
                            onLockNow = viewModel::lockNow,
                            onAddNote = viewModel::addUserNote,
                            onUpdateNote = viewModel::updateUserNote,
                            onDeleteNote = viewModel::deleteUserNote,
                            onUpdateSyncId = viewModel::updateCloudSyncId,
                            onManualCloudPush = viewModel::manualCloudPush,
                            onManualCloudPull = viewModel::manualCloudPull,
                            buildWhatsAppReportText = viewModel::buildWhatsAppReportText,
                            exportPlannerJson = viewModel::exportPlannerJsonString,
                            importPlannerJson = viewModel::importPlannerJsonString,
                            onPushChatCloud = viewModel::pushChatToCloudManual,
                            exportChatJson = viewModel::exportChatJsonString,
                            importChatJson = viewModel::importChatJsonString,
                            onResetPlannerData = viewModel::resetAllPlannerData,
                            onResetChatData = viewModel::resetAllChatData,
                            onShowMessage = viewModel::showToast
                        )
                    }
                }

                // Hide bottom nav while typing in Chat so keyboard never covers the WhatsApp input bar
                val hideBottomBarForChatIme = state.activeTab == AppTab.CHAT && imeVisible
                if (!hideBottomBarForChatIme) {
                    HorizontalDivider(color = WarmBorder)
                    PlannerBottomNavBar(
                        activeTab = state.activeTab,
                        unreadChatCount = unreadChatCount,
                        onSelectTab = viewModel::switchTab
                    )
                }
            }

            state.incomingCallSignal?.let { incoming ->
                IncomingCallDialog(
                    signal = incoming,
                    callerPhoto = state.partnerPhoto,
                    onAccept = viewModel::acceptIncomingCall,
                    onDecline = viewModel::declineIncomingCall
                )
            }
            if (state.activeTab == AppTab.CHAT && state.plannerData.security.lockChat && !state.isChatUnlocked) {
                SecurityLockDialog(
                    title = "💬 Chat Section Lock",
                    subtitle = "Chat kholne ke liye apna 4-digit Chat PIN dalein.",
                    onVerify = viewModel::verifyChatPin,
                    onCancel = { viewModel.switchTab(AppTab.LOGIN) }
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .systemBarsPadding()
                .imePadding()
                .padding(bottom = 70.dp, start = 12.dp, end = 12.dp)
        )
    }
}

@Composable
private fun PlannerBottomNavBar(
    activeTab: AppTab,
    unreadChatCount: Int,
    onSelectTab: (AppTab) -> Unit
) {
    Surface(
        color = WarmNavBg,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val navTabs = listOf(AppTab.DASHBOARD, AppTab.PLANNER, AppTab.STUDY_DAY, AppTab.LOGIN)
            navTabs.forEach { tab ->
                val selected = tab == activeTab || (tab == AppTab.LOGIN && activeTab == AppTab.CHAT)
                val icon: ImageVector = when (tab) {
                    AppTab.DASHBOARD -> Icons.Filled.Dashboard
                    AppTab.PLANNER -> Icons.AutoMirrored.Filled.MenuBook
                    AppTab.STUDY_DAY -> Icons.Filled.CalendarMonth
                    AppTab.CHAT -> Icons.AutoMirrored.Filled.Chat
                    AppTab.LOGIN -> Icons.Filled.AccountCircle
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) WarmNavPill else Color.Transparent)
                        .clickable { onSelectTab(tab) }
                        .padding(vertical = 6.dp, horizontal = 4.dp)
                        .testTag("nav_tab_${tab.name.lowercase()}")
                ) {
                    if (tab == AppTab.LOGIN && unreadChatCount > 0) {
                        BadgedBox(
                            badge = {
                                Badge(containerColor = StatusDanger, contentColor = Color.White) {
                                    Text(unreadChatCount.coerceAtMost(99).toString(), fontSize = 9.sp)
                                }
                            }
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = tab.label,
                                tint = if (selected) WarmPrimaryDark else WarmMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else {
                        Icon(
                            imageVector = icon,
                            contentDescription = tab.label,
                            tint = if (selected) WarmPrimaryDark else WarmMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = tab.label,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (selected) WarmPrimaryDark else WarmMuted,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun FullScreenAppLockScreen(
    hasCustomPin: Boolean,
    onVerifyPin: (String) -> Boolean,
    onVerifyLoginPassword: (String) -> Boolean
) {
    var useLoginPassword by remember { mutableStateOf(false) }
    var inputValue by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmBg)
            .systemBarsPadding()
            .imePadding()
            .padding(24.dp)
            .testTag("full_screen_app_lock"),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 400.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(WarmNavPill),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "App Locked",
                        tint = WarmPrimaryDark,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Text(
                    text = "App Locked",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = WarmPrimaryDark
                )

                Text(
                    text = if (useLoginPassword) {
                        "App kholne ke liye apna login password dalein."
                    } else {
                        "App kholne ke liye 4-digit App PIN dalein."
                    },
                    fontSize = 13.sp,
                    color = WarmMuted
                )

                OutlinedTextField(
                    value = inputValue,
                    onValueChange = { raw ->
                        inputValue = if (useLoginPassword) raw else raw.filter { it.isDigit() }.take(4)
                        showError = false
                    },
                    label = {
                        Text(if (useLoginPassword) "Login Password" else "4-Digit PIN")
                    },
                    placeholder = {
                        Text(if (useLoginPassword) "Password dalein" else "4 digit number")
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (useLoginPassword) KeyboardType.Password else KeyboardType.NumberPassword
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_lock_input")
                )

                if (showError) {
                    Text(
                        text = if (useLoginPassword) "Galat password! Dobara dalein." else "Galat 4-digit PIN! Dobara dalein.",
                        color = StatusDanger,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Button(
                    onClick = {
                        val ok = if (useLoginPassword) {
                            onVerifyLoginPassword(inputValue)
                        } else {
                            inputValue.length == 4 && onVerifyPin(inputValue)
                        }
                        if (!ok) showError = true
                    },
                    enabled = if (useLoginPassword) inputValue.isNotBlank() else inputValue.length == 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("app_lock_unlock_button")
                ) {
                    Text("🔓 Unlock Karein", fontWeight = FontWeight.Bold)
                }

                TextButton(
                    onClick = {
                        useLoginPassword = !useLoginPassword
                        inputValue = ""
                        showError = false
                    }
                ) {
                    Text(
                        text = if (useLoginPassword) "4-Digit PIN se kholein" else "Login Password se kholein",
                        fontSize = 12.sp,
                        color = WarmPrimaryDark
                    )
                }
            }
        }
    }
}
