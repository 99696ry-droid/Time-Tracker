package com.example.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

object AuthCredentials {
    const val USER_AKSHANSHI = "Akshanshi Yadav"
    const val USER_RAHUL = "Rahul Yadav"
    const val DEFAULT_MASTER_LOGIN_PASSWORD = "Rahul&Akshanshi"
    const val MASTER_PIN = "0330"
    const val INACTIVITY_LOCK_TIMEOUT_MS = 5L * 60L * 1000L

    fun isInactivityTimedOut(
        lastActivityMillis: Long,
        nowMillis: Long,
        timeoutMs: Long = INACTIVITY_LOCK_TIMEOUT_MS
    ): Boolean {
        if (lastActivityMillis <= 0L) return false
        return (nowMillis - lastActivityMillis) >= timeoutMs
    }

    private data class CredentialEntry(val userName: String, val password: String)

    private val credentialsByMobile = mapOf(
        "7068433071" to CredentialEntry(USER_AKSHANSHI, "3071"),
        "9415251458" to CredentialEntry(USER_RAHUL, "0330")
    )

    fun normalizeMobile(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return when {
            digits.length == 12 && digits.startsWith("91") -> digits.drop(2)
            digits.length == 11 && digits.startsWith("0") -> digits.drop(1)
            else -> digits
        }
    }

    fun resolveUserByMobile(rawMobile: String): String? {
        return credentialsByMobile[normalizeMobile(rawMobile)]?.userName
    }

    fun defaultPasswordOf(userName: String): String {
        return when (userName) {
            USER_AKSHANSHI -> "3071"
            USER_RAHUL -> "0330"
            else -> ""
        }
    }

    fun authenticate(
        rawMobile: String,
        rawPassword: String,
        customUserPassword: String? = null,
        masterLoginPassword: String = DEFAULT_MASTER_LOGIN_PASSWORD
    ): String? {
        val mobile = normalizeMobile(rawMobile)
        val pass = rawPassword.trim()
        val entry = credentialsByMobile[mobile] ?: return null
        val personalPass = customUserPassword?.takeIf { it.isNotBlank() } ?: entry.password
        val masterPass = masterLoginPassword.ifBlank { DEFAULT_MASTER_LOGIN_PASSWORD }
        return if (pass == personalPass || pass == masterPass) entry.userName else null
    }

    fun partnerOf(userName: String): String {
        return if (userName == USER_RAHUL) USER_AKSHANSHI else USER_RAHUL
    }

    fun slugOf(userName: String): String {
        return userName.trim().lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "_").trim('_')
            .ifEmpty { "default" }
    }
}

data class AuthConfig(
    val rahulPassword: String = "0330",
    val akshanshiPassword: String = "3071",
    val masterPassword: String = AuthCredentials.DEFAULT_MASTER_LOGIN_PASSWORD,
    val updatedAt: Long = 0L
) {
    fun passwordFor(userName: String): String {
        return when (userName) {
            AuthCredentials.USER_RAHUL -> rahulPassword.ifBlank { "0330" }
            AuthCredentials.USER_AKSHANSHI -> akshanshiPassword.ifBlank { "3071" }
            else -> ""
        }
    }
}

data class UserProfile(
    val name: String = "Civil JE Aspirant",
    val photo: String = ""
)

data class SecuritySettings(
    val pin: String = "",
    val lockOnStart: Boolean = false,
    val chatPin: String = "",
    val lockChat: Boolean = false
)

data class SubjectItem(
    val id: String,
    val name: String,
    val priority: String = "HIGH",
    val isActiveOnDashboard: Boolean = false,
    val totalClasses: Int = 20,
    val currentClassIdx: Int = 0,
    val targetHours: Double = 2.0,
    val weakTopic: Boolean = false,
    val revisions: Map<String, Boolean> = mapOf("1d" to false, "3d" to false, "7d" to false, "15d" to false),
    val classSteps: List<List<Boolean>> = List(totalClasses) { listOf(false, false, false) }
) {
    fun completedClassesCount(): Int = classSteps.count { it.size >= 3 && it[0] && it[1] && it[2] }
    fun isFullyComplete(): Boolean = totalClasses > 0 && completedClassesCount() >= totalClasses
}

data class DailyTaskTemplate(
    val id: String,
    val title: String
)

data class DailyTaskItem(
    val id: String,
    val title: String,
    val done: Boolean = false
)

data class DayHistory(
    val smsComments: Map<String, String> = emptyMap(),
    val completedLog: List<String> = emptyList()
)

data class TimerSession(
    val running: Boolean = false,
    val startedAt: Long? = null,
    val accumulatedSec: Long = 0L,
    val subId: String? = null
) {
    fun currentSeconds(nowMillis: Long = System.currentTimeMillis()): Long {
        return if (running && startedAt != null) {
            (accumulatedSec + ((nowMillis - startedAt) / 1000L)).coerceAtLeast(0L)
        } else {
            accumulatedSec.coerceAtLeast(0L)
        }
    }
}

data class NoteItem(
    val id: String,
    val title: String,
    val content: String,
    val colorKey: String = "cream",
    val updatedAt: Long = 0L
)

data class PlannerAppData(
    val owner: String = "Civil JE Aspirant",
    val profile: UserProfile = UserProfile(),
    val security: SecuritySettings = SecuritySettings(),
    val examTitle: String = "🎯 SSC JE / RRB JE / State JE (Civil)",
    val subjects: List<SubjectItem> = DefaultCivilData.subjects(),
    val dailyStudySec: Map<String, Map<String, Long>> = emptyMap(),
    val dailyHistory: Map<String, DayHistory> = emptyMap(),
    val dailyTaskTemplates: List<DailyTaskTemplate> = DefaultCivilData.dailyTemplates(),
    val dailyTasksByDate: Map<String, List<DailyTaskItem>> = emptyMap(),
    val dismissedAutoTaskIdsByDate: Map<String, List<String>> = emptyMap(),
    val notes: List<NoteItem> = emptyList(),
    val timerSession: TimerSession = TimerSession(),
    val plannerResetAt: Long = 0L,
    val updatedAt: Long = 0L
)

