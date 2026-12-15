package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.example.notifications.PlannerNotifier
import com.example.ui.PlannerApp
import com.example.ui.PlannerViewModel
import com.example.ui.theme.TimeTrackerTheme

class MainActivity : ComponentActivity() {
    private val plannerViewModel: PlannerViewModel by viewModels()
    private var openChatTrigger by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleNotificationIntent(intent)
        setContent {
            TimeTrackerTheme {
                PlannerApp(
                    openChatTrigger = openChatTrigger,
                    viewModel = plannerViewModel
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        plannerViewModel.checkInactivityLock()
    }

    override fun onStop() {
        super.onStop()
        plannerViewModel.persistActivityTimestamp()
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        plannerViewModel.recordUserActivity()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        if (intent?.getStringExtra(PlannerNotifier.EXTRA_OPEN_TAB) == PlannerNotifier.TAB_CHAT) {
            openChatTrigger += 1
        }
    }
}
