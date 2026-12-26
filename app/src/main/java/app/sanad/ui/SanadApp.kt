package app.sanad.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import app.sanad.assistant.SettingsStore
import app.sanad.reminders.AlarmScheduler
import app.sanad.reminders.Reminder
import app.sanad.reminders.ReminderStore

private const val ROUTE_HOME = "home"
private const val ROUTE_CHAT = "chat"
private const val ROUTE_REMINDERS = "reminders"
private const val ROUTE_SETTINGS = "settings"

@Composable
fun SanadApp() {
    val context = LocalContext.current
    val store = remember { ReminderStore(context.applicationContext) }
    val scheduler = remember { AlarmScheduler(context.applicationContext) }
    val settings = remember { SettingsStore(context.applicationContext) }

    var route by rememberSaveable { mutableStateOf(ROUTE_HOME) }
    var pendingPrompt by rememberSaveable { mutableStateOf<String?>(null) }
    var reminders by remember { mutableStateOf<List<Reminder>>(emptyList()) }

    fun refresh() {
        reminders = store.upcoming()
    }

    LaunchedEffect(route) { refresh() }

    // Android 13 and later only show notifications after the user agrees.
    val notificationPermission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Crossfade(targetState = route, label = "route") { current ->
        when (current) {
            ROUTE_CHAT -> ChatScreen(
                onBack = {
                    route = ROUTE_HOME
                    pendingPrompt = null
                    refresh()
                },
                initialPrompt = pendingPrompt,
                store = store,
                scheduler = scheduler,
                settings = settings,
                onReminderChanged = { refresh() },
            )

            ROUTE_REMINDERS -> RemindersScreen(
                reminders = reminders,
                onAdd = { title, atMillis ->
                    val reminder = store.add(title, atMillis)
                    scheduler.schedule(reminder)
                    refresh()
                },
                onDelete = { id ->
                    store.delete(id)
                    scheduler.cancel(id)
                    refresh()
                },
                onBack = { route = ROUTE_HOME },
            )

            ROUTE_SETTINGS -> SettingsScreen(
                settings = settings,
                onBack = { route = ROUTE_HOME },
            )

            else -> HomeScreen(
                onStartChat = {
                    pendingPrompt = null
                    route = ROUTE_CHAT
                },
                onSuggestion = { text ->
                    pendingPrompt = text
                    route = ROUTE_CHAT
                },
                onOpenReminders = { route = ROUTE_REMINDERS },
                onOpenSettings = { route = ROUTE_SETTINGS },
                reminders = reminders,
            )
        }
    }
}