data class ChatAttachment(
    val kind: String,
    val name: String,
    val size: Long,
    val dataUrl: String
)

data class ChatReplyTarget(
    val id: String,
    val sender: String,
    val text: String,
    val marked: Boolean = false
)

data class ChatMessage(
    val id: String,
    val sender: String,
    val text: String = "",
    val photo: String = "",
    val attachment: ChatAttachment? = null,
    val replyTo: ChatReplyTarget? = null,
    val time: String = "00:00",
    val sentAt: Long = 0L,
    val marked: Boolean = false,
    val edited: Boolean = false,
    val editedAt: String = "",
    val seen: Boolean = false
) {
    fun summaryLabel(): String {
        if (text.isNotBlank()) return text.trim()
        return when {
            attachment?.kind == "video" -> "🎥 ${attachment.name.ifBlank { "Video" }}"
            attachment?.kind == "doc" -> "📄 ${attachment.name.ifBlank { "Document" }}"
            attachment?.kind == "photo" || photo.isNotBlank() -> "📷 Photo"
            else -> "Message"
        }
    }

    fun editRemainingMs(nowMs: Long = System.currentTimeMillis()): Long {
        if (sentAt <= 0L) return 0L
        return (sentAt + 5L * 60L * 1000L - nowMs).coerceAtLeast(0L)
    }
}

data class ChatNotification(
    val id: String,
    val text: String,
    val time: String
)

data class ChatState(
    val messages: List<ChatMessage> = emptyList(),
    val notifications: Map<String, List<ChatNotification>> = mapOf(
        AuthCredentials.USER_RAHUL to emptyList(),
        AuthCredentials.USER_AKSHANSHI to emptyList()
    ),
    val clearedAt: Long = 0L,
    val updatedAt: Long = 0L
)

enum class CallMode(val wireValue: String) {
    VOICE("voice"),
    VIDEO("video");

    companion object {
        fun fromWire(value: String?): CallMode =
            if (value.equals("video", ignoreCase = true)) VIDEO else VOICE
    }
}

enum class CallSignalStatus(val wireValue: String) {
    RINGING("ringing"),
    ACCEPTED("accepted"),
    DECLINED("declined"),
    ENDED("ended"),
    MISSED("missed");

    companion object {
        fun fromWire(value: String?): CallSignalStatus =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: ENDED
    }
}

data class CallSignal(
    val callId: String = "",
    val caller: String = "",
    val callee: String = "",
    val mode: CallMode = CallMode.VOICE,
    val status: CallSignalStatus = CallSignalStatus.ENDED,
    val createdAt: Long = 0L,
    val acceptedAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    fun connectedSeconds(nowMillis: Long = System.currentTimeMillis()): Long {
        if (status != CallSignalStatus.ACCEPTED || acceptedAt <= 0L) return 0L
        return ((nowMillis - acceptedAt) / 1000L).coerceAtLeast(0L)
    }
}

object DefaultCivilData {
    fun subjects(): List<SubjectItem> = listOf(
        SubjectItem(
            id = "sub_1",
            name = "Subject 1",
            priority = "HIGH",
            isActiveOnDashboard = true,
            totalClasses = 10,
            currentClassIdx = 0,
            targetHours = 2.0,
            weakTopic = false,
            revisions = mapOf("1d" to false, "3d" to false, "7d" to false, "15d" to false),
            classSteps = List(10) { listOf(false, false, false) }
        )
    )

    fun dailyTemplates(): List<DailyTaskTemplate> = listOf(
        DailyTaskTemplate("dt_1", "Aaj ki Class Complete"),
        DailyTaskTemplate("dt_2", "Short Notes & Formula Revision"),
        DailyTaskTemplate("dt_3", "Practice Questions Solve")
    )

    fun createUserState(userName: String): PlannerAppData {
        val safeOwner = userName.ifBlank { "Civil JE Aspirant" }
        return PlannerAppData(
            owner = safeOwner,
            profile = UserProfile(name = safeOwner, photo = ""),
            security = SecuritySettings(pin = "", lockOnStart = false),
            examTitle = "🎯 Study Tracker",
            subjects = subjects(),
            dailyTaskTemplates = dailyTemplates(),
            plannerResetAt = 0L,
            updatedAt = 0L
        )
    }

    fun resetStudyData(existing: PlannerAppData, resetAt: Long = System.currentTimeMillis()): PlannerAppData {
        return existing.copy(
            subjects = subjects(),
            dailyStudySec = emptyMap(),
            dailyHistory = emptyMap(),
            dailyTaskTemplates = dailyTemplates(),
            dailyTasksByDate = emptyMap(),
            dismissedAutoTaskIdsByDate = emptyMap(),
            notes = emptyList(),
            timerSession = TimerSession(),
            plannerResetAt = resetAt,
            updatedAt = resetAt
        )
    }

