package app.sanad.reminders

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters

/** A time the parser understood, plus whether the speaker actually named an hour. */
data class ParsedTime(
    val at: ZonedDateTime,
    val hasClockTime: Boolean,
)

/**
 * Understands short Arabic and English reminders:
 *
 *   فكرني بكرة الساعة ٥     بعد ساعتين      الخميس الساعة 7 بالليل
 *   remind me tomorrow at 5  after 30 minutes  thursday 7pm
 *
 * It is deliberately small and predictable. Anything it does not understand
 * returns null, and the caller says so instead of guessing.
 */
object TimeParser {

    private val arabicIndic = "٠١٢٣٤٥٦٧٨٩"
    private val extendedArabicIndic = "۰۱۲۳۴۵۶۷۸۹"

    private val weekdays = mapOf(
        "السبت" to DayOfWeek.SATURDAY,
        "سبت" to DayOfWeek.SATURDAY,
        "saturday" to DayOfWeek.SATURDAY,
        "الأحد" to DayOfWeek.SUNDAY,
        "الاحد" to DayOfWeek.SUNDAY,
        "احد" to DayOfWeek.SUNDAY,
        "sunday" to DayOfWeek.SUNDAY,
        "الاتنين" to DayOfWeek.MONDAY,
        "الاثنين" to DayOfWeek.MONDAY,
        "الإتنين" to DayOfWeek.MONDAY,
        "monday" to DayOfWeek.MONDAY,
        "الثلاثاء" to DayOfWeek.TUESDAY,
        "tuesday" to DayOfWeek.TUESDAY,
        "الأربعاء" to DayOfWeek.WEDNESDAY,
        "الاربعاء" to DayOfWeek.WEDNESDAY,
        "wednesday" to DayOfWeek.WEDNESDAY,
        "الخميس" to DayOfWeek.THURSDAY,
        "thursday" to DayOfWeek.THURSDAY,
        "الجمعة" to DayOfWeek.FRIDAY,
        "friday" to DayOfWeek.FRIDAY,
    )

    private val relative = Regex(
        "بعد\\s+(\\d{1,3})\\s*(دقيقة|دقايق|دقائق|دقيقه|ساعة|ساعات|ساعه|يوم|أيام|ايام)|" +
            "after\\s+(\\d{1,3})\\s*(minute|minutes|min|hour|hours|day|days)",
        RegexOption.IGNORE_CASE,
    )

    private val clockWithMeridiem = Regex(
        "(\\d{1,2})(?::(\\d{2}))?\\s*(صباحا|صباحًا|صباح|الصبح|مساء|مساءً|بالليل|بالعصر|am|pm)",
        RegexOption.IGNORE_CASE,
    )

    private val clockAfterHourWord = Regex(
        "(?:الساعة|الساعه|at)\\s*(\\d{1,2})(?::(\\d{2}))?",
        RegexOption.IGNORE_CASE,
    )

    private val clockColon = Regex("(\\d{1,2}):(\\d{2})")

    fun normalize(text: String): String {
        val out = StringBuilder(text.length)
        for (ch in text) {
            val a = arabicIndic.indexOf(ch)
            val b = extendedArabicIndic.indexOf(ch)
            when {
                a >= 0 -> out.append(a)
                b >= 0 -> out.append(b)
                else -> out.append(ch)
            }
        }
        return out.toString()
    }

    fun parse(raw: String, now: ZonedDateTime = ZonedDateTime.now()): ParsedTime? {
        val text = normalize(raw).lowercase()
        if (text.isBlank()) return null

        relative.find(text)?.let { match ->
            val amount = (match.groupValues[1].ifBlank { match.groupValues[3] }).toIntOrNull()
                ?: return null
            val unit = match.groupValues[2].ifBlank { match.groupValues[4] }
            val base = now.toLocalDateTime()
            val target = when {
                unit.startsWith("دقيق") || unit.startsWith("min") -> base.plusMinutes(amount.toLong())
                unit.startsWith("ساع") || unit.startsWith("hour") -> base.plusHours(amount.toLong())
                else -> base.plusDays(amount.toLong())
            }
            return ParsedTime(target.atZone(now.zone), hasClockTime = false)
        }

        val wantsTomorrow = listOf("بكرة", "بكره", "غدا", "غدًا", "غداً", "tomorrow").any(text::contains)
        val wantsToday = listOf("النهاردة", "النهارده", "اليوم", "today").any(text::contains)
        val weekday = weekdays.entries.firstOrNull { text.contains(it.key) }?.value

        val clock = readClock(text)
        if (weekday == null && !wantsTomorrow && !wantsToday && clock == null) return null

        val date: LocalDate = when {
            weekday != null -> now.toLocalDate().with(TemporalAdjusters.nextOrSame(weekday))
            wantsTomorrow -> now.toLocalDate().plusDays(1)
            else -> now.toLocalDate()
        }

        val time: LocalTime = clock ?: LocalTime.of(9, 0)

        var at = date.atTime(time).atZone(now.zone)
        if (weekday == null && wantsToday && at.isBefore(now)) {
            at = at.plusDays(1)
        }
        if (weekday != null && at.isBefore(now)) {
            at = at.plusWeeks(1)
        }
        if (weekday == null && !wantsToday && !wantsTomorrow && at.isBefore(now)) {
            at = at.plusDays(1)
        }
        return ParsedTime(at, hasClockTime = clock != null)
    }

    private fun readClock(text: String): LocalTime? {
        clockWithMeridiem.find(text)?.let { match ->
            val hour = match.groupValues[1].toIntOrNull() ?: return null
            val minute = match.groupValues[2].toIntOrNull() ?: 0
            val marker = match.groupValues[3].lowercase()
            val afternoon = marker.contains("مساء") || marker.contains("ليل") ||
                marker.contains("عصر") || marker == "pm"
            return buildTime(hour, minute, afternoon)
        }
        clockAfterHourWord.find(text)?.let { match ->
            val hour = match.groupValues[1].toIntOrNull() ?: return null
            val minute = match.groupValues[2].toIntOrNull() ?: 0
            return buildTime(hour, minute, afternoon = hour in 1..7)
        }
        clockColon.find(text)?.let { match ->
            val hour = match.groupValues[1].toIntOrNull() ?: return null
            val minute = match.groupValues[2].toIntOrNull() ?: 0
            return buildTime(hour, minute, afternoon = hour in 1..7)
        }
        return null
    }

    private fun buildTime(hour: Int, minute: Int, afternoon: Boolean): LocalTime? {
        if (minute !in 0..59) return null
        var h = hour
        if (afternoon && h in 1..11) h += 12
        if (h !in 0..23) return null
        return LocalTime.of(h, minute)
    }
}
