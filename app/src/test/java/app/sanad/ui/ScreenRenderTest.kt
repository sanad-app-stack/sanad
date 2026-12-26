package app.sanad.ui

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import app.sanad.ui.theme.SanadTheme
import org.junit.Rule
import org.junit.Test

/**
 * Renders the screens to PNG on the JVM with Paparazzi (Android layoutlib).
 * No emulator or device is needed. Run with:
 *
 *     ./gradlew :app:testDebugUnitTest --tests "app.sanad.ui.ScreenRenderTest"
 *
 * PNGs land in app/build/reports/paparazzi/images/.
 */
class ScreenRenderTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_6.copy(locale = "ar-rEG", softButtons = false),
        theme = "android:Theme.Material.Light.NoActionBar",
    )

    @Test
    fun homeScreenArabic() {
        java.util.Locale.setDefault(java.util.Locale.forLanguageTag("ar-EG"))
        paparazzi.snapshot(name = "home-ar") {
            SanadTheme(darkTheme = false) {
                HomeScreen(onStartChat = {}, onSuggestion = {})
            }
        }
    }

    @Test
    fun homeScreenEnglish() {
        java.util.Locale.setDefault(java.util.Locale.forLanguageTag("en-US"))
        paparazzi.unsafeUpdateConfig(DeviceConfig.PIXEL_6.copy(locale = "en-rUS", softButtons = false))
        paparazzi.snapshot(name = "home-en") {
            SanadTheme(darkTheme = false) {
                HomeScreen(onStartChat = {}, onSuggestion = {})
            }
        }
    }
}
