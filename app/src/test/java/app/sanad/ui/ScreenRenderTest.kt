package app.sanad.ui

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import app.sanad.assistant.SettingsStore
import app.sanad.reminders.AlarmScheduler
import app.sanad.reminders.Reminder
import app.sanad.reminders.ReminderStore
import app.sanad.ui.theme.SanadTheme
import org.junit.Rule
import org.junit.Test
import java.time.ZonedDateTime
import java.util.Locale

/**
 * Renders the screens to PNG on the JVM with Paparazzi (Android layoutlib).
 * No emulator or device is needed. Run with:
 *
 *     ./gradlew :app:testOnlineDebugUnitTest --tests "app.sanad.ui.ScreenRenderTest"
 *
 * PNGs land in app/build/reports/paparazzi/images/.
 */
class ScreenRenderTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_6.copy(locale = "ar-rEG", softButtons = false),
        theme = "android:Theme.Material.Light.NoActionBar",
    )

    private fun arabic() {
        Locale.setDefault(Locale.forLanguageTag("ar-EG"))
        paparazzi.unsafeUpdateConfig(DeviceConfig.PIXEL_6.copy(locale = "ar-rEG", softButtons = false))
    }

    private fun english() {
        Locale.setDefault(Locale.forLanguageTag("en-US"))
        paparazzi.unsafeUpdateConfig(DeviceConfig.PIXEL_6.copy(locale = "en-rUS", softButtons = false))
    }

    private fun sampleReminders(): List<Reminder> {
        val base = ZonedDateTime.now().plusHours(3)
        return listOf(
            Reminder(1, "أشرب مية", base.toInstant().toEpochMilli()),
            Reminder(2, "مكالمة مع د. أحمد", base.plusDays(1).toInstant().toEpochMilli()),
            Reminder(3, "أراجع درس بكرة", base.plusDays(2).toInstant().toEpochMilli()),
        )
    }

    @Test
    fun homeScreenArabic() {
        arabic()
        paparazzi.snapshot(name = "home-ar") {
            SanadTheme(darkTheme = false) {
                HomeScreen(
                    onStartChat = {},
                    onSuggestion = {},
                    onOpenReminders = {},
                    onOpenSettings = {},
                    reminders = sampleReminders(),
                )
            }
        }
    }

    @Test
    fun homeScreenEnglish() {
        english()
        paparazzi.snapshot(name = "home-en") {
            SanadTheme(darkTheme = false) {
                HomeScreen(
                    onStartChat = {},
                    onSuggestion = {},
                    onOpenReminders = {},
                    onOpenSettings = {},
                    reminders = emptyList(),
                )
            }
        }
    }

    @Test
    fun remindersArabic() {
        arabic()
        println("DEBUG config locale = " + paparazzi.context.resources.configuration.locales[0])
        println("DEBUG default locale = " + Locale.getDefault())
        println("DEBUG month = " + java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", paparazzi.context.resources.configuration.locales[0])))
        paparazzi.snapshot(name = "reminders-ar") {
            SanadTheme(darkTheme = false) {
                RemindersScreen(
                    reminders = sampleReminders(),
                    onAdd = { _, _ -> },
                    onDelete = {},
                    onBack = {},
                    initialAdding = true,
                    initialDraft = "فكرني أشرب مية بكرة الساعة ٥",
                )
            }
        }
    }

    @Test
    fun settingsArabic() {
        arabic()
        paparazzi.snapshot(name = "settings-ar") {
            SanadTheme(darkTheme = false) {
                SettingsScreen(
                    settings = SettingsStore(paparazzi.context),
                    onBack = {},
                )
            }
        }
    }

    // The conversation screen needs a live reminder store and settings store,
    // which layoutlib cannot provide. It is exercised on a device instead.
}
