package app.sanad.ui

import androidx.compose.animation.Crossfade
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

private const val ROUTE_HOME = "home"
private const val ROUTE_CHAT = "chat"

@Composable
fun SanadApp() {
    var route by rememberSaveable { mutableStateOf(ROUTE_HOME) }
    var pendingPrompt by rememberSaveable { mutableStateOf<String?>(null) }

    Crossfade(targetState = route, label = "route") { current ->
        when (current) {
            ROUTE_CHAT -> ChatScreen(
                initialPrompt = pendingPrompt,
                onBack = {
                    route = ROUTE_HOME
                    pendingPrompt = null
                },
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
            )
        }
    }
}