    fun resetSingleSubject(existing: PlannerAppData, subId: String): PlannerAppData {
        val nextSubjects = existing.subjects.map { sub ->
            if (sub.id != subId) sub else {
                sub.copy(
                    currentClassIdx = 0,
                    weakTopic = false,
                    revisions = mapOf("1d" to false, "3d" to false, "7d" to false, "15d" to false),
                    classSteps = List(sub.totalClasses) { listOf(false, false, false) }
                )
            }
        }
        val nextDailyStudySec = existing.dailyStudySec.mapValues { (_, subMap) ->
            subMap - subId
        }.filterValues { it.isNotEmpty() }

        val targetName = existing.subjects.find { it.id == subId }?.name.orEmpty()
        val nextDailyHistory = existing.dailyHistory.mapValues { (_, hist) ->
            val filteredComments = hist.smsComments - subId
            val filteredLog = if (targetName.isBlank()) {
                hist.completedLog
            } else {
                hist.completedLog.filterNot { it.startsWith("$targetName - ") || it.startsWith("$targetName [") }
            }
            hist.copy(smsComments = filteredComments, completedLog = filteredLog)
        }

        val prefix = "auto_cls_${subId}_"
        val nextDailyTasks = existing.dailyTasksByDate.mapValues { (_, items) ->
            items.filterNot { it.id.startsWith(prefix) }
        }
        val nextDismissed = existing.dismissedAutoTaskIdsByDate.mapValues { (_, ids) ->
            ids.filterNot { it.startsWith(prefix) }
        }.filterValues { it.isNotEmpty() }

        val nextTimer = if (existing.timerSession.subId == subId) {
            TimerSession(subId = subId)
        } else {
            existing.timerSession
        }

        return existing.copy(
            subjects = nextSubjects,
            dailyStudySec = nextDailyStudySec,
            dailyHistory = nextDailyHistory,
            dailyTasksByDate = nextDailyTasks,
            dismissedAutoTaskIdsByDate = nextDismissed,
            timerSession = nextTimer
        )
    }
}

object PlannerFormatting {
    val IST_TIMEZONE: java.util.TimeZone = java.util.TimeZone.getTimeZone("Asia/Kolkata")
    private val IN_LOCALE: Locale = Locale.forLanguageTag("en-IN")

    fun istCalendar(millis: Long = System.currentTimeMillis()): java.util.Calendar {
        return java.util.Calendar.getInstance(IST_TIMEZONE).apply {
            timeInMillis = millis
        }
    }

    fun todayIso(nowMillis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = IST_TIMEZONE
        }
        return sdf.format(Date(nowMillis))
    }

    fun formatLiveDate(millis: Long): String {
        val sdf = SimpleDateFormat("EEE, dd MMM yyyy", IN_LOCALE).apply {
            timeZone = IST_TIMEZONE
        }
        return sdf.format(Date(millis))
    }

    fun formatLiveTime(millis: Long): String {
        val sdf = SimpleDateFormat("hh:mm:ss a", Locale.US).apply {
            timeZone = IST_TIMEZONE
        }
        return sdf.format(Date(millis))
    }

    fun formatHMS(seconds: Long): String {
        val total = seconds.coerceAtLeast(0L)
        val h = total / 3600L
        val m = (total % 3600L) / 60L
        val s = total % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    }

    fun formatTimeHHmm(date: Date = Date()): String {
        return SimpleDateFormat("hh:mm a", Locale.US).apply {
            timeZone = IST_TIMEZONE
        }.format(date)
    }

    fun formatCallDuration(seconds: Long): String {
        val m = seconds / 60L
        val s = seconds % 60L
        return String.format(Locale.US, "%02d:%02d", m, s)
    }

    fun formatNoteTimestamp(millis: Long): String {
        if (millis <= 0L) return ""
        return SimpleDateFormat("dd MMM, hh:mm a", Locale.US).apply {
            timeZone = IST_TIMEZONE
        }.format(Date(millis))
    }

    fun formatFileSize(bytes: Long): String {
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
            else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        }
    }
}

