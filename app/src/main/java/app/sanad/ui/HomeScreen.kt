package app.sanad.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.sanad.R
import app.sanad.reminders.Reminder
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen(
    onStartChat: () -> Unit,
    onSuggestion: (String) -> Unit,
    onOpenReminders: () -> Unit,
    onOpenSettings: () -> Unit,
    reminders: List<Reminder>,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val hour = remember { LocalTime.now().hour }
    val greeting = when {
        hour < 12 -> stringResource(R.string.greeting_morning)
        hour < 18 -> stringResource(R.string.greeting_afternoon)
        else -> stringResource(R.string.greeting_evening)
    }
    val context = LocalContext.current
    // The locale the app is actually displaying in, so Arabic screens never
    // show an English date and English screens never show an Arabic one.
    val locale = remember(context) { context.resources.configuration.locales[0] }
    val today = remember(locale) {
        runCatching {
            LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE d MMMM", locale))
        }.getOrDefault("")
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(20.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            SanadMark(size = 36.dp)
            Spacer(Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onOpenSettings) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = stringResource(R.string.action_settings),
                    tint = colors.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(36.dp))

        Text(
            text = greeting,
            style = MaterialTheme.typography.displaySmall,
            color = colors.onBackground,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = today,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
        )

        Spacer(Modifier.height(28.dp))

        HeroCard(onStartChat = onStartChat)

        Spacer(Modifier.height(16.dp))

        Suggestions(onSuggestion = onSuggestion)

        Spacer(Modifier.height(16.dp))

        RemindersCard(reminders = reminders, onOpen = onOpenReminders)

        Spacer(Modifier.height(32.dp))

        Text(
            text = stringResource(R.string.home_footer),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant.copy(alpha = 0.7f),
        )

        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun HeroCard(onStartChat: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(28.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(colors.primaryContainer, colors.surface)))
            .border(1.dp, colors.outline.copy(alpha = 0.7f), shape)
            .padding(24.dp),
    ) {
        Text(
            text = stringResource(R.string.home_hero_title),
            style = MaterialTheme.typography.headlineSmall,
            color = colors.onSurface,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.home_hero_body),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
        )
        Spacer(Modifier.height(24.dp))

        Button(
            onClick = onStartChat,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primary,
                contentColor = colors.onPrimary,
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
        ) {
            Text(
                text = stringResource(R.string.action_start),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun Suggestions(onSuggestion: (String) -> Unit) {
    val today = stringResource(R.string.home_suggestion_today)
    val plan = stringResource(R.string.home_suggestion_plan)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SuggestionPill(text = today, onClick = { onSuggestion(today) })
        SuggestionPill(text = plan, onClick = { onSuggestion(plan) })
    }
}

@Composable
private fun SuggestionPill(text: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = colors.onSurfaceVariant,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(colors.surface)
            .border(1.dp, colors.outline, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    )
}

@Composable
private fun RemindersCard(reminders: List<Reminder>, onOpen: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(24.dp)
    val context = LocalContext.current
    val locale = remember(context) { context.resources.configuration.locales[0] }
    val formatter = remember(locale) {
        DateTimeFormatter.ofPattern("EEEE d MMMM yyyy · h:mm a", locale)
    }

    val next = reminders.firstOrNull()
    val nextLabel = next?.let {
        Instant.ofEpochMilli(it.atMillis).atZone(ZoneId.systemDefault()).format(formatter)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.outline.copy(alpha = 0.7f), shape)
            .clickable(onClick = onOpen)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(R.string.home_reminders_title),
            style = MaterialTheme.typography.titleMedium,
            color = colors.onSurface,
        )
        if (next == null) {
            Text(
                text = stringResource(R.string.home_today_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        } else {
            Text(
                text = next.title,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurface,
            )
            Text(
                text = nextLabel.orEmpty() +
                    if (reminders.size > 1) {
                        "  " + stringResource(R.string.home_reminders_more, reminders.size - 1)
                    } else {
                        ""
                    },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }
    }
}
