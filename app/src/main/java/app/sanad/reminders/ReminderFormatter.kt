package app.sanad.reminders

import android.icu.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * One place for how a reminder time is written, in the app's own language.
 *
 * Android's ICU formatter is used rather than java.time's: it is the same
 * locale data the rest of the system uses, so Arabic gets Arabic month names
 * on the phone, and the screenshot tests show exactly that.
 */
object ReminderFormatter {

    const val PATTERN = "EEEE d MMMM yyyy · h:mm a"

    fun format(atMillis: Long, locale: Locale): String =
        SimpleDateFormat(PATTERN, locale).format(Date(atMillis))
}
