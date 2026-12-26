package app.sanad.assistant

import app.sanad.reminders.AlarmScheduler
import app.sanad.reminders.ReminderFormatter
import app.sanad.reminders.ReminderStore
import app.sanad.reminders.TimeParser
import kotlinx.coroutines.delay
import java.time.ZonedDateTime
import java.util.Locale

/**
 * The engine that works with no key, no network and no model.
 *
 * It understands reminder phrases, stores them, schedules the system alarm and
 * answers. Anything it does not understand is left to the caller, which either
 * hands it to the model or says plainly what the app can do.
 */
class LocalEngine(
    private val store: ReminderStore,
    private val scheduler: AlarmScheduler,
    private val strings: EngineStrings,
    private val locale: Locale,
) : AssistantEngine {

    fun capabilityNote(): String = strings.capabilityNote

    /** Returns a reply when the message is a reminder, or null when it is not. */
    suspend fun tryReply(prompt: String): String? {
        val parsed = TimeParser.parse(prompt, ZonedDateTime.now()) ?: return null

        val reminder = store.add(
            title = reminderTitle(prompt),
            atMillis = parsed.at.toInstant().toEpochMilli(),
        )
        scheduler.schedule(reminder)

        delay(150)
        return strings.reminderCreated.format(ReminderFormatter.format(reminder.atMillis, locale))
    }

    override suspend fun reply(prompt: String): String =
        tryReply(prompt) ?: strings.capabilityNote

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