object PlannerJsonCodec {
    fun plannerToJson(data: PlannerAppData): JSONObject {
        return JSONObject().apply {
            put("owner", data.owner)
            put("profile", JSONObject().apply {
                put("name", data.profile.name)
                put("photo", data.profile.photo)
            })
            put("security", JSONObject().apply {
                put("pin", data.security.pin)
                put("lockOnStart", data.security.lockOnStart)
                put("chatPin", data.security.chatPin)
                put("lockChat", data.security.lockChat)
            })
            put("examTitle", data.examTitle)
            put("subjects", JSONArray().apply {
                data.subjects.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("name", s.name)
                        put("priority", s.priority)
                        put("isActiveOnDashboard", s.isActiveOnDashboard)
                        put("totalClasses", s.totalClasses)
                        put("currentClassIdx", s.currentClassIdx)
                        put("targetHours", s.targetHours)
                        put("weakTopic", s.weakTopic)
                        put("revisions", JSONObject().apply {
                            listOf("1d", "3d", "7d", "15d").forEach { rk ->
                                put(rk, s.revisions[rk] == true)
                            }
                        })
                        put("classSteps", JSONArray().apply {
                            s.classSteps.forEach { steps ->
                                put(JSONArray().apply {
                                    put(steps.getOrElse(0) { false })
                                    put(steps.getOrElse(1) { false })
                                    put(steps.getOrElse(2) { false })
                                })
                            }
                        })
                    })
                }
            })
            put("dailyStudySec", JSONObject().apply {
                data.dailyStudySec.forEach { (dateKey, subMap) ->
                    put(dateKey, JSONObject().apply {
                        subMap.forEach { (subId, sec) -> put(subId, sec) }
                    })
                }
            })
            put("dailyHistory", JSONObject().apply {
                data.dailyHistory.forEach { (dateKey, hist) ->
                    put(dateKey, JSONObject().apply {
                        put("smsComments", JSONObject().apply {
                            hist.smsComments.forEach { (k, v) -> put(k, v) }
                        })
                        put("completedLog", JSONArray().apply {
                            hist.completedLog.forEach { put(it) }
                        })
                    })
                }
            })
            put("dailyTaskTemplates", JSONArray().apply {
                data.dailyTaskTemplates.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("title", t.title)
                    })
                }
            })
            put("dailyTasksByDate", JSONObject().apply {
                data.dailyTasksByDate.forEach { (dateKey, items) ->
                    put(dateKey, JSONArray().apply {
                        items.forEach { item ->
                            put(JSONObject().apply {
                                put("id", item.id)
                                put("title", item.title)
                                put("done", item.done)
                            })
                        }
                    })
                }
            })
            put("dismissedAutoTaskIdsByDate", JSONObject().apply {
                data.dismissedAutoTaskIdsByDate.forEach { (dateKey, ids) ->
                    put(dateKey, JSONArray().apply {
                        ids.forEach { put(it) }
                    })
                }
            })
            put("notes", JSONArray().apply {
                data.notes.forEach { n ->
                    put(JSONObject().apply {
                        put("id", n.id)
                        put("title", n.title)
                        put("content", n.content)
                        put("colorKey", n.colorKey)
                        put("updatedAt", n.updatedAt)
                    })
                }
            })
            put("timerSession", JSONObject().apply {
                put("running", data.timerSession.running)
                put("startedAt", data.timerSession.startedAt ?: JSONObject.NULL)
                put("accumulatedSec", data.timerSession.accumulatedSec)
                put("subId", data.timerSession.subId ?: JSONObject.NULL)
            })
            put("plannerResetAt", data.plannerResetAt)
            put("updatedAt", data.updatedAt)
        }
    }

    fun plannerFromJson(raw: JSONObject?, userName: String): PlannerAppData {
        if (raw == null) return DefaultCivilData.createUserState(userName)
        val owner = raw.optString("owner").ifBlank { userName.ifBlank { "Civil JE Aspirant" } }
        val profileObj = raw.optJSONObject("profile")
        val profile = UserProfile(
            name = profileObj?.optString("name")?.ifBlank { owner } ?: owner,
            photo = profileObj?.optString("photo") ?: ""
        )
        val secObj = raw.optJSONObject("security")
        val security = SecuritySettings(
            pin = secObj?.optString("pin") ?: "",
            lockOnStart = secObj?.optBoolean("lockOnStart", false) ?: false,
            chatPin = secObj?.optString("chatPin") ?: "",
            lockChat = secObj?.optBoolean("lockChat", false) ?: false
        )
        val examTitle = raw.optString("examTitle").ifBlank { "🎯 SSC JE / RRB JE / State JE (Civil)" }

        val subsArray = raw.optJSONArray("subjects")
        val subjects = if (subsArray != null && subsArray.length() > 0) {
            buildList {
                for (i in 0 until subsArray.length()) {
                    val s = subsArray.optJSONObject(i) ?: continue
                    val total = s.optInt("totalClasses", 10).coerceAtLeast(1)
                    val stepsArr = s.optJSONArray("classSteps")
                    val classSteps = List(total) { idx ->
                        val row = stepsArr?.optJSONArray(idx)
                        if (row != null) {
                            listOf(row.optBoolean(0, false), row.optBoolean(1, false), row.optBoolean(2, false))
                        } else {
                            listOf(false, false, false)
                        }
                    }
                    val revObj = s.optJSONObject("revisions")
                    val revisions = mapOf(
                        "1d" to (revObj?.optBoolean("1d", false) ?: false),
                        "3d" to (revObj?.optBoolean("3d", false) ?: false),
                        "7d" to (revObj?.optBoolean("7d", false) ?: false),
                        "15d" to (revObj?.optBoolean("15d", false) ?: false)
                    )
                    add(
                        SubjectItem(
                            id = s.optString("id").ifBlank { "sub_$i" },
                            name = s.optString("name").ifBlank { "Subject ${i + 1}" },
                            priority = s.optString("priority").ifBlank { "HIGH" },
                            isActiveOnDashboard = s.optBoolean("isActiveOnDashboard", false),
                            totalClasses = total,
                            currentClassIdx = s.optInt("currentClassIdx", 0).coerceIn(0, total - 1),
                            targetHours = s.optDouble("targetHours", 2.0).let { if (it.isNaN() || it <= 0) 2.0 else it },
                            weakTopic = s.optBoolean("weakTopic", false),
                            revisions = revisions,
                            classSteps = classSteps
                        )
                    )
                }
            }.ifEmpty { DefaultCivilData.subjects() }
        } else {
            DefaultCivilData.subjects()
        }

        val dailyStudySec = mutableMapOf<String, Map<String, Long>>()
        raw.optJSONObject("dailyStudySec")?.let { secRoot ->
            secRoot.keys().forEach { dateKey ->
                val dayObj = secRoot.optJSONObject(dateKey)
                if (dayObj != null) {
                    val m = mutableMapOf<String, Long>()
                    dayObj.keys().forEach { subId -> m[subId] = dayObj.optLong(subId, 0L) }
                    dailyStudySec[dateKey] = m
                }
            }
        }

        val dailyHistory = mutableMapOf<String, DayHistory>()
        raw.optJSONObject("dailyHistory")?.let { histRoot ->
            histRoot.keys().forEach { dateKey ->
                val hObj = histRoot.optJSONObject(dateKey)
                if (hObj != null) {
                    val smsMap = mutableMapOf<String, String>()
                    hObj.optJSONObject("smsComments")?.let { smsObj ->
                        smsObj.keys().forEach { k -> smsMap[k] = smsObj.optString(k, "") }
                    }
                    val logList = mutableListOf<String>()
                    hObj.optJSONArray("completedLog")?.let { logArr ->
                        for (i in 0 until logArr.length()) {
                            logArr.optString(i).takeIf { it.isNotBlank() }?.let { logList.add(it) }
                        }
                    }
                    dailyHistory[dateKey] = DayHistory(smsMap, logList)
                }
            }
        }

        val tplArr = raw.optJSONArray("dailyTaskTemplates")
        val templates = if (tplArr != null && tplArr.length() > 0) {
            buildList {
                for (i in 0 until tplArr.length()) {
                    val tObj = tplArr.optJSONObject(i) ?: continue
                    add(
                        DailyTaskTemplate(
                            id = tObj.optString("id").ifBlank { "dt_$i" },
                            title = tObj.optString("title").ifBlank { "Task ${i + 1}" }
                        )
                    )
                }
            }.ifEmpty { DefaultCivilData.dailyTemplates() }
        } else {
            DefaultCivilData.dailyTemplates()
        }

        val tasksByDate = mutableMapOf<String, List<DailyTaskItem>>()
        raw.optJSONObject("dailyTasksByDate")?.let { tRoot ->
            tRoot.keys().forEach { dateKey ->
                val arr = tRoot.optJSONArray(dateKey)
                if (arr != null) {
                    val list = mutableListOf<DailyTaskItem>()
                    for (i in 0 until arr.length()) {
                        val itemObj = arr.optJSONObject(i) ?: continue
                        list.add(
                            DailyTaskItem(
                                id = itemObj.optString("id").ifBlank { "dt_$i" },
                                title = itemObj.optString("title"),
                                done = itemObj.optBoolean("done", false)
                            )
                        )
                    }
                    tasksByDate[dateKey] = list
                }
            }
        }

        val dismissedByDate = mutableMapOf<String, List<String>>()
        raw.optJSONObject("dismissedAutoTaskIdsByDate")?.let { dRoot ->
            dRoot.keys().forEach { dateKey ->
                val arr = dRoot.optJSONArray(dateKey)
                if (arr != null) {
                    val ids = mutableListOf<String>()
                    for (i in 0 until arr.length()) {
                        arr.optString(i).takeIf { it.isNotBlank() }?.let { ids.add(it) }
                    }
                    if (ids.isNotEmpty()) dismissedByDate[dateKey] = ids
                }
            }
        }

        val notesArr = raw.optJSONArray("notes")
        val notes = buildList {
            if (notesArr != null) {
                for (i in 0 until notesArr.length()) {
                    val nObj = notesArr.optJSONObject(i) ?: continue
                    val title = nObj.optString("title", "").trim()
                    val content = nObj.optString("content", "").trim()
                    if (title.isBlank() && content.isBlank()) continue
                    add(
                        NoteItem(
                            id = nObj.optString("id").ifBlank { "note_$i" },
                            title = title.ifBlank { "Note ${i + 1}" },
                            content = content,
                            colorKey = nObj.optString("colorKey").ifBlank { "cream" },
                            updatedAt = nObj.optLong("updatedAt", 0L)
                        )
                    )
                }
            }
        }.sortedByDescending { it.updatedAt }

        val tsObj = raw.optJSONObject("timerSession")
        val timerSession = TimerSession(
            running = tsObj?.optBoolean("running", false) ?: false,
            startedAt = if (tsObj != null && !tsObj.isNull("startedAt")) tsObj.optLong("startedAt") else null,
            accumulatedSec = tsObj?.optLong("accumulatedSec", 0L) ?: 0L,
            subId = if (tsObj != null && !tsObj.isNull("subId")) tsObj.optString("subId").ifBlank { null } else null
        )

        return PlannerAppData(
            owner = userName.ifBlank { owner },
            profile = profile,
            security = security,
            examTitle = examTitle,
            subjects = subjects,
            dailyStudySec = dailyStudySec,
            dailyHistory = dailyHistory,
            dailyTaskTemplates = templates,
            dailyTasksByDate = tasksByDate,
            dismissedAutoTaskIdsByDate = dismissedByDate,
            notes = notes,
            timerSession = timerSession,
            plannerResetAt = raw.optLong("plannerResetAt", 0L),
            updatedAt = raw.optLong("updatedAt", 0L)
        )
    }

    fun chatToJson(state: ChatState): JSONObject {
        return JSONObject().apply {
            put("messages", JSONArray().apply {
                state.messages.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id)
                        put("sender", m.sender)
                        put("text", m.text)
                        put("photo", m.photo)
                        if (m.attachment != null) {
                            put("attachment", JSONObject().apply {
                                put("kind", m.attachment.kind)
                                put("name", m.attachment.name)
                                put("size", m.attachment.size)
                                put("dataUrl", m.attachment.dataUrl)
                            })
                        } else {
                            put("attachment", JSONObject.NULL)
                        }
                        if (m.replyTo != null) {
                            put("replyTo", JSONObject().apply {
                                put("id", m.replyTo.id)
                                put("sender", m.replyTo.sender)
                                put("text", m.replyTo.text)
                                put("marked", m.replyTo.marked)
                            })
                        } else {
                            put("replyTo", JSONObject.NULL)
                        }
                        put("time", m.time)
                        put("sentAt", m.sentAt)
                        put("marked", m.marked)
                        put("edited", m.edited)
                        put("editedAt", m.editedAt)
                        put("seen", m.seen)
                    })
                }
            })
            put("notifications", JSONObject().apply {
                listOf(AuthCredentials.USER_RAHUL, AuthCredentials.USER_AKSHANSHI).forEach { user ->
                    put(user, JSONArray().apply {
                        (state.notifications[user] ?: emptyList()).forEach { n ->
                            put(JSONObject().apply {
                                put("id", n.id)
                                put("text", n.text)
                                put("time", n.time)
                            })
                        }
                    })
                }
            })
            put("clearedAt", state.clearedAt)
            put("updatedAt", state.updatedAt)
        }
    }

    fun chatFromJson(raw: JSONObject?): ChatState {
        if (raw == null) return ChatState()
        val msgArr = raw.optJSONArray("messages")
        val messages = buildList {
            if (msgArr != null) {
                for (i in 0 until msgArr.length()) {
                    val m = msgArr.optJSONObject(i) ?: continue
                    val attObj = m.optJSONObject("attachment")
                    val attachment = if (attObj != null) {
                        ChatAttachment(
                            kind = attObj.optString("kind", "doc"),
                            name = attObj.optString("name", "file"),
                            size = attObj.optLong("size", 0L),
                            dataUrl = attObj.optString("dataUrl", "")
                        ).takeIf { it.dataUrl.isNotBlank() }
                    } else null

                    val repObj = m.optJSONObject("replyTo")
                    val replyTo = if (repObj != null) {
                        ChatReplyTarget(
                            id = repObj.optString("id", ""),
                            sender = repObj.optString("sender", "User"),
                            text = repObj.optString("text", ""),
                            marked = repObj.optBoolean("marked", false)
                        )
                    } else null

                    add(
                        ChatMessage(
                            id = m.optString("id").ifBlank { "legacy_$i" },
                            sender = m.optString("sender").ifBlank { "User" },
                            text = m.optString("text", ""),
                            photo = m.optString("photo", ""),
                            attachment = attachment,
                            replyTo = replyTo,
                            time = m.optString("time").ifBlank { "00:00" },
                            sentAt = m.optLong("sentAt", 0L),
                            marked = m.optBoolean("marked", false),
                            edited = m.optBoolean("edited", false),
                            editedAt = m.optString("editedAt", ""),
                            seen = m.optBoolean("seen", false)
                        )
                    )
                }
            }
        }

        val notifObj = raw.optJSONObject("notifications")
        val notifMap = mapOf(
            AuthCredentials.USER_RAHUL to parseNotifications(notifObj?.optJSONArray(AuthCredentials.USER_RAHUL)),
            AuthCredentials.USER_AKSHANSHI to parseNotifications(notifObj?.optJSONArray(AuthCredentials.USER_AKSHANSHI))
        )

        return ChatState(
            messages = messages,
            notifications = notifMap,
            clearedAt = raw.optLong("clearedAt", 0L),
            updatedAt = raw.optLong("updatedAt", 0L)
        )
    }

    private fun parseNotifications(arr: JSONArray?): List<ChatNotification> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val n = arr.optJSONObject(i) ?: continue
                add(
                    ChatNotification(
                        id = n.optString("id").ifBlank { "${i}_${n.optString("time")}" },
                        text = n.optString("text", ""),
                        time = n.optString("time", "")
                    )
                )
            }
        }
    }

    fun mergeChatStates(localState: ChatState, remoteState: ChatState): ChatState {
        val effectiveClearedAt = maxOf(localState.clearedAt, remoteState.clearedAt)
        val byId = linkedMapOf<String, ChatMessage>()
        val addMsg: (ChatMessage) -> Unit = { m ->
            if (effectiveClearedAt > 0L && m.sentAt <= effectiveClearedAt) {
                // Skip messages sent before or at latest chat reset
            } else {
                val existing = byId[m.id]
                if (existing == null) {
                    byId[m.id] = m
                } else {
                    byId[m.id] = existing.copy(
                        sender = m.sender.ifBlank { existing.sender },
                        text = when {
                            m.edited -> m.text
                            existing.edited -> existing.text
                            else -> m.text.ifBlank { existing.text }
                        },
                        photo = m.photo.ifBlank { existing.photo },
                        attachment = m.attachment ?: existing.attachment,
                        replyTo = m.replyTo ?: existing.replyTo,
                        time = m.time.ifBlank { existing.time },
                        sentAt = if (existing.sentAt > 0L) existing.sentAt else m.sentAt,
                        marked = m.marked,
                        edited = existing.edited || m.edited,
                        editedAt = m.editedAt.ifBlank { existing.editedAt },
                        seen = existing.seen || m.seen
                    )
                }
            }
        }
        localState.messages.forEach(addMsg)
        remoteState.messages.forEach(addMsg)

        fun mergeNotifs(a: List<ChatNotification>?, b: List<ChatNotification>?): List<ChatNotification> {
            val seen = HashSet<String>()
            val out = mutableListOf<ChatNotification>()
            (a.orEmpty() + b.orEmpty()).forEach { n ->
                if (seen.add(n.id)) out.add(n)
            }
            return out.take(50)
        }

        val mergedNotifications = when {
            localState.clearedAt > remoteState.clearedAt -> localState.notifications
            remoteState.clearedAt > localState.clearedAt -> remoteState.notifications
            else -> mapOf(
                AuthCredentials.USER_RAHUL to mergeNotifs(
                    remoteState.notifications[AuthCredentials.USER_RAHUL],
                    localState.notifications[AuthCredentials.USER_RAHUL]
                ),
                AuthCredentials.USER_AKSHANSHI to mergeNotifs(
                    remoteState.notifications[AuthCredentials.USER_AKSHANSHI],
                    localState.notifications[AuthCredentials.USER_AKSHANSHI]
                )
            )
        }

        return ChatState(
            messages = byId.values.toList(),
            notifications = mergedNotifications,
            clearedAt = effectiveClearedAt,
            updatedAt = maxOf(localState.updatedAt, remoteState.updatedAt)
        )
    }

    fun callSignalToJson(signal: CallSignal): JSONObject {
        return JSONObject().apply {
            put("callId", signal.callId)
            put("caller", signal.caller)
            put("callee", signal.callee)
            put("mode", signal.mode.wireValue)
            put("status", signal.status.wireValue)
            put("createdAt", signal.createdAt)
            put("acceptedAt", signal.acceptedAt)
            put("updatedAt", signal.updatedAt)
        }
    }

    fun callSignalFromJson(raw: JSONObject?): CallSignal? {
        if (raw == null) return null
        val callId = raw.optString("callId").trim()
        val caller = raw.optString("caller").trim()
        val callee = raw.optString("callee").trim()
        if (callId.isBlank() || caller.isBlank() || callee.isBlank()) return null
        return CallSignal(
            callId = callId,
            caller = caller,
            callee = callee,
            mode = CallMode.fromWire(raw.optString("mode")),
            status = CallSignalStatus.fromWire(raw.optString("status")),
            createdAt = raw.optLong("createdAt", 0L),
            acceptedAt = raw.optLong("acceptedAt", 0L),
            updatedAt = raw.optLong("updatedAt", 0L)
        )
    }

    fun authConfigToJson(config: AuthConfig): JSONObject {
        return JSONObject().apply {
            put("rahulPassword", config.rahulPassword)
            put("akshanshiPassword", config.akshanshiPassword)
            put("masterPassword", config.masterPassword)
            put("updatedAt", config.updatedAt)
        }
    }

    fun authConfigFromJson(raw: JSONObject?): AuthConfig? {
        if (raw == null) return null
        return AuthConfig(
            rahulPassword = raw.optString("rahulPassword").ifBlank { "0330" },
            akshanshiPassword = raw.optString("akshanshiPassword").ifBlank { "3071" },
            masterPassword = raw.optString("masterPassword").ifBlank { AuthCredentials.DEFAULT_MASTER_LOGIN_PASSWORD },
            updatedAt = raw.optLong("updatedAt", 0L)
        )
    }
}

