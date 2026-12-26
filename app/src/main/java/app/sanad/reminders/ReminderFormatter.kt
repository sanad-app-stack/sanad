package app.sanad.reminders

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** One place for how a reminder time is written, in the app's own language. */
object ReminderFormatter {

    fun format(atMillis: Long, locale: Locale): String =
        Instant.ofEpochMilli(atMillis)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy · h:mm a", locale))
}
