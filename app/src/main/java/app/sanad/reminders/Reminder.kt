package app.sanad.reminders

/** One reminder: what to say and when to say it. Times are epoch millis, local zone. */
data class Reminder(
    val id: Long,
    val title: String,
    val atMillis: Long,
)