data class StudyChartPoint(
    val label: String,
    val dateIso: String,
    val seconds: Long
)

data class SubjectStudySeries(
    val subjectId: String,
    val subjectName: String,
    val isActiveOnDashboard: Boolean,
    val completedClasses: Int,
    val totalClasses: Int,
    val selectedDaySec: Long,
    val weeklyTotalSec: Long,
    val dailySeconds: List<Long>
)

data class DashboardLineGraphData(
    val dateLabels: List<String>,
    val dateIsos: List<String>,
    val totalDailySeconds: List<Long>,
    val subjectSeries: List<SubjectStudySeries>
)

object StudyAnalytics {
    fun weeklyPoints(data: PlannerAppData, endDateIso: String = PlannerFormatting.todayIso()): List<StudyChartPoint> {
        val endCal = parseIsoDate(endDateIso) ?: PlannerFormatting.istCalendar()
        val dayFmt = SimpleDateFormat("EEE", Locale.US).apply {
            timeZone = PlannerFormatting.IST_TIMEZONE
        }
        val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = PlannerFormatting.IST_TIMEZONE
        }
        return buildList {
            for (offset in -6..0) {
                val cal = (endCal.clone() as java.util.Calendar).apply {
                    add(java.util.Calendar.DAY_OF_MONTH, offset)
                }
                val iso = isoFmt.format(cal.time)
                val sec = (data.dailyStudySec[iso] ?: emptyMap()).values.sum().coerceAtLeast(0L)
                add(
                    StudyChartPoint(
                        label = dayFmt.format(cal.time),
                        dateIso = iso,
                        seconds = sec
                    )
                )
            }
        }
    }

    fun monthlyPoints(data: PlannerAppData, year: Int, monthZeroBased: Int): List<StudyChartPoint> {
        val monthCal = PlannerFormatting.istCalendar().apply {
            set(java.util.Calendar.YEAR, year)
            set(java.util.Calendar.MONTH, monthZeroBased.coerceIn(0, 11))
            set(java.util.Calendar.DAY_OF_MONTH, 1)
        }
        val daysInMonth = monthCal.getActualMaximum(java.util.Calendar.DAY_OF_MONTH)
        return buildList {
            for (day in 1..daysInMonth) {
                val iso = String.format(Locale.US, "%04d-%02d-%02d", year, monthZeroBased + 1, day)
                val sec = (data.dailyStudySec[iso] ?: emptyMap()).values.sum().coerceAtLeast(0L)
                add(
                    StudyChartPoint(
                        label = day.toString(),
                        dateIso = iso,
                        seconds = sec
                    )
                )
            }
        }
    }

    fun dashboardLineGraphData(
        data: PlannerAppData,
        endDateIso: String = PlannerFormatting.todayIso()
    ): DashboardLineGraphData {
        val week = weeklyPoints(data, endDateIso)
        val dateLabels = week.map { it.label }
        val dateIsos = week.map { it.dateIso }

        val activeSubjects = data.subjects.filter { it.isActiveOnDashboard }
        val targetSubjects = if (activeSubjects.isNotEmpty()) {
            activeSubjects
        } else {
            val studiedIds = dateIsos.flatMap { iso ->
                data.dailyStudySec[iso]?.filterValues { it > 0L }?.keys.orEmpty()
            }.toSet()
            val studied = data.subjects.filter { it.id in studiedIds }
            if (studied.isNotEmpty()) studied else data.subjects.take(4)
        }

        val series = targetSubjects.map { sub ->
            val dailySecs = dateIsos.map { iso ->
                (data.dailyStudySec[iso]?.get(sub.id) ?: 0L).coerceAtLeast(0L)
            }
            SubjectStudySeries(
                subjectId = sub.id,
                subjectName = sub.name,
                isActiveOnDashboard = sub.isActiveOnDashboard,
                completedClasses = sub.completedClassesCount(),
                totalClasses = sub.totalClasses,
                selectedDaySec = (data.dailyStudySec[endDateIso]?.get(sub.id) ?: 0L).coerceAtLeast(0L),
                weeklyTotalSec = dailySecs.sum(),
                dailySeconds = dailySecs
            )
        }

        return DashboardLineGraphData(
            dateLabels = dateLabels,
            dateIsos = dateIsos,
            totalDailySeconds = week.map { it.seconds },
            subjectSeries = series
        )
    }

    private fun parseIsoDate(dateIso: String): java.util.Calendar? {
        val parts = dateIso.split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull()?.minus(1) ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        return PlannerFormatting.istCalendar().apply {
            set(y, m.coerceIn(0, 11), d.coerceIn(1, 31), 12, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
    }
}

object StudyTaskPlanner {
    private const val AUTO_PREFIX = "auto_cls_"

    fun autoTaskId(subjectId: String, classNumber: Int): String = "$AUTO_PREFIX${subjectId}_$classNumber"

    fun isAutoClassTask(taskId: String): Boolean = taskId.startsWith(AUTO_PREFIX)

    fun parseAutoClassTask(taskId: String): Pair<String, Int>? {
        if (!taskId.startsWith(AUTO_PREFIX)) return null
        val rest = taskId.removePrefix(AUTO_PREFIX)
        val lastUnderscore = rest.lastIndexOf('_')
        if (lastUnderscore <= 0) return null
        val subId = rest.substring(0, lastUnderscore)
        val classNum = rest.substring(lastUnderscore + 1).toIntOrNull() ?: return null
        if (classNum <= 0) return null
        return subId to classNum
    }

    fun isClassComplete(sub: SubjectItem, zeroBasedIdx: Int): Boolean {
        val steps = sub.classSteps.getOrNull(zeroBasedIdx) ?: return false
        return steps.size >= 3 && steps[0] && steps[1] && steps[2]
    }

    fun nextAutoClassNumber(
        sub: SubjectItem,
        dailyTasksByDate: Map<String, List<DailyTaskItem>>,
        dismissedAutoTaskIdsByDate: Map<String, List<String>>,
        targetDateIso: String
    ): Int? {
        if (sub.totalClasses <= 0 || sub.isFullyComplete()) return null

        val earlierMaxClass = buildList {
            dailyTasksByDate.forEach { (d, items) ->
                if (d < targetDateIso) {
                    items.forEach { item ->
                        parseAutoClassTask(item.id)?.let { (sid, clsNum) ->
                            if (sid == sub.id) add(clsNum)
                        }
                    }
                }
            }
            dismissedAutoTaskIdsByDate.forEach { (d, ids) ->
                if (d < targetDateIso) {
                    ids.forEach { id ->
                        parseAutoClassTask(id)?.let { (sid, clsNum) ->
                            if (sid == sub.id) add(clsNum)
                        }
                    }
                }
            }
        }.maxOrNull() ?: 0

        val startIdx = earlierMaxClass.coerceAtLeast(0)
        for (idx in startIdx until sub.totalClasses) {
            if (!isClassComplete(sub, idx)) return idx + 1
        }
        for (idx in 0 until startIdx.coerceAtMost(sub.totalClasses)) {
            if (!isClassComplete(sub, idx)) return idx + 1
        }
        return null
    }

    fun ensureTasksForDate(data: PlannerAppData, dateStr: String): PlannerAppData {
        val hasExistingDate = data.dailyTasksByDate.containsKey(dateStr)
        val currentTasks = (data.dailyTasksByDate[dateStr] ?: emptyList()).toMutableList()
        var changed = !hasExistingDate

        if (!hasExistingDate) {
            data.dailyTaskTemplates.forEach { tpl ->
                if (currentTasks.none { it.id == tpl.id }) {
                    currentTasks.add(DailyTaskItem(id = tpl.id, title = tpl.title, done = false))
                }
            }
        }

        val dismissedForDate = (data.dismissedAutoTaskIdsByDate[dateStr] ?: emptyList()).toSet()
        val activeSubs = data.subjects.filter { it.isActiveOnDashboard && !it.isFullyComplete() }

        activeSubs.forEach { sub ->
            val subAutoPrefix = "$AUTO_PREFIX${sub.id}_"
            val alreadyPresentOnDate = currentTasks.any { it.id.startsWith(subAutoPrefix) }
            val alreadyDismissedOnDate = dismissedForDate.any { it.startsWith(subAutoPrefix) }
            if (!alreadyPresentOnDate && !alreadyDismissedOnDate) {
                val nextClassNum = nextAutoClassNumber(
                    sub = sub,
                    dailyTasksByDate = data.dailyTasksByDate,
                    dismissedAutoTaskIdsByDate = data.dismissedAutoTaskIdsByDate,
                    targetDateIso = dateStr
                )
                if (nextClassNum != null) {
                    val taskId = autoTaskId(sub.id, nextClassNum)
                    val taskTitle = "📘 ${sub.name} — Class #$nextClassNum"
                    currentTasks.add(DailyTaskItem(id = taskId, title = taskTitle, done = false))
                    changed = true
                }
            }
        }

        val subById = data.subjects.associateBy { it.id }
        val syncedTasks = currentTasks.map { item ->
            val parsed = parseAutoClassTask(item.id)
            if (parsed != null) {
                val (subId, classNum) = parsed
                val sub = subById[subId]
                if (sub != null && isClassComplete(sub, classNum - 1) && !item.done) {
                    changed = true
                    item.copy(done = true)
                } else {
                    item
                }
            } else {
                item
            }
        }

        return if (!changed) {
            data
        } else {
            data.copy(dailyTasksByDate = data.dailyTasksByDate + (dateStr to syncedTasks))
        }
    }
}
