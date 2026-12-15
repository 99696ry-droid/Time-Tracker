package com.example

import com.example.data.AuthCredentials
import com.example.data.ChatMessage
import com.example.data.ChatState
import com.example.data.DefaultCivilData
import com.example.data.FirebaseRtdbClient
import com.example.data.PlannerJsonCodec
import com.example.data.TimerSession
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun stringsXml_hasTimeTrackerAppName() {
        val stringsFile = listOf(
            File("src/main/res/values/strings.xml"),
            File("app/src/main/res/values/strings.xml")
        ).first { it.exists() }
        val xml = stringsFile.readText()
        assertTrue(xml.contains("<string name=\"app_name\">Time Tracker</string>"))
    }

    @Test
    fun authCredentials_authenticateExactMobileAndPasswordPairs() {
        assertEquals(AuthCredentials.USER_AKSHANSHI, AuthCredentials.authenticate("7068433071", "3071"))
        assertEquals(AuthCredentials.USER_AKSHANSHI, AuthCredentials.authenticate("+91 7068433071", "3071"))
        assertEquals(AuthCredentials.USER_AKSHANSHI, AuthCredentials.authenticate("07068433071", "3071"))

        assertEquals(AuthCredentials.USER_RAHUL, AuthCredentials.authenticate("9415251458", "0330"))
        assertEquals(AuthCredentials.USER_RAHUL, AuthCredentials.authenticate("+919415251458", "0330"))

        // Leading zero in 0330 must remain strict and wrong passwords must fail
        assertNull(AuthCredentials.authenticate("9415251458", "330"))
        assertNull(AuthCredentials.authenticate("7068433071", "0330"))
        assertNull(AuthCredentials.authenticate("9999999999", "3071"))

        assertEquals(AuthCredentials.USER_RAHUL, AuthCredentials.partnerOf(AuthCredentials.USER_AKSHANSHI))
        assertEquals(AuthCredentials.USER_AKSHANSHI, AuthCredentials.partnerOf(AuthCredentials.USER_RAHUL))
    }

    @Test
    fun defaultCivilData_preservesSingleStarterSubjectAndRtdbUrl() {
        val subjects = DefaultCivilData.subjects()
        assertEquals(1, subjects.size)
        assertEquals("Subject 1", subjects.first().name)
        assertTrue(subjects.first().isActiveOnDashboard)
        assertEquals(3, DefaultCivilData.dailyTemplates().size)
        assertEquals("https://time-tracker-8591d-default-rtdb.firebaseio.com", FirebaseRtdbClient.RTDB_BASE_URL)
    }

    @Test
    fun plannerJsonCodec_mergesChatStatesAndTracksSubjectCompletion() {
        val localChat = ChatState(
            messages = listOf(
                ChatMessage(id = "m1", sender = AuthCredentials.USER_RAHUL, text = "Hello", sentAt = 1000L, seen = false)
            ),
            updatedAt = 1000L
        )
        val remoteChat = ChatState(
            messages = listOf(
                ChatMessage(id = "m1", sender = AuthCredentials.USER_RAHUL, text = "Hello edited", sentAt = 1000L, edited = true, seen = true),
                ChatMessage(id = "m2", sender = AuthCredentials.USER_AKSHANSHI, text = "Hi", sentAt = 2000L, marked = true)
            ),
            updatedAt = 2000L
        )
        val merged = PlannerJsonCodec.mergeChatStates(localChat, remoteChat)
        assertEquals(2, merged.messages.size)
        assertEquals("Hello edited", merged.messages[0].text)
        assertTrue(merged.messages[0].edited)
        assertTrue(merged.messages[0].seen)
        assertTrue(merged.messages[1].marked)

        val starter = DefaultCivilData.subjects().first()
        assertFalse(starter.isFullyComplete())
        val completedStarter = starter.copy(classSteps = List(starter.totalClasses) { listOf(true, true, true) })
        assertEquals(starter.totalClasses, completedStarter.completedClassesCount())
        assertTrue(completedStarter.isFullyComplete())
    }

    @Test
    fun timerSession_computesEpochElapsedSeconds() {
        val session = TimerSession(
            running = true,
            startedAt = 10_000L,
            accumulatedSec = 45L,
            subId = "ce_bmc"
        )
        assertEquals(55L, session.currentSeconds(nowMillis = 20_000L))
        assertFalse(session.copy(running = false).currentSeconds(20_000L) != 45L)
    }

    @Test
    fun plannerFormatting_alwaysUsesIndianStandardTimeRegardlessOfDeviceTimezone() {
        val originalTz = java.util.TimeZone.getDefault()
        try {
            // Simulate emulator running in PST (-08:00) at 2026-12-13 11:02:05 PM PST
            val pstTz = java.util.TimeZone.getTimeZone("America/Los_Angeles")
            java.util.TimeZone.setDefault(pstTz)
            val pstCal = java.util.Calendar.getInstance(pstTz).apply {
                set(2026, java.util.Calendar.DECEMBER, 13, 23, 2, 5)
                set(java.util.Calendar.MILLISECOND, 0)
            }
            val millis = pstCal.timeInMillis

            assertEquals("2026-12-14", com.example.data.PlannerFormatting.todayIso(millis))
            assertEquals("Mon, 14 Dec 2026", com.example.data.PlannerFormatting.formatLiveDate(millis))
            assertEquals("12:32:05 PM", com.example.data.PlannerFormatting.formatLiveTime(millis))
            assertEquals("12:32 PM", com.example.data.PlannerFormatting.formatTimeHHmm(java.util.Date(millis)))
        } finally {
            java.util.TimeZone.setDefault(originalTz)
        }
    }

    @Test
    fun callSignal_onlyCountsSecondsAfterPartnerAccepts() {
        val ringing = com.example.data.CallSignal(
            callId = "call_1",
            caller = AuthCredentials.USER_RAHUL,
            callee = AuthCredentials.USER_AKSHANSHI,
            mode = com.example.data.CallMode.VOICE,
            status = com.example.data.CallSignalStatus.RINGING,
            createdAt = 10_000L,
            acceptedAt = 0L,
            updatedAt = 10_000L
        )
        assertEquals(0L, ringing.connectedSeconds(25_000L))

        val accepted = ringing.copy(
            status = com.example.data.CallSignalStatus.ACCEPTED,
            acceptedAt = 18_000L,
            updatedAt = 18_000L
        )
        assertEquals(12L, accepted.connectedSeconds(30_000L))
        assertEquals(0L, accepted.copy(status = com.example.data.CallSignalStatus.DECLINED).connectedSeconds(30_000L))
    }

    @Test
    fun noteItem_storesPersonalNotesAndFormatsIstTimestamp() {
        val originalTz = java.util.TimeZone.getDefault()
        try {
            java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("America/Los_Angeles"))
            val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Kolkata")).apply {
                set(2026, java.util.Calendar.DECEMBER, 14, 15, 45, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }
            val olderNote = com.example.data.NoteItem(
                id = "note_1",
                title = "RCC Formula ✨",
                content = "Limiting depth of neutral axis xu,max",
                colorKey = "mint",
                updatedAt = cal.timeInMillis
            )
            val newerNote = com.example.data.NoteItem(
                id = "note_2",
                title = "Aaj ka Vichar 💭",
                content = "Roz thoda thoda padhna hi safalta hai 💪",
                colorKey = "rose",
                updatedAt = cal.timeInMillis + 60_000L
            )
            val sorted = listOf(olderNote, newerNote).sortedByDescending { it.updatedAt }
            val data = DefaultCivilData.createUserState(AuthCredentials.USER_AKSHANSHI).copy(
                notes = sorted
            )
            assertEquals(2, data.notes.size)
            assertEquals("note_2", data.notes.first().id)
            assertEquals("rose", data.notes.first().colorKey)
            assertEquals("note_1", data.notes.last().id)
            assertEquals("mint", data.notes.last().colorKey)
            assertEquals("14 Dec, 03:45 PM", com.example.data.PlannerFormatting.formatNoteTimestamp(olderNote.updatedAt))
            assertEquals("", com.example.data.PlannerFormatting.formatNoteTimestamp(0L))
        } finally {
            java.util.TimeZone.setDefault(originalTz)
        }
    }

    @Test
    fun authCredentials_supportsMasterAndCustomPasswords() {
        assertEquals(
            AuthCredentials.USER_AKSHANSHI,
            AuthCredentials.authenticate("7068433071", "Rahul&Akshanshi")
        )
        assertEquals(
            AuthCredentials.USER_RAHUL,
            AuthCredentials.authenticate("9415251458", "Rahul&Akshanshi")
        )
        assertEquals(
            AuthCredentials.USER_AKSHANSHI,
            AuthCredentials.authenticate(
                rawMobile = "7068433071",
                rawPassword = "myNewPass",
                customUserPassword = "myNewPass"
            )
        )
        assertNull(
            AuthCredentials.authenticate(
                rawMobile = "7068433071",
                rawPassword = "3071",
                customUserPassword = "myNewPass"
            )
        )
        assertEquals("0330", AuthCredentials.MASTER_PIN)
    }

    @Test
    fun studyAnalytics_computesWeeklyAndMonthlyPoints() {
        val base = DefaultCivilData.createUserState(AuthCredentials.USER_RAHUL).copy(
            dailyStudySec = mapOf(
                "2026-12-12" to mapOf("ce_bmc" to 1800L, "ce_som" to 1800L),
                "2026-12-14" to mapOf("ce_bmc" to 5400L)
            )
        )
        val weekly = com.example.data.StudyAnalytics.weeklyPoints(base, endDateIso = "2026-12-14")
        assertEquals(7, weekly.size)
        assertEquals("2026-12-08", weekly.first().dateIso)
        assertEquals("2026-12-14", weekly.last().dateIso)
        assertEquals(3600L, weekly.first { it.dateIso == "2026-12-12" }.seconds)
        assertEquals(5400L, weekly.last().seconds)

        val monthly = com.example.data.StudyAnalytics.monthlyPoints(base, year = 2026, monthZeroBased = 11)
        assertEquals(31, monthly.size)
        assertEquals(9000L, monthly.sumOf { it.seconds })
    }

    @Test
    fun authCredentials_enforcesFiveMinuteInactivityTimeout() {
        assertEquals(5L * 60L * 1000L, AuthCredentials.INACTIVITY_LOCK_TIMEOUT_MS)
        assertFalse(AuthCredentials.isInactivityTimedOut(0L, 1_000_000L))
        assertFalse(AuthCredentials.isInactivityTimedOut(1_000_000L, 1_000_000L + 299_999L))
        assertTrue(AuthCredentials.isInactivityTimedOut(1_000_000L, 1_000_000L + 300_000L))
        assertTrue(AuthCredentials.isInactivityTimedOut(1_000_000L, 1_000_000L + 600_000L))
    }

    @Test
    fun studyAnalytics_buildsDashboardSubjectLineGraphData() {
        val base = DefaultCivilData.createUserState(AuthCredentials.USER_RAHUL)
        val firstSub = base.subjects.first { it.isActiveOnDashboard }
        val updated = base.copy(
            dailyStudySec = mapOf(
                "2026-12-12" to mapOf(firstSub.id to 1800L),
                "2026-12-14" to mapOf(firstSub.id to 3600L)
            )
        )
        val graph = com.example.data.StudyAnalytics.dashboardLineGraphData(updated, endDateIso = "2026-12-14")
        assertEquals(7, graph.dateLabels.size)
        assertEquals("2026-12-14", graph.dateIsos.last())
        assertTrue(graph.subjectSeries.isNotEmpty())
        val firstSeries = graph.subjectSeries.first { it.subjectId == firstSub.id }
        assertEquals(3600L, firstSeries.selectedDaySec)
        assertEquals(5400L, firstSeries.weeklyTotalSec)
        assertEquals(3600L, firstSeries.dailySeconds.last())
    }

    @Test
    fun studyTaskPlanner_autoAddsNextClassNextDayUntilSubjectCompletes() {
        val sub = com.example.data.SubjectItem(
            id = "ce_nontech_gs",
            name = "General Awareness",
            isActiveOnDashboard = true,
            totalClasses = 2,
            classSteps = listOf(listOf(false, false, false), listOf(false, false, false))
        )
        val initial = DefaultCivilData.createUserState(AuthCredentials.USER_RAHUL).copy(
            subjects = listOf(sub)
        )

        // Day 1 automatically gets Class #1
        val day1 = com.example.data.StudyTaskPlanner.ensureTasksForDate(initial, "2026-12-14")
        val day1Tasks = day1.dailyTasksByDate["2026-12-14"].orEmpty()
        assertTrue(day1Tasks.any { it.id == "auto_cls_ce_nontech_gs_1" && it.title.contains("Class #1") })

        // Verify parseAutoClassTask handles underscores inside subject ID
        assertEquals(
            "ce_nontech_gs" to 1,
            com.example.data.StudyTaskPlanner.parseAutoClassTask("auto_cls_ce_nontech_gs_1")
        )

        // Day 2 automatically advances to Class #2
        val day2 = com.example.data.StudyTaskPlanner.ensureTasksForDate(day1, "2026-12-15")
        val day2Tasks = day2.dailyTasksByDate["2026-12-15"].orEmpty()
        assertTrue(day2Tasks.any { it.id == "auto_cls_ce_nontech_gs_2" && it.title.contains("Class #2") })

        // Once all classes of subject are completed, Day 3 does NOT add any new auto class task for it
        val completedSub = sub.copy(
            classSteps = listOf(listOf(true, true, true), listOf(true, true, true))
        )
        val day3 = com.example.data.StudyTaskPlanner.ensureTasksForDate(
            day2.copy(subjects = listOf(completedSub)),
            "2026-12-16"
        )
        val day3Tasks = day3.dailyTasksByDate["2026-12-16"].orEmpty()
        assertFalse(day3Tasks.any { com.example.data.StudyTaskPlanner.isAutoClassTask(it.id) })
    }

    @Test
    fun resetStudyDataAndChatState_clearsSavedDataAndRespectsClearedAt() {
        val sub = DefaultCivilData.subjects().first().copy(
            classSteps = List(10) { listOf(true, true, true) },
            weakTopic = true
        )
        val populated = DefaultCivilData.createUserState(AuthCredentials.USER_RAHUL).copy(
            profile = com.example.data.UserProfile(name = "Rahul", photo = "data:image/jpeg;base64,abc"),
            security = com.example.data.SecuritySettings(pin = "1234", lockOnStart = true),
            subjects = listOf(sub, sub.copy(id = "sub_2", name = "Extra")),
            dailyStudySec = mapOf("2026-12-14" to mapOf("sub_1" to 3600L)),
            dailyHistory = mapOf("2026-12-14" to com.example.data.DayHistory(mapOf("sub_1" to "Done"), listOf("Subject 1 - Class #1"))),
            notes = listOf(com.example.data.NoteItem("n1", "Title", "Body", updatedAt = 5000L))
        )

        val singleReset = DefaultCivilData.resetSingleSubject(populated, "sub_1")
        assertEquals(0, singleReset.subjects.first { it.id == "sub_1" }.completedClassesCount())
        assertFalse(singleReset.subjects.first { it.id == "sub_1" }.weakTopic)
        assertTrue(singleReset.dailyStudySec.isEmpty())

        val fullReset = DefaultCivilData.resetStudyData(populated, resetAt = 99_000L)
        assertEquals(1, fullReset.subjects.size)
        assertEquals(0, fullReset.subjects.first().completedClassesCount())
        assertTrue(fullReset.dailyStudySec.isEmpty())
        assertTrue(fullReset.dailyHistory.isEmpty())
        assertTrue(fullReset.notes.isEmpty())
        assertEquals(99_000L, fullReset.plannerResetAt)
        assertEquals("1234", fullReset.security.pin)
        assertEquals("Rahul", fullReset.profile.name)

        // Chat merge drops pre-reset messages and keeps only post-reset messages
        val clearedLocal = ChatState(messages = emptyList(), clearedAt = 5_000L, updatedAt = 5_000L)
        val staleRemote = ChatState(
            messages = listOf(
                ChatMessage(id = "old_1", sender = AuthCredentials.USER_AKSHANSHI, text = "Old", sentAt = 3_000L),
                ChatMessage(id = "new_1", sender = AuthCredentials.USER_AKSHANSHI, text = "New", sentAt = 6_000L)
            ),
            clearedAt = 0L,
            updatedAt = 6_000L
        )
        val mergedAfterReset = PlannerJsonCodec.mergeChatStates(clearedLocal, staleRemote)
        assertEquals(5_000L, mergedAfterReset.clearedAt)
        assertEquals(1, mergedAfterReset.messages.size)
        assertEquals("new_1", mergedAfterReset.messages.first().id)
    }
}
