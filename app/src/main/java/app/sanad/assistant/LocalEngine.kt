package app.sanad.assistant

import app.sanad.reminders.AlarmScheduler
import app.sanad.reminders.ReminderStore
import app.sanad.reminders.TimeParser
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * The engine that works with no key, no network and no model.
 *
 * It understands reminder phrases, stores them, schedules the system alarm and
 * answers. Anything it does not understand gets an honest reply about what it
 * can and cannot do, never a pretend conversation.
 */
class LocalEngine(
    private val store: ReminderStore,
    private val scheduler: AlarmScheduler,
    private val capabilityNote: String,
    private val createdTemplate: String,
    private val locale: Locale = Locale.getDefault(),
) : AssistantEngine {

    override suspend fun reply(prompt: String): String {
        delay(250)

        val parsed = TimeParser.parse(prompt, ZonedDateTime.now()) ?: return capabilityNote

        val reminder = store.add(
            title = reminderTitle(prompt),
            atMillis = parsed.at.toInstant().toEpochMilli(),
        )
        scheduler.schedule(reminder)

        val formatted = Instant.ofEpochMilli(reminder.atMillis)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("EEEE d MMMM · h:mm a", locale))
        return createdTemplate.format(formatted)
    }

    private fun reminderTitle(prompt: String): String {
        val cleaned = prompt.trim()
        val prefixes = listOf(
            "فكرني بـ", "فكرني ب", "فكرني", "ذكرني بـ", "ذكرني ب", "ذكرني",
            "remind me to", "remind me that", "remind me",
        )
        val withoutPrefix = prefixes.firstOrNull { cleaned.startsWith(it, ignoreCase = true) }
            ?.let { cleaned.substring(it.length).trim() }
            ?.takeIf { it.isNotEmpty() }
        return withoutPrefix ?: cleaned
    }
}
