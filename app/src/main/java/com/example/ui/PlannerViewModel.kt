package com.example.ui

import android.app.Application
import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AuthConfig
import com.example.data.AuthCredentials
import com.example.data.CallMode
import com.example.data.CallSignal
import com.example.data.CallSignalStatus
import com.example.data.ChatAttachment
import com.example.data.ChatMessage
import com.example.data.ChatNotification
import com.example.data.ChatReplyTarget
import com.example.data.ChatState
import com.example.data.DailyTaskItem
import com.example.data.DailyTaskTemplate
import com.example.data.DayHistory
import com.example.data.DefaultCivilData
import com.example.data.FirebaseRtdbClient
import com.example.data.MediaUriHelper
import com.example.data.NoteItem
import com.example.data.PlannerAppData
import com.example.data.PlannerFormatting
import com.example.data.PlannerJsonCodec
import com.example.data.PlannerStorage
import com.example.data.SecuritySettings
import com.example.data.StudyTaskPlanner
import com.example.data.SubjectItem
import com.example.data.UserProfile
import com.example.notifications.PlannerNotifier
import java.util.Calendar
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

enum class AppTab(val label: String) {
    DASHBOARD("Dashboard"),
    PLANNER("Planner"),
    STUDY_DAY("Study Day"),
    CHAT("Chat"),
    LOGIN("Login")
}

enum class PlannerFilter(val label: String) {
    ALL("All Subjects"),
    COMPLETED("Ho Gaye (Complete)"),
    NON_COMPLETED("Bache Hain (Non-Complete)")
}

enum class CloudSyncStatus {
    CONNECTING,
    SYNCED,
    SYNCING,
    ERROR
}

data class PlannerUiState(
    val currentUser: String? = null,
    val activeTab: AppTab = AppTab.DASHBOARD,
    val selectedDate: String = PlannerFormatting.todayIso(),
    val inspectedCalendarDate: String = PlannerFormatting.todayIso(),
    val calendarYear: Int = PlannerFormatting.istCalendar().get(Calendar.YEAR),
    val calendarMonth: Int = PlannerFormatting.istCalendar().get(Calendar.MONTH),
    val plannerData: PlannerAppData = DefaultCivilData.createUserState("Civil JE Aspirant"),
    val activeTimerSubId: String? = null,
    val timerDisplaySeconds: Long = 0L,
    val liveClockMillis: Long = System.currentTimeMillis(),
    val plannerFilter: PlannerFilter = PlannerFilter.ALL,
    val cloudSyncId: String = "civil_je_default_user",
    val cloudSyncStatus: CloudSyncStatus = CloudSyncStatus.CONNECTING,
    val isPinLocked: Boolean = false,
    val isChatUnlocked: Boolean = false,
    val authConfig: AuthConfig = AuthConfig(),
    val chatState: ChatState = ChatState(),
    val isPartnerOnline: Boolean = false,
    val partnerPhoto: String = "",
    val replyTarget: ChatReplyTarget? = null,
    val pendingAttachment: ChatAttachment? = null,
    val activeCallSignal: CallSignal? = null,
    val incomingCallSignal: CallSignal? = null,
    val callSeconds: Long = 0L,
    val isCallMuted: Boolean = false,
    val isCallCamOff: Boolean = false,
    val toastMessage: String? = null,
    val loginError: String? = null
)

class PlannerViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = PlannerStorage(application)
    private val rtdb = FirebaseRtdbClient()
    private val notifier = PlannerNotifier(application)
    private val deviceId = storage.getOrCreateDeviceId()

    private val _uiState = MutableStateFlow(
        PlannerUiState(
            cloudSyncId = storage.getCloudSyncId(),
            authConfig = storage.loadAuthConfig()
        )
    )
    val uiState: StateFlow<PlannerUiState> = _uiState.asStateFlow()

    private var syncJob: Job? = null
    private var debouncedPushJob: Job? = null
    private var knownMessageIds: Set<String> = emptySet()
    private var dismissedCallId: String? = null
    private var loggedCallSummaryId: String? = null
    private var lastActivityMillis: Long = System.currentTimeMillis()
    private var lastPersistedActivityMillis: Long = 0L

    init {
        applyOneTimeCleanResetIfNeeded()
        startClockTicker()
        viewModelScope.launch {
            runCatching { refreshAuthConfigFromCloud() }
        }
        val savedUser = storage.getActiveSessionUser()
        if (savedUser != null) {
            enterSession(savedUser)
        }
    }

    private fun applyOneTimeCleanResetIfNeeded() {
        if (storage.isInitialCleanResetDone()) return
        val now = System.currentTimeMillis()
        listOf(AuthCredentials.USER_RAHUL, AuthCredentials.USER_AKSHANSHI).forEach { user ->
            val existing = storage.loadUserPlanner(user)
            val reset = DefaultCivilData.resetStudyData(existing, resetAt = now)
            storage.saveUserPlanner(user, reset)
        }
        storage.saveChatState(ChatState(messages = emptyList(), clearedAt = now, updatedAt = now))
        storage.markInitialCleanResetDone()
    }

    fun recordUserActivity() {
        val state = _uiState.value
        if (state.currentUser == null || state.isPinLocked) return
        val now = System.currentTimeMillis()
        lastActivityMillis = now
        if (now - lastPersistedActivityMillis >= 10_000L) {
            lastPersistedActivityMillis = now
            storage.saveLastActivityAt(now)
        }
    }

    fun persistActivityTimestamp() {
        if (_uiState.value.currentUser != null && !_uiState.value.isPinLocked) {
            storage.saveLastActivityAt(lastActivityMillis)
        }
    }

    fun checkInactivityLock(nowMillis: Long = System.currentTimeMillis()) {
        val state = _uiState.value
        if (state.currentUser != null &&
            !state.isPinLocked &&
            state.activeCallSignal == null &&
            state.incomingCallSignal == null &&
            AuthCredentials.isInactivityTimedOut(lastActivityMillis, nowMillis)
        ) {
            _uiState.update { it.copy(isPinLocked = true, isChatUnlocked = false) }
        }
    }

    private fun startClockTicker() {
        viewModelScope.launch {
            var lastKnownToday = PlannerFormatting.todayIso()
            while (true) {
                val msIntoSecond = System.currentTimeMillis() % 1000L
                val sleepMs = (1000L - msIntoSecond + 15L).coerceIn(100L, 1015L)
                delay(sleepMs)
                val now = System.currentTimeMillis()
                val today = PlannerFormatting.todayIso(now)
                val rolledOver = today != lastKnownToday
                if (rolledOver) {
                    lastKnownToday = today
                }
                var timedOutRinging = false
                _uiState.update { state ->
                    val nextSelectedDate = if (rolledOver && state.currentUser != null) today else state.selectedDate
                    val nextData = if (state.currentUser != null && rolledOver) {
                        ensureTasksForDate(state.plannerData, today)
                    } else state.plannerData
                    val activeCall = state.activeCallSignal
                    if (activeCall != null &&
                        activeCall.status == CallSignalStatus.RINGING &&
                        activeCall.caller == state.currentUser &&
                        (now - activeCall.createdAt) >= 45_000L
                    ) {
                        timedOutRinging = true
                    }
                    val nextCallSeconds = if (activeCall?.status == CallSignalStatus.ACCEPTED) {
                        activeCall.connectedSeconds(now)
                    } else {
                        0L
                    }
                    state.copy(
                        selectedDate = nextSelectedDate,
                        liveClockMillis = now,
                        timerDisplaySeconds = nextData.timerSession.currentSeconds(now),
                        plannerData = nextData,
                        callSeconds = nextCallSeconds
                    )
                }
                if (timedOutRinging) {
                    stopCall(recordSummary = true)
                    showToast("📵 Partner ne call receive nahi ki")
                }
                checkInactivityLock(now)
            }
        }
    }

    private suspend fun refreshAuthConfigFromCloud(): AuthConfig {
        val local = storage.loadAuthConfig()
        val remote = rtdb.fetchAuthConfig().getOrNull()
        val resolved = if (remote != null && remote.updatedAt >= local.updatedAt) {
            storage.saveAuthConfig(remote)
            remote
        } else {
            local
        }
        _uiState.update { it.copy(authConfig = resolved) }
        return resolved
    }

    fun login(mobile: String, password: String) {
        val targetUser = AuthCredentials.resolveUserByMobile(mobile)
        if (targetUser == null) {
            _uiState.update { it.copy(loginError = "Galat mobile number ya password.") }
            return
        }
        val localConfig = _uiState.value.authConfig
        val immediateUser = AuthCredentials.authenticate(
            rawMobile = mobile,
            rawPassword = password,
            customUserPassword = localConfig.passwordFor(targetUser),
            masterLoginPassword = localConfig.masterPassword
        )
        if (immediateUser != null) {
            val now = System.currentTimeMillis()
            lastActivityMillis = now
            lastPersistedActivityMillis = now
            storage.saveLastActivityAt(now)
            storage.saveActiveSessionUser(immediateUser)
            enterSession(immediateUser, freshLogin = true)
            return
        }

        // Fallback: check cloud AuthConfig in case password was changed on another device
        viewModelScope.launch {
            val latestConfig = runCatching { refreshAuthConfigFromCloud() }.getOrDefault(localConfig)
            val remoteMatchedUser = AuthCredentials.authenticate(
                rawMobile = mobile,
                rawPassword = password,
                customUserPassword = latestConfig.passwordFor(targetUser),
                masterLoginPassword = latestConfig.masterPassword
            )
            if (remoteMatchedUser == null) {
                _uiState.update { it.copy(loginError = "Galat mobile number ya password.") }
            } else {
                val now = System.currentTimeMillis()
                lastActivityMillis = now
                lastPersistedActivityMillis = now
                storage.saveLastActivityAt(now)
                storage.saveActiveSessionUser(remoteMatchedUser)
                enterSession(remoteMatchedUser, freshLogin = true)
            }
        }
    }

    private fun enterSession(userName: String, freshLogin: Boolean = false) {
        val today = PlannerFormatting.todayIso()
        val now = System.currentTimeMillis()
        val savedLastActivity = storage.loadLastActivityAt()
        val inactivityTimedOut = !freshLogin && savedLastActivity > 0L &&
            AuthCredentials.isInactivityTimedOut(savedLastActivity, now)
        if (freshLogin || !inactivityTimedOut) {
            lastActivityMillis = now
            lastPersistedActivityMillis = now
            storage.saveLastActivityAt(now)
        } else {
            lastActivityMillis = savedLastActivity
        }

        val localPlanner = ensureTasksForDate(storage.loadUserPlanner(userName), today)
        val localChat = storage.loadChatState()
        knownMessageIds = localChat.messages.map { it.id }.toSet()
        dismissedCallId = null
        loggedCallSummaryId = null
        val defaultActiveSub = localPlanner.timerSession.subId
            ?: localPlanner.subjects.firstOrNull { it.isActiveOnDashboard }?.id
            ?: localPlanner.subjects.firstOrNull()?.id

        val cal = PlannerFormatting.istCalendar()
        val partner = AuthCredentials.partnerOf(userName)
        val cachedPartnerPhoto = storage.loadPartnerPhoto(partner)
        _uiState.update {
            it.copy(
                currentUser = userName,
                activeTab = AppTab.DASHBOARD,
                selectedDate = today,
                inspectedCalendarDate = today,
                calendarYear = cal.get(Calendar.YEAR),
                calendarMonth = cal.get(Calendar.MONTH),
                plannerData = localPlanner,
                activeTimerSubId = defaultActiveSub,
                timerDisplaySeconds = localPlanner.timerSession.currentSeconds(),
                isPinLocked = !freshLogin && (localPlanner.security.lockOnStart || inactivityTimedOut),
                isChatUnlocked = false,
                chatState = localChat,
                partnerPhoto = cachedPartnerPhoto,
                cloudSyncStatus = CloudSyncStatus.CONNECTING,
                loginError = null
            )
        }
        startCloudSyncLoop()
    }

    fun logout() {
        val user = _uiState.value.currentUser
        stopCall(recordSummary = false)
        notifier.stopTones()
        notifier.cancelIncomingCallNotification()
        syncJob?.cancel()
        debouncedPushJob?.cancel()
        knownMessageIds = emptySet()
        storage.saveActiveSessionUser(null)
        if (user != null) {
            viewModelScope.launch { rtdb.setChatPresence(user, deviceId, open = false) }
        }
        _uiState.update {
            PlannerUiState(
                cloudSyncId = storage.getCloudSyncId(),
                authConfig = storage.loadAuthConfig()
            )
        }
    }

    fun switchTab(tab: AppTab) {
        _uiState.update { state ->
            state.copy(
                activeTab = tab,
                isChatUnlocked = if (tab == AppTab.CHAT) state.isChatUnlocked else false
            )
        }
        val user = _uiState.value.currentUser ?: return
        val canReadChat = tab == AppTab.CHAT && (!_uiState.value.plannerData.security.lockChat || _uiState.value.isChatUnlocked)
        viewModelScope.launch {
            runCatching { rtdb.setChatPresence(user, deviceId, open = canReadChat) }
            if (canReadChat) {
                runCatching { syncChatOnce(markSeenIfInChat = true) }
            }
        }
    }

    fun openChatFromNotification() {
        if (_uiState.value.currentUser != null) {
            switchTab(AppTab.CHAT)
        }
    }

    private fun startCloudSyncLoop() {
        syncJob?.cancel()
        syncJob = viewModelScope.launch {
            val user = _uiState.value.currentUser ?: return@launch
            val syncId = _uiState.value.cloudSyncId
            val partner = AuthCredentials.partnerOf(user)
            runCatching { refreshAuthConfigFromCloud() }
            runCatching { pullPlannerFromCloud(syncId, user, notify = false) }
            runCatching { pullPartnerProfile(syncId, partner) }
            val initialCanReadChat = _uiState.value.activeTab == AppTab.CHAT &&
                (!_uiState.value.plannerData.security.lockChat || _uiState.value.isChatUnlocked)
            runCatching { syncChatOnce(markSeenIfInChat = initialCanReadChat) }
            runCatching { pollCallSignaling() }

            var tick = 0
            while (true) {
                delay(1000L)
                tick += 1
                val curState = _uiState.value
                val curUser = curState.currentUser ?: break
                runCatching { pollCallSignaling() }

                val canReadChat = curState.activeTab == AppTab.CHAT &&
                    (!curState.plannerData.security.lockChat || curState.isChatUnlocked)

                if (tick % 2 == 0) {
                    val curPartner = AuthCredentials.partnerOf(curUser)
                    runCatching { rtdb.setChatPresence(curUser, deviceId, open = canReadChat) }
                    runCatching {
                        rtdb.fetchPartnerPresence(curPartner).onSuccess { online ->
                            _uiState.update { it.copy(isPartnerOnline = online) }
                        }
                    }
                    runCatching { syncChatOnce(markSeenIfInChat = canReadChat) }
                }

                if (tick % 4 == 0) {
                    runCatching { pullPlannerFromCloud(curState.cloudSyncId, curUser, notify = false) }
                    runCatching { pullPartnerProfile(curState.cloudSyncId, AuthCredentials.partnerOf(curUser)) }
                    runCatching { refreshAuthConfigFromCloud() }
                }
            }
        }
    }

    private suspend fun pullPartnerProfile(syncId: String, partnerName: String) {
        rtdb.fetchUserProfile(syncId, partnerName).onSuccess { profile ->
            val photo = profile?.photo ?: ""
            storage.savePartnerPhoto(partnerName, photo)
            _uiState.update { it.copy(partnerPhoto = photo) }
        }
    }

    private suspend fun pollCallSignaling() {
        val state = _uiState.value
        val curUser = state.currentUser ?: return
        val partner = AuthCredentials.partnerOf(curUser)
        val remote = rtdb.fetchCallSignal().getOrNull()
        val now = System.currentTimeMillis()

        val active = state.activeCallSignal
        val incoming = state.incomingCallSignal

        // 1. Incoming RINGING call for current user
        if (remote != null &&
            remote.callee == curUser &&
            remote.status == CallSignalStatus.RINGING &&
            (now - remote.createdAt) in 0..60_000L &&
            dismissedCallId != remote.callId &&
            active?.callId != remote.callId
        ) {
            if (incoming?.callId != remote.callId) {
                _uiState.update { it.copy(incomingCallSignal = remote) }
                notifier.showIncomingCallNotification(remote)
                notifier.startIncomingRingtone()
            }
            return
        }

        // 2. Incoming call cancelled/ended before receiver answered
        if (incoming != null &&
            (remote == null || remote.callId != incoming.callId || remote.status != CallSignalStatus.RINGING)
        ) {
            notifier.stopTones()
            notifier.cancelIncomingCallNotification()
            _uiState.update { it.copy(incomingCallSignal = null) }
            if (remote?.callId == incoming.callId && remote.status == CallSignalStatus.MISSED) {
                showToast("📵 Missed call from ${incoming.caller}")
            }
        }

        // 3. Outgoing/Active call updates from partner
        if (active != null && remote != null && remote.callId == active.callId) {
            when {
                active.status == CallSignalStatus.RINGING && remote.status == CallSignalStatus.ACCEPTED -> {
                    notifier.stopTones()
                    _uiState.update {
                        it.copy(
                            activeCallSignal = remote,
                            callSeconds = remote.connectedSeconds(now)
                        )
                    }
                    showToast("✅ $partner ne call receive kar li!")
                }
                active.status == CallSignalStatus.RINGING && remote.status == CallSignalStatus.DECLINED -> {
                    notifier.stopTones()
                    _uiState.update {
                        it.copy(activeCallSignal = null, callSeconds = 0L, isCallMuted = false, isCallCamOff = false)
                    }
                    recordCallChatSummary(remote, "❌ Declined")
                    showToast("❌ $partner ne call decline kar di")
                }
                remote.status == CallSignalStatus.ENDED || remote.status == CallSignalStatus.MISSED -> {
                    notifier.stopTones()
                    notifier.cancelIncomingCallNotification()
                    val finalDur = if (active.status == CallSignalStatus.ACCEPTED) {
                        PlannerFormatting.formatCallDuration(active.connectedSeconds(now))
                    } else null
                    _uiState.update {
                        it.copy(activeCallSignal = null, callSeconds = 0L, isCallMuted = false, isCallCamOff = false)
                    }
                    if (finalDur != null) {
                        recordCallChatSummary(active, finalDur)
                    }
                    showToast("📵 Call khatam ho gayi")
                }
            }
        }
    }

    private suspend fun pullPlannerFromCloud(syncId: String, userName: String, notify: Boolean) {
        rtdb.fetchPlanner(syncId, userName).fold(
            onSuccess = { remote ->
                if (_uiState.value.currentUser != userName) return
                val local = _uiState.value.plannerData
                when {
                    remote == null -> {
                        val stamped = local.copy(updatedAt = System.currentTimeMillis())
                        storage.saveUserPlanner(userName, stamped)
                        rtdb.savePlanner(syncId, userName, stamped)
                        _uiState.update { it.copy(plannerData = stamped, cloudSyncStatus = CloudSyncStatus.SYNCED) }
                        if (notify) showToast("☁️ $userName ka data Cloud par save ho gaya")
                    }
                    local.plannerResetAt > remote.plannerResetAt -> {
                        val hydrated = ensureTasksForDate(local, _uiState.value.selectedDate)
                        storage.saveUserPlanner(userName, hydrated)
                        rtdb.savePlanner(syncId, userName, hydrated)
                        _uiState.update {
                            it.copy(
                                plannerData = hydrated,
                                activeTimerSubId = hydrated.timerSession.subId ?: hydrated.subjects.firstOrNull()?.id,
                                timerDisplaySeconds = hydrated.timerSession.currentSeconds(),
                                cloudSyncStatus = CloudSyncStatus.SYNCED
                            )
                        }
                        if (notify) showToast("☁️ Clean planner state cloud par sync ho gaya")
                    }
                    remote.plannerResetAt > local.plannerResetAt || remote.updatedAt >= local.updatedAt -> {
                        val hydrated = ensureTasksForDate(remote, _uiState.value.selectedDate)
                        storage.saveUserPlanner(userName, hydrated)
                        _uiState.update {
                            it.copy(
                                plannerData = hydrated,
                                activeTimerSubId = hydrated.timerSession.subId ?: hydrated.subjects.firstOrNull()?.id,
                                timerDisplaySeconds = hydrated.timerSession.currentSeconds(),
                                cloudSyncStatus = CloudSyncStatus.SYNCED
                            )
                        }
                        if (notify) showToast("☁️ $userName ka cloud data load ho gaya")
                    }
                    else -> {
                        _uiState.update { it.copy(cloudSyncStatus = CloudSyncStatus.SYNCED) }
                        if (notify) showToast("☁️ $userName ka local data up-to-date hai")
                    }
                }
            },
            onFailure = {
                if (_uiState.value.currentUser == userName) {
                    _uiState.update { it.copy(cloudSyncStatus = CloudSyncStatus.ERROR) }
                    if (notify) showToast("⚠️ Cloud load error (Internet check karein)")
                }
            }
        )
    }

    private suspend fun syncChatOnce(markSeenIfInChat: Boolean) {
        val user = _uiState.value.currentUser ?: return
        rtdb.fetchChat().onSuccess { remote ->
            val local = storage.loadChatState()
            var merged = if (remote != null) PlannerJsonCodec.mergeChatStates(local, remote) else local

            val freshIncoming = merged.messages.filter { m ->
                m.sender != user && !knownMessageIds.contains(m.id)
            }
            knownMessageIds = knownMessageIds + merged.messages.map { it.id }

            if (freshIncoming.isNotEmpty() && _uiState.value.activeTab != AppTab.CHAT) {
                val latest = freshIncoming.last()
                val preview = latest.summaryLabel()
                notifier.showChatMessageNotification(latest.sender, preview)
                showToast("💬 ${latest.sender}: $preview")
            }

            var changed = false
            if (markSeenIfInChat && _uiState.value.activeTab == AppTab.CHAT) {
                val updatedMsgs = merged.messages.map { m ->
                    if (m.sender != user && !m.seen) {
                        changed = true
                        m.copy(seen = true)
                    } else m
                }
                if (changed) {
                    merged = merged.copy(messages = updatedMsgs, updatedAt = System.currentTimeMillis())
                }
            }
            storage.saveChatState(merged)
            _uiState.update { it.copy(chatState = merged) }
            val cloudNeedsPush = remote == null ||
                local.clearedAt > remote.clearedAt ||
                changed ||
                merged.messages.size > remote.messages.size
            if (cloudNeedsPush) {
                rtdb.saveChat(merged)
            }
        }
    }

    private fun updatePlannerAndPersist(immediateCloud: Boolean = false, transform: (PlannerAppData) -> PlannerAppData) {
        val user = _uiState.value.currentUser ?: return
        val next = transform(_uiState.value.plannerData).copy(
            owner = user,
            updatedAt = System.currentTimeMillis()
        )
        storage.saveUserPlanner(user, next)
        _uiState.update {
            it.copy(
                plannerData = next,
                timerDisplaySeconds = next.timerSession.currentSeconds()
            )
        }
        debouncedPushJob?.cancel()
        debouncedPushJob = viewModelScope.launch {
            if (!immediateCloud) delay(650L)
            _uiState.update { it.copy(cloudSyncStatus = CloudSyncStatus.SYNCING) }
            val syncId = _uiState.value.cloudSyncId
            rtdb.savePlanner(syncId, user, next).fold(
                onSuccess = { _uiState.update { it.copy(cloudSyncStatus = CloudSyncStatus.SYNCED) } },
                onFailure = { _uiState.update { it.copy(cloudSyncStatus = CloudSyncStatus.ERROR) } }
            )
        }
    }

    private fun ensureTasksForDate(data: PlannerAppData, dateStr: String): PlannerAppData {
        return StudyTaskPlanner.ensureTasksForDate(data, dateStr)
    }

    fun selectDate(dateStr: String) {
        if (dateStr.isBlank()) return
        val updated = ensureTasksForDate(_uiState.value.plannerData, dateStr)
        _uiState.update {
            it.copy(
                selectedDate = dateStr,
                inspectedCalendarDate = dateStr,
                plannerData = updated
            )
        }
    }

    fun changeCalendarMonth(delta: Int) {
        val cal = PlannerFormatting.istCalendar().apply {
            set(Calendar.YEAR, _uiState.value.calendarYear)
            set(Calendar.MONTH, _uiState.value.calendarMonth)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, delta)
        }
        _uiState.update {
            it.copy(
                calendarYear = cal.get(Calendar.YEAR),
                calendarMonth = cal.get(Calendar.MONTH)
            )
        }
    }

    fun selectCalendarDate(dateStr: String) {
        _uiState.update { it.copy(inspectedCalendarDate = dateStr) }
    }

    // Timer Actions
    fun selectSubjectForTimer(subId: String) {
        val sub = _uiState.value.plannerData.subjects.find { it.id == subId } ?: return
        _uiState.update { it.copy(activeTimerSubId = sub.id) }
        val ts = _uiState.value.plannerData.timerSession
        if (!ts.running) {
            startTimer(sub.id)
        } else {
            updatePlannerAndPersist { data ->
                data.copy(timerSession = data.timerSession.copy(subId = sub.id))
            }
        }
    }

    fun startTimer(explicitSubId: String? = null) {
        val subId = explicitSubId ?: _uiState.value.activeTimerSubId
            ?: _uiState.value.plannerData.subjects.firstOrNull()?.id
        if (_uiState.value.plannerData.timerSession.running) return
        updatePlannerAndPersist { data ->
            data.copy(
                timerSession = data.timerSession.copy(
                    running = true,
                    startedAt = System.currentTimeMillis(),
                    subId = subId
                )
            )
        }
        _uiState.update { it.copy(activeTimerSubId = subId) }
    }

    fun pauseTimer() {
        val totalNow = _uiState.value.plannerData.timerSession.currentSeconds()
        updatePlannerAndPersist { data ->
            data.copy(
                timerSession = data.timerSession.copy(
                    running = false,
                    startedAt = null,
                    accumulatedSec = totalNow
                )
            )
        }
    }

    fun resetTimer() {
        updatePlannerAndPersist { data ->
            data.copy(
                timerSession = data.timerSession.copy(
                    running = false,
                    startedAt = null,
                    accumulatedSec = 0L
                )
            )
        }
        showToast("↺ Timer reset ho gaya")
    }

    fun saveStudyTime() {
        val state = _uiState.value
        val secToSave = state.plannerData.timerSession.currentSeconds()
        val targetSubId = state.activeTimerSubId
            ?: state.plannerData.timerSession.subId
            ?: state.plannerData.subjects.firstOrNull()?.id
        if (secToSave <= 0L || targetSubId == null) {
            showToast("⚠️ Pehle timer chalayein")
            return
        }
        val date = state.selectedDate
        updatePlannerAndPersist { data ->
            val dayMap = (data.dailyStudySec[date] ?: emptyMap()).toMutableMap()
            dayMap[targetSubId] = (dayMap[targetSubId] ?: 0L) + secToSave
            data.copy(
                dailyStudySec = data.dailyStudySec + (date to dayMap),
                timerSession = data.timerSession.copy(
                    running = false,
                    startedAt = null,
                    accumulatedSec = 0L
                )
            )
        }
        showToast("✅ ${PlannerFormatting.formatHMS(secToSave)} save ho gaya!")
    }

    fun updateTimerTargetHours(hours: Double) {
        val safeHrs = hours.coerceIn(0.5, 12.0)
        val subId = _uiState.value.activeTimerSubId ?: return
        updatePlannerAndPersist { data ->
            data.copy(
                subjects = data.subjects.map { s ->
                    if (s.id == subId) s.copy(targetHours = safeHrs) else s
                }
            )
        }
        showToast("✅ Target time $safeHrs hrs set ho gaya")
    }

    // Subject & Class Steps
    fun toggleCurrentClassStep(subId: String, stepIdx: Int) {
        val date = _uiState.value.selectedDate
        updatePlannerAndPersist { data ->
            val updatedSubjects = data.subjects.map { sub ->
                if (sub.id != subId) return@map sub
                val cIdx = sub.currentClassIdx.coerceIn(0, (sub.totalClasses - 1).coerceAtLeast(0))
                val steps = sub.classSteps.getOrNull(cIdx)?.toMutableList() ?: mutableListOf(false, false, false)
                val nextDone = !steps.getOrElse(stepIdx) { false }
                steps[stepIdx] = nextDone
                if (!nextDone) {
                    for (i in (stepIdx + 1) until 3) steps[i] = false
                }
                val newClassSteps = sub.classSteps.toMutableList().apply { set(cIdx, steps) }
                sub.copy(classSteps = newClassSteps)
            }
            val sub = updatedSubjects.find { it.id == subId }
            val cIdx = sub?.currentClassIdx ?: 0
            val steps = sub?.classSteps?.getOrNull(cIdx)
            val classComplete = sub != null && steps != null && steps[0] && steps[1] && steps[2]
            val newHistory = if (classComplete && sub != null) {
                val curHist = data.dailyHistory[date] ?: DayHistory()
                val label = "${sub.name} - Class #${cIdx + 1}"
                if (curHist.completedLog.contains(label)) data.dailyHistory
                else data.dailyHistory + (date to curHist.copy(completedLog = curHist.completedLog + label))
            } else data.dailyHistory

            val autoId = StudyTaskPlanner.autoTaskId(subId, cIdx + 1)
            val curDayTasks = data.dailyTasksByDate[date]
            val updatedTasksByDate = if (curDayTasks != null && curDayTasks.any { it.id == autoId }) {
                data.dailyTasksByDate + (date to curDayTasks.map { t ->
                    if (t.id == autoId) t.copy(done = classComplete) else t
                })
            } else {
                data.dailyTasksByDate
            }

            data.copy(
                subjects = updatedSubjects,
                dailyHistory = newHistory,
                dailyTasksByDate = updatedTasksByDate
            )
        }
        showToast("✅ Class step updated")
    }

    fun toggleRevisionTag(subId: String, revKey: String) {
        val date = _uiState.value.selectedDate
        updatePlannerAndPersist { data ->
            var becameDone = false
            var subName = ""
            val updatedSubs = data.subjects.map { sub ->
                if (sub.id != subId) sub else {
                    subName = sub.name
                    val nextVal = !(sub.revisions[revKey] ?: false)
                    becameDone = nextVal
                    sub.copy(revisions = sub.revisions + (revKey to nextVal))
                }
            }
            val nextHist = if (becameDone && subName.isNotBlank()) {
                val curHist = data.dailyHistory[date] ?: DayHistory()
                val entry = "$subName [$revKey Rev]"
                if (curHist.completedLog.contains(entry)) data.dailyHistory
                else data.dailyHistory + (date to curHist.copy(completedLog = curHist.completedLog + entry))
            } else data.dailyHistory
            data.copy(subjects = updatedSubs, dailyHistory = nextHist)
        }
        showToast("✅ $revKey revision updated")
    }

    fun toggleWeakTopic(subId: String) {
        updatePlannerAndPersist { data ->
            data.copy(
                subjects = data.subjects.map { s ->
                    if (s.id == subId) s.copy(weakTopic = !s.weakTopic) else s
                }
            )
        }
    }

    fun selectClassNumber(subId: String, classIdx: Int) {
        updatePlannerAndPersist { data ->
            data.copy(
                subjects = data.subjects.map { s ->
                    if (s.id == subId) s.copy(currentClassIdx = classIdx.coerceIn(0, s.totalClasses - 1)) else s
                }
            )
        }
        showToast("📘 Active: #${classIdx + 1}")
    }

    fun saveSubjectNote(subId: String, note: String) {
        val date = _uiState.value.selectedDate
        updatePlannerAndPersist { data ->
            val curHist = data.dailyHistory[date] ?: DayHistory()
            val updatedComments = curHist.smsComments + (subId to note.trim())
            data.copy(dailyHistory = data.dailyHistory + (date to curHist.copy(smsComments = updatedComments)))
        }
        showToast("📝 Note save ho gaya")
    }

    fun togglePlannerClassComplete(subId: String, classIdx: Int) {
        val date = _uiState.value.selectedDate
        updatePlannerAndPersist { data ->
            var markedComplete = false
            var subName = ""
            val updatedSubs = data.subjects.map { sub ->
                if (sub.id != subId) sub else {
                    subName = sub.name
                    val steps = sub.classSteps.getOrNull(classIdx) ?: listOf(false, false, false)
                    val currentlyDone = steps[0] && steps[1] && steps[2]
                    markedComplete = !currentlyDone
                    val nextList = sub.classSteps.toMutableList().apply {
                        set(classIdx, if (currentlyDone) listOf(false, false, false) else listOf(true, true, true))
                    }
                    sub.copy(classSteps = nextList)
                }
            }
            val nextHist = if (markedComplete && subName.isNotBlank()) {
                val curHist = data.dailyHistory[date] ?: DayHistory()
                val label = "$subName - Class #${classIdx + 1}"
                if (curHist.completedLog.contains(label)) data.dailyHistory
                else data.dailyHistory + (date to curHist.copy(completedLog = curHist.completedLog + label))
            } else data.dailyHistory
            val autoId = StudyTaskPlanner.autoTaskId(subId, classIdx + 1)
            val curDayTasks = data.dailyTasksByDate[date]
            val updatedTasksByDate = if (curDayTasks != null && curDayTasks.any { it.id == autoId }) {
                data.dailyTasksByDate + (date to curDayTasks.map { t ->
                    if (t.id == autoId) t.copy(done = markedComplete) else t
                })
            } else {
                data.dailyTasksByDate
            }
            data.copy(
                subjects = updatedSubs,
                dailyHistory = nextHist,
                dailyTasksByDate = updatedTasksByDate
            )
        }
        showToast("✅ Class #${classIdx + 1} updated")
    }

    fun toggleDashboardActive(subId: String) {
        val date = _uiState.value.selectedDate
        updatePlannerAndPersist { data ->
            var nowActive = false
            val updatedSubs = data.subjects.map { s ->
                if (s.id == subId) {
                    nowActive = !s.isActiveOnDashboard
                    s.copy(isActiveOnDashboard = nowActive)
                } else s
            }
            val base = if (nowActive) {
                ensureTasksForDate(data.copy(subjects = updatedSubs), date)
            } else {
                val prefix = "auto_cls_${subId}_"
                val curDayTasks = data.dailyTasksByDate[date]
                val nextMap = if (curDayTasks != null) {
                    data.dailyTasksByDate + (date to curDayTasks.filterNot { it.id.startsWith(prefix) && !it.done })
                } else {
                    data.dailyTasksByDate
                }
                data.copy(subjects = updatedSubs, dailyTasksByDate = nextMap)
            }
            base
        }
    }

    fun addSubject(name: String, priority: String, totalClasses: Int) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        val safeTotal = totalClasses.coerceIn(1, 500)
        val newSub = SubjectItem(
            id = "sub_${System.currentTimeMillis()}",
            name = trimmed,
            priority = priority.ifBlank { "HIGH" },
            isActiveOnDashboard = true,
            totalClasses = safeTotal,
            currentClassIdx = 0,
            targetHours = 2.0,
            classSteps = List(safeTotal) { listOf(false, false, false) }
        )
        val date = _uiState.value.selectedDate
        updatePlannerAndPersist { data ->
            ensureTasksForDate(data.copy(subjects = data.subjects + newSub), date)
        }
        _uiState.update { it.copy(activeTimerSubId = newSub.id) }
        showToast("✅ \"$trimmed\" add ho gaya")
    }

    fun editSubject(subId: String, name: String, priority: String, totalClasses: Int) {
        val trimmed = name.trim()
        val safeTotal = totalClasses.coerceIn(1, 500)
        updatePlannerAndPersist { data ->
            data.copy(
                subjects = data.subjects.map { sub ->
                    if (sub.id != subId) sub else {
                        val resizedSteps = List(safeTotal) { idx ->
                            sub.classSteps.getOrNull(idx) ?: listOf(false, false, false)
                        }
                        sub.copy(
                            name = trimmed.ifBlank { sub.name },
                            priority = priority.ifBlank { sub.priority },
                            totalClasses = safeTotal,
                            currentClassIdx = sub.currentClassIdx.coerceAtMost(safeTotal - 1),
                            classSteps = resizedSteps
                        )
                    }
                }
            )
        }
        showToast("✅ Subject update ho gaya")
    }

    fun deleteSubject(subId: String) {
        updatePlannerAndPersist { data ->
            val prefix = "auto_cls_${subId}_"
            val cleanedTasks = data.dailyTasksByDate.mapValues { (_, items) ->
                items.filterNot { it.id.startsWith(prefix) && !it.done }
            }
            data.copy(
                subjects = data.subjects.filterNot { it.id == subId },
                dailyTasksByDate = cleanedTasks
            )
        }
        if (_uiState.value.activeTimerSubId == subId) {
            _uiState.update { it.copy(activeTimerSubId = null) }
        }
        showToast("🗑️ Subject delete ho gaya")
    }

    fun resetSingleSubject(subId: String) {
        val date = _uiState.value.selectedDate
        updatePlannerAndPersist(immediateCloud = true) { data ->
            ensureTasksForDate(DefaultCivilData.resetSingleSubject(data, subId), date)
        }
        showToast("↺ Subject data reset ho gaya")
    }

    fun resetAllPlannerData() {
        val date = _uiState.value.selectedDate
        val now = System.currentTimeMillis()
        updatePlannerAndPersist(immediateCloud = true) { data ->
            ensureTasksForDate(DefaultCivilData.resetStudyData(data, resetAt = now), date)
        }
        val firstSubId = _uiState.value.plannerData.subjects.firstOrNull()?.id
        _uiState.update { it.copy(activeTimerSubId = firstSubId) }
        showToast("🔄 Planner 1 subject par reset ho gaya")
    }

    fun resetAllChatData() {
        val now = System.currentTimeMillis()
        val cleared = ChatState(
            messages = emptyList(),
            notifications = mapOf(
                AuthCredentials.USER_RAHUL to emptyList(),
                AuthCredentials.USER_AKSHANSHI to emptyList()
            ),
            clearedAt = now,
            updatedAt = now
        )
        knownMessageIds = emptySet()
        storage.saveChatState(cleared)
        _uiState.update {
            it.copy(
                chatState = cleared,
                replyTarget = null,
                pendingAttachment = null
            )
        }
        viewModelScope.launch {
            rtdb.saveChat(cleared)
        }
        showToast("🗑️ Chat history reset ho gayi")
    }

    fun setPlannerFilter(filter: PlannerFilter) {
        _uiState.update { it.copy(plannerFilter = filter) }
    }

    // Daily Tasks
    fun toggleDailyTask(taskId: String) {
        val date = _uiState.value.selectedDate
        updatePlannerAndPersist { data ->
            val ensured = ensureTasksForDate(data, date)
            var toggledTitle = ""
            var becameDone = false
            val updatedTasks = (ensured.dailyTasksByDate[date] ?: emptyList()).map { t ->
                if (t.id == taskId) {
                    becameDone = !t.done
                    toggledTitle = t.title
                    t.copy(done = becameDone)
                } else t
            }

            val parsedAuto = StudyTaskPlanner.parseAutoClassTask(taskId)
            var syncedSubjectLabel: String? = null
            val updatedSubjects = if (parsedAuto != null) {
                val (subId, classNum) = parsedAuto
                ensured.subjects.map { sub ->
                    if (sub.id != subId || classNum !in 1..sub.totalClasses) sub
                    else {
                        val idx = classNum - 1
                        if (becameDone) {
                            syncedSubjectLabel = "${sub.name} - Class #$classNum"
                        }
                        val nextSteps = sub.classSteps.toMutableList().apply {
                            set(idx, if (becameDone) listOf(true, true, true) else listOf(false, false, false))
                        }
                        sub.copy(classSteps = nextSteps)
                    }
                }
            } else {
                ensured.subjects
            }

            val nextHist = if (becameDone && toggledTitle.isNotBlank()) {
                val curHist = ensured.dailyHistory[date] ?: DayHistory()
                val newEntries = buildList {
                    add("Task Done: $toggledTitle")
                    syncedSubjectLabel?.let { add(it) }
                }.filterNot { curHist.completedLog.contains(it) }
                if (newEntries.isEmpty()) ensured.dailyHistory
                else ensured.dailyHistory + (date to curHist.copy(completedLog = curHist.completedLog + newEntries))
            } else ensured.dailyHistory

            ensured.copy(
                subjects = updatedSubjects,
                dailyTasksByDate = ensured.dailyTasksByDate + (date to updatedTasks),
                dailyHistory = nextHist
            )
        }
    }

    fun addDailyTask(title: String) {
        val trimmed = title.trim()
        if (trimmed.isBlank()) return
        val newId = "dt_${System.currentTimeMillis()}"
        val date = _uiState.value.selectedDate
        updatePlannerAndPersist { data ->
            val ensured = ensureTasksForDate(data, date)
            val updatedTemplates = ensured.dailyTaskTemplates + DailyTaskTemplate(newId, trimmed)
            val updatedDayTasks = (ensured.dailyTasksByDate[date] ?: emptyList()) + DailyTaskItem(newId, trimmed, false)
            ensured.copy(
                dailyTaskTemplates = updatedTemplates,
                dailyTasksByDate = ensured.dailyTasksByDate + (date to updatedDayTasks)
            )
        }
        showToast("✅ Daily task add ho gaya")
    }

    fun deleteDailyTask(taskId: String) {
        val date = _uiState.value.selectedDate
        updatePlannerAndPersist { data ->
            if (StudyTaskPlanner.isAutoClassTask(taskId)) {
                val curDay = data.dailyTasksByDate[date] ?: emptyList()
                val curDismissed = data.dismissedAutoTaskIdsByDate[date] ?: emptyList()
                val nextDismissed = if (curDismissed.contains(taskId)) curDismissed else curDismissed + taskId
                data.copy(
                    dailyTasksByDate = data.dailyTasksByDate + (date to curDay.filterNot { it.id == taskId }),
                    dismissedAutoTaskIdsByDate = data.dismissedAutoTaskIdsByDate + (date to nextDismissed)
                )
            } else {
                val updatedTemplates = data.dailyTaskTemplates.filterNot { it.id == taskId }
                val updatedMap = data.dailyTasksByDate.mapValues { (_, list) ->
                    list.filterNot { it.id == taskId }
                }
                data.copy(dailyTaskTemplates = updatedTemplates, dailyTasksByDate = updatedMap)
            }
        }
        showToast("🗑️ Task hataya gaya")
    }

    // Account, Profile, Security, Cloud & Backup
    fun updateExamTitle(title: String) {
        val trimmed = title.trim()
        if (trimmed.isBlank()) return
        updatePlannerAndPersist { it.copy(examTitle = trimmed) }
        showToast("✅ Exam heading update ho gayi")
    }

    fun updateProfile(name: String, photoDataUrl: String?) {
        val trimmed = name.trim()
        updatePlannerAndPersist(immediateCloud = true) { data ->
            data.copy(
                profile = UserProfile(
                    name = trimmed.ifBlank { data.profile.name },
                    photo = photoDataUrl ?: data.profile.photo
                )
            )
        }
        showToast("✅ Profile save ho gayi")
    }

    fun addUserNote(title: String, content: String, colorKey: String = "cream") {
        val cleanTitle = title.trim()
        val cleanContent = content.trim()
        if (cleanTitle.isBlank() && cleanContent.isBlank()) {
            showToast("⚠️ Note khali nahi ho sakta")
            return
        }
        val now = System.currentTimeMillis()
        val finalTitle = cleanTitle.ifBlank {
            cleanContent.lineSequence().firstOrNull()?.take(36)?.ifBlank { "Mera Vichar" } ?: "Mera Vichar"
        }
        val note = NoteItem(
            id = "note_${now}_${(100..999).random()}",
            title = finalTitle,
            content = cleanContent,
            colorKey = colorKey.ifBlank { "cream" },
            updatedAt = now
        )
        updatePlannerAndPersist { data ->
            val updated = (listOf(note) + data.notes).sortedByDescending { it.updatedAt }
            data.copy(notes = updated)
        }
        showToast("📝 Note save ho gaya")
    }

    fun updateUserNote(noteId: String, title: String, content: String, colorKey: String = "cream") {
        val cleanTitle = title.trim()
        val cleanContent = content.trim()
        if (cleanTitle.isBlank() && cleanContent.isBlank()) {
            showToast("⚠️ Note khali nahi ho sakta")
            return
        }
        val now = System.currentTimeMillis()
        val finalTitle = cleanTitle.ifBlank {
            cleanContent.lineSequence().firstOrNull()?.take(36)?.ifBlank { "Mera Vichar" } ?: "Mera Vichar"
        }
        updatePlannerAndPersist { data ->
            val updated = data.notes.map { n ->
                if (n.id == noteId) {
                    n.copy(
                        title = finalTitle,
                        content = cleanContent,
                        colorKey = colorKey.ifBlank { n.colorKey },
                        updatedAt = now
                    )
                } else n
            }.sortedByDescending { it.updatedAt }
            data.copy(notes = updated)
        }
        showToast("✅ Note update ho gaya")
    }

    fun deleteUserNote(noteId: String) {
        updatePlannerAndPersist { data ->
            data.copy(notes = data.notes.filterNot { it.id == noteId })
        }
        showToast("🗑️ Note delete ho gaya")
    }

    fun updateMyLoginPassword(oldOrMasterPassword: String, newPassword: String): Boolean {
        val user = _uiState.value.currentUser ?: return false
        val oldClean = oldOrMasterPassword.trim()
        val newClean = newPassword.trim()
        val cur = _uiState.value.authConfig
        val validOld = oldClean.isNotEmpty() &&
            (oldClean == cur.passwordFor(user) || oldClean == cur.masterPassword)
        if (!validOld) {
            showToast("❌ Old ya Master password galat hai")
            return false
        }
        if (newClean.length < 4) {
            showToast("⚠️ Naya password kam se kam 4 akshar ka rakhein")
            return false
        }
        val next = when (user) {
            AuthCredentials.USER_RAHUL -> cur.copy(rahulPassword = newClean, updatedAt = System.currentTimeMillis())
            AuthCredentials.USER_AKSHANSHI -> cur.copy(akshanshiPassword = newClean, updatedAt = System.currentTimeMillis())
            else -> return false
        }
        storage.saveAuthConfig(next)
        _uiState.update { it.copy(authConfig = next) }
        viewModelScope.launch { rtdb.saveAuthConfig(next) }
        showToast("✅ Login password change ho gaya")
        return true
    }

    fun updateSecurityPin(oldOrMasterPin: String, newPin: String): Boolean {
        val oldClean = oldOrMasterPin.filter { it.isDigit() }.take(4)
        val newClean = newPin.filter { it.isDigit() }.take(4)
        val curPin = _uiState.value.plannerData.security.pin
        val validOld = (curPin.length == 4 && oldClean == curPin) || oldClean == AuthCredentials.MASTER_PIN
        if (!validOld) {
            showToast("❌ Galat Old PIN")
            return false
        }
        if (newClean.isNotEmpty() && newClean.length != 4) {
            showToast("⚠️ Naya App Lock PIN exact 4 digit ka rakhein")
            return false
        }
        updatePlannerAndPersist(immediateCloud = true) { data ->
            data.copy(
                security = data.security.copy(
                    pin = newClean,
                    lockOnStart = newClean.isNotBlank()
                )
            )
        }
        showToast(if (newClean.length == 4) "🔒 4-Digit App Lock PIN set ho gaya" else "🔓 App Lock PIN hata diya gaya")
        return true
    }

    fun updateChatPin(oldOrMasterPin: String, newPin: String): Boolean {
        val oldClean = oldOrMasterPin.filter { it.isDigit() }.take(4)
        val newClean = newPin.filter { it.isDigit() }.take(4)
        val curChatPin = _uiState.value.plannerData.security.chatPin
        val validOld = (curChatPin.length == 4 && oldClean == curChatPin) || oldClean == AuthCredentials.MASTER_PIN
        if (!validOld) {
            showToast("❌ Galat Old PIN")
            return false
        }
        if (newClean.isNotEmpty() && newClean.length != 4) {
            showToast("⚠️ Naya Chat Lock PIN exact 4 digit ka rakhein")
            return false
        }
        updatePlannerAndPersist(immediateCloud = true) { data ->
            data.copy(
                security = data.security.copy(
                    chatPin = newClean,
                    lockChat = newClean.isNotBlank()
                )
            )
        }
        _uiState.update { it.copy(isChatUnlocked = newClean.isBlank()) }
        showToast(if (newClean.length == 4) "🔒 4-Digit Chat Lock PIN set ho gaya" else "🔓 Chat Lock hata diya gaya")
        return true
    }

    fun toggleChatLock(enabled: Boolean, oldOrMasterPin: String = ""): Boolean {
        if (!enabled) {
            val oldClean = oldOrMasterPin.filter { it.isDigit() }.take(4)
            val curChatPin = _uiState.value.plannerData.security.chatPin
            val validOld = (curChatPin.length == 4 && oldClean == curChatPin) || oldClean == AuthCredentials.MASTER_PIN
            if (!validOld) {
                showToast("❌ Chat Lock OFF karne ke liye Old PIN dalein")
                return false
            }
        }
        updatePlannerAndPersist(immediateCloud = true) { data ->
            data.copy(security = data.security.copy(lockChat = enabled))
        }
        _uiState.update { it.copy(isChatUnlocked = !enabled) }
        showToast(if (enabled) "🔒 Chat Lock ON ho gaya" else "🔓 Chat Lock OFF ho gaya")
        return true
    }

    fun lockNow() {
        updatePlannerAndPersist { data ->
            data.copy(security = data.security.copy(lockOnStart = true))
        }
        _uiState.update { it.copy(isPinLocked = true, isChatUnlocked = false) }
    }

    fun verifyPin(entered: String): Boolean {
        val clean = entered.filter { it.isDigit() }.take(4)
        val customPin = _uiState.value.plannerData.security.pin
        val ok = (customPin.length == 4 && clean == customPin) || clean == AuthCredentials.MASTER_PIN
        if (ok) {
            val now = System.currentTimeMillis()
            lastActivityMillis = now
            lastPersistedActivityMillis = now
            storage.saveLastActivityAt(now)
            _uiState.update { it.copy(isPinLocked = false) }
            showToast("🔓 App Unlocked")
        }
        return ok
    }

    fun verifyUnlockWithLoginPassword(password: String): Boolean {
        val user = _uiState.value.currentUser ?: return false
        val clean = password.trim()
        val cur = _uiState.value.authConfig
        val ok = clean.isNotEmpty() && (clean == cur.passwordFor(user) || clean == cur.masterPassword)
        if (ok) {
            val now = System.currentTimeMillis()
            lastActivityMillis = now
            lastPersistedActivityMillis = now
            storage.saveLastActivityAt(now)
            _uiState.update { it.copy(isPinLocked = false) }
            showToast("🔓 App Unlocked")
        }
        return ok
    }

    fun verifyChatPin(entered: String): Boolean {
        val clean = entered.filter { it.isDigit() }.take(4)
        val customChatPin = _uiState.value.plannerData.security.chatPin
        val ok = (customChatPin.length == 4 && clean == customChatPin) || clean == AuthCredentials.MASTER_PIN
        if (ok) {
            _uiState.update { it.copy(isChatUnlocked = true) }
            val user = _uiState.value.currentUser
            if (user != null) {
                viewModelScope.launch {
                    runCatching { rtdb.setChatPresence(user, deviceId, open = true) }
                    runCatching { syncChatOnce(markSeenIfInChat = true) }
                }
            }
            showToast("🔓 Chat Unlocked")
        }
        return ok
    }

    fun updateCloudSyncId(rawId: String) {
        val cleaned = storage.saveCloudSyncId(rawId)
        _uiState.update { it.copy(cloudSyncId = cleaned) }
        val user = _uiState.value.currentUser ?: return
        viewModelScope.launch { pullPlannerFromCloud(cleaned, user, notify = true) }
    }

    fun manualCloudPush() {
        val user = _uiState.value.currentUser ?: return
        updatePlannerAndPersist(immediateCloud = true) { it }
        showToast("⬆️ $user ka data Cloud par save ho raha hai")
    }

    fun manualCloudPull() {
        val user = _uiState.value.currentUser ?: return
        viewModelScope.launch { pullPlannerFromCloud(_uiState.value.cloudSyncId, user, notify = true) }
    }

    fun buildWhatsAppReportText(): String {
        val state = _uiState.value
        val dateStr = state.selectedDate
        val data = state.plannerData
        val daySecs = data.dailyStudySec[dateStr] ?: emptyMap()
        val hist = data.dailyHistory[dateStr] ?: DayHistory()
        val dayTasks = data.dailyTasksByDate[dateStr] ?: emptyList()
        val doneTasks = dayTasks.count { it.done }

        var totalSec = 0L
        val rows = mutableListOf<String>()
        data.subjects.forEach { sub ->
            val sec = daySecs[sub.id] ?: 0L
            totalSec += sec
            val doneC = sub.completedClassesCount()
            val note = hist.smsComments[sub.id].orEmpty().ifBlank { "-" }
            if (sec > 0L || note != "-" || sub.isActiveOnDashboard) {
                rows.add("• ${sub.name}: $doneC/${sub.totalClasses} classes | Timer: ${PlannerFormatting.formatHMS(sec)} | Note: $note")
            }
        }
        val completedLogText = if (hist.completedLog.isNotEmpty()) hist.completedLog.joinToString(", ") else "None"
        return buildList {
            add("*${data.examTitle}* (${state.currentUser.orEmpty()})")
            add("Date: *$dateStr*")
            add("Task Done Daily: *$doneTasks/${dayTasks.size}*")
            add("Total Study Time: *${PlannerFormatting.formatHMS(totalSec)}*")
            add("Completed Log: $completedLogText")
            add("")
            add("*Subjects Record:*")
            addAll(rows)
        }.joinToString("\n")
    }

    fun exportPlannerJsonString(): String = PlannerJsonCodec.plannerToJson(_uiState.value.plannerData).toString(2)

    fun importPlannerJsonString(rawJson: String) {
        val user = _uiState.value.currentUser ?: return
        runCatching {
            val parsedObj = JSONObject(rawJson)
            require(parsedObj.has("subjects"))
            val normalized = ensureTasksForDate(PlannerJsonCodec.plannerFromJson(parsedObj, user), _uiState.value.selectedDate)
            updatePlannerAndPersist(immediateCloud = true) { normalized }
            showToast("✅ Backup restore ho gaya")
        }.onFailure {
            showToast("❌ Invalid backup file")
        }
    }

    // Chat Actions
    fun setReplyTarget(msg: ChatMessage?) {
        _uiState.update {
            it.copy(
                replyTarget = msg?.let { m ->
                    ChatReplyTarget(m.id, m.sender, m.summaryLabel(), m.marked)
                }
            )
        }
    }

    fun clearPendingAttachment() {
        _uiState.update { it.copy(pendingAttachment = null) }
    }

    fun attachUri(contentResolver: ContentResolver, uri: Uri, kind: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    var fileName = when (kind) {
                        "video" -> "video.mp4"
                        "doc" -> "document"
                        else -> "photo.jpg"
                    }
                    var fileSize = 0L
                    runCatching {
                        contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                            if (cursor.moveToFirst()) {
                                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                                if (nameIdx >= 0) fileName = cursor.getString(nameIdx) ?: fileName
                                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                                    fileSize = cursor.getLong(sizeIdx)
                                }
                            }
                        }
                    }

                    val rawMime = contentResolver.getType(uri).orEmpty().trim()
                    val ext = fileName.substringAfterLast('.', "").lowercase()
                    val mime = when {
                        rawMime.isNotBlank() && rawMime != "application/octet-stream" -> rawMime
                        ext == "pdf" -> "application/pdf"
                        ext == "doc" -> "application/msword"
                        ext == "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                        ext == "xls" -> "application/vnd.ms-excel"
                        ext == "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                        ext == "ppt" -> "application/vnd.ms-powerpoint"
                        ext == "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
                        ext == "txt" -> "text/plain"
                        ext == "csv" -> "text/csv"
                        ext == "zip" -> "application/zip"
                        ext == "jpg" || ext == "jpeg" -> "image/jpeg"
                        ext == "png" -> "image/png"
                        ext == "webp" -> "image/webp"
                        ext == "mp4" -> "video/mp4"
                        rawMime.isNotBlank() -> rawMime
                        kind == "photo" -> "image/jpeg"
                        kind == "video" -> "video/mp4"
                        else -> "application/octet-stream"
                    }

                    val effectiveKind = when {
                        kind == "photo" || mime.startsWith("image/") -> "photo"
                        kind == "video" || mime.startsWith("video/") -> "video"
                        else -> "doc"
                    }

                    var finalMime = mime
                    val finalBytes = if (effectiveKind == "photo") {
                        val compressed = MediaUriHelper.decodeAndCompressImageUri(
                            contentResolver = contentResolver,
                            uri = uri,
                            maxDim = 1080,
                            jpegQuality = 80
                        )
                        if (compressed != null) {
                            finalMime = "image/jpeg"
                            if (!fileName.contains('.')) fileName = "$fileName.jpg"
                            compressed
                        } else {
                            val raw = MediaUriHelper.readUriBytesCapped(contentResolver, uri, 4 * 1024 * 1024)
                            if (raw.isEmpty()) error("UNREADABLE")
                            raw
                        }
                    } else {
                        val raw = MediaUriHelper.readUriBytesCapped(contentResolver, uri, 8 * 1024 * 1024)
                        if (raw.isEmpty()) error("UNREADABLE")
                        raw
                    }

                    val b64 = Base64.encodeToString(finalBytes, Base64.NO_WRAP)
                    ChatAttachment(
                        kind = effectiveKind,
                        name = fileName,
                        size = finalBytes.size.toLong().coerceAtLeast(if (effectiveKind == "doc" && fileSize > 0L) fileSize else 0L),
                        dataUrl = "data:$finalMime;base64,$b64"
                    )
                }
            }
            result.fold(
                onSuccess = { att ->
                    _uiState.update { it.copy(pendingAttachment = att) }
                    showToast("📎 Selected: ${att.name}")
                },
                onFailure = { err ->
                    val msg = err.message.orEmpty()
                    when {
                        msg.contains("TOO_LARGE") -> showToast("⚠️ File 8MB se chhoti chunein")
                        else -> showToast("⚠️ Mobile storage se file read nahi ho saki")
                    }
                }
            )
        }
    }

    fun sendChatMessage(rawText: String) {
        val user = _uiState.value.currentUser ?: return
        val text = rawText.trim()
        val att = _uiState.value.pendingAttachment
        if (text.isBlank() && att == null) return

        val now = Date()
        val msg = ChatMessage(
            id = "${now.time}_${(1000..9999).random()}",
            sender = user,
            text = text,
            attachment = att,
            replyTo = _uiState.value.replyTarget,
            time = PlannerFormatting.formatTimeHHmm(now),
            sentAt = now.time,
            marked = false,
            edited = false,
            seen = false
        )
        val partner = AuthCredentials.partnerOf(user)
        val preview = text.ifBlank {
            when (att?.kind) {
                "video" -> "🎥 Video bheja hai (${att.name})"
                "doc" -> "📄 Document bheja hai (${att.name})"
                else -> "📷 Ek photo bheji hai"
            }
        }
        val curChat = _uiState.value.chatState
        val partnerNotifs = listOf(
            ChatNotification(
                id = "${now.time}_${(100..999).random()}",
                text = "$user: \"$preview\"",
                time = msg.time
            )
        ) + (curChat.notifications[partner] ?: emptyList())

        val nextChat = curChat.copy(
            messages = curChat.messages + msg,
            notifications = curChat.notifications + (partner to partnerNotifs.take(50)),
            updatedAt = now.time
        )
        persistAndPushChat(nextChat)
        _uiState.update { it.copy(replyTarget = null, pendingAttachment = null) }
    }

    fun toggleMarkMessage(msgId: String) {
        val cur = _uiState.value.chatState
        var nowMarked = false
        val next = cur.copy(
            messages = cur.messages.map { m ->
                if (m.id == msgId) {
                    nowMarked = !m.marked
                    m.copy(marked = nowMarked)
                } else m
            },
            updatedAt = System.currentTimeMillis()
        )
        persistAndPushChat(next)
        showToast(if (nowMarked) "⭐ SMS mark ho gaya" else "☆ SMS unmark ho gaya")
    }

    fun editChatMessage(msgId: String, newText: String) {
        val user = _uiState.value.currentUser ?: return
        val trimmed = newText.trim()
        val cur = _uiState.value.chatState
        val target = cur.messages.find { it.id == msgId } ?: return
        if (target.sender != user || target.editRemainingMs() <= 0L) {
            showToast("⏱️ Edit ka 5 minute ka samay khatam ho gaya")
            return
        }
        val hasMedia = target.attachment != null || target.photo.isNotBlank()
        if (trimmed.isBlank() && !hasMedia) {
            showToast("⚠️ Khali message save nahi ho sakta")
            return
        }
        val next = cur.copy(
            messages = cur.messages.map { m ->
                if (m.id == msgId) {
                    m.copy(text = trimmed, edited = true, editedAt = PlannerFormatting.formatTimeHHmm())
                } else m
            },
            updatedAt = System.currentTimeMillis()
        )
        persistAndPushChat(next)
        showToast("✏️ Message edit & cloud sync ho gaya")
    }

    fun startCall(mode: CallMode) {
        val user = _uiState.value.currentUser ?: return
        if (_uiState.value.activeCallSignal != null || _uiState.value.incomingCallSignal != null) {
            showToast("⚠️ Ek call pehle se active hai")
            return
        }
        val partner = AuthCredentials.partnerOf(user)
        val now = System.currentTimeMillis()
        val signal = CallSignal(
            callId = "call_${now}_${(1000..9999).random()}",
            caller = user,
            callee = partner,
            mode = mode,
            status = CallSignalStatus.RINGING,
            createdAt = now,
            acceptedAt = 0L,
            updatedAt = now
        )
        _uiState.update {
            it.copy(
                activeCallSignal = signal,
                callSeconds = 0L,
                isCallMuted = false,
                isCallCamOff = false
            )
        }
        notifier.startOutgoingRingback(viewModelScope)
        viewModelScope.launch {
            rtdb.saveCallSignal(signal)
        }
        showToast(if (mode == CallMode.VIDEO) "📹 $partner ko Video Call ring ho rahi hai..." else "📞 $partner ko Voice Call ring ho rahi hai...")
    }

    fun acceptIncomingCall() {
        val incoming = _uiState.value.incomingCallSignal ?: return
        notifier.stopTones()
        notifier.cancelIncomingCallNotification()
        val now = System.currentTimeMillis()
        val accepted = incoming.copy(
            status = CallSignalStatus.ACCEPTED,
            acceptedAt = now,
            updatedAt = now
        )
        _uiState.update {
            it.copy(
                incomingCallSignal = null,
                activeCallSignal = accepted,
                activeTab = AppTab.CHAT,
                callSeconds = 0L,
                isCallMuted = false,
                isCallCamOff = false
            )
        }
        viewModelScope.launch {
            rtdb.saveCallSignal(accepted)
        }
        showToast("✅ Call connected")
    }

    fun declineIncomingCall() {
        val incoming = _uiState.value.incomingCallSignal ?: return
        notifier.stopTones()
        notifier.cancelIncomingCallNotification()
        dismissedCallId = incoming.callId
        _uiState.update { it.copy(incomingCallSignal = null) }
        val declined = incoming.copy(
            status = CallSignalStatus.DECLINED,
            updatedAt = System.currentTimeMillis()
        )
        viewModelScope.launch {
            rtdb.saveCallSignal(declined)
        }
    }

    fun toggleCallMute() {
        _uiState.update { it.copy(isCallMuted = !it.isCallMuted) }
    }

    fun toggleCallCam() {
        _uiState.update { it.copy(isCallCamOff = !it.isCallCamOff) }
    }

    fun stopCall(recordSummary: Boolean = true) {
        val active = _uiState.value.activeCallSignal
        notifier.stopTones()
        notifier.cancelIncomingCallNotification()

        val now = System.currentTimeMillis()
        val wasConnected = active?.status == CallSignalStatus.ACCEPTED
        val dur = if (wasConnected) {
            PlannerFormatting.formatCallDuration(active.connectedSeconds(now))
        } else null

        _uiState.update {
            it.copy(
                activeCallSignal = null,
                callSeconds = 0L,
                isCallMuted = false,
                isCallCamOff = false
            )
        }

        if (active != null) {
            val nextStatus = if (wasConnected) CallSignalStatus.ENDED else CallSignalStatus.MISSED
            val updated = active.copy(status = nextStatus, updatedAt = now)
            viewModelScope.launch {
                rtdb.saveCallSignal(updated)
            }
            if (recordSummary) {
                if (wasConnected && dur != null) {
                    recordCallChatSummary(active, dur)
                } else if (!wasConnected) {
                    recordCallChatSummary(active, "📵 Missed")
                }
            }
        }
    }

    private fun recordCallChatSummary(signal: CallSignal, detail: String) {
        val user = _uiState.value.currentUser ?: return
        if (loggedCallSummaryId == signal.callId) return
        loggedCallSummaryId = signal.callId

        val now = Date()
        val label = when {
            detail.startsWith("📵") || detail.startsWith("❌") -> {
                val typeName = if (signal.mode == CallMode.VIDEO) "Video Call" else "Voice Call"
                "$detail $typeName"
            }
            signal.mode == CallMode.VIDEO -> "📹 Video Call ($detail)"
            else -> "📞 Voice Call ($detail)"
        }
        val msgId = "call_${signal.callId}"
        val cur = _uiState.value.chatState
        if (cur.messages.any { it.id == msgId }) return

        val msg = ChatMessage(
            id = msgId,
            sender = signal.caller.ifBlank { user },
            text = label,
            time = PlannerFormatting.formatTimeHHmm(now),
            sentAt = now.time
        )
        knownMessageIds = knownMessageIds + msgId
        persistAndPushChat(cur.copy(messages = cur.messages + msg, updatedAt = now.time))
    }

    fun pushChatToCloudManual() {
        viewModelScope.launch {
            val cur = _uiState.value.chatState
            rtdb.saveChat(cur).fold(
                onSuccess = { showToast("☁️ Chat backup cloud mein save ho gaya (${cur.messages.size} msgs)") },
                onFailure = { showToast("⚠️ Cloud backup error") }
            )
        }
    }

    fun exportChatJsonString(): String = PlannerJsonCodec.chatToJson(_uiState.value.chatState).toString(2)

    fun importChatJsonString(rawJson: String) {
        runCatching {
            val imported = PlannerJsonCodec.chatFromJson(JSONObject(rawJson))
            val merged = PlannerJsonCodec.mergeChatStates(_uiState.value.chatState, imported)
            persistAndPushChat(merged)
            showToast("✅ Chat backup restore ho gaya")
        }.onFailure {
            showToast("❌ Invalid chat JSON file")
        }
    }

    private fun persistAndPushChat(nextChat: ChatState) {
        knownMessageIds = knownMessageIds + nextChat.messages.map { it.id }
        storage.saveChatState(nextChat)
        _uiState.update { it.copy(chatState = nextChat) }
        viewModelScope.launch {
            val remote = rtdb.fetchChat().getOrNull()
            val merged = if (remote != null) PlannerJsonCodec.mergeChatStates(nextChat, remote) else nextChat
            val stamped = merged.copy(updatedAt = System.currentTimeMillis())
            knownMessageIds = knownMessageIds + stamped.messages.map { it.id }
            storage.saveChatState(stamped)
            _uiState.update { it.copy(chatState = stamped) }
            rtdb.saveChat(stamped)
        }
    }

    fun showToast(msg: String) {
        _uiState.update { it.copy(toastMessage = msg) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        syncJob?.cancel()
        debouncedPushJob?.cancel()
        notifier.stopTones()
        notifier.cancelIncomingCallNotification()
    }
}
