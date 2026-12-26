package app.sanad.assistant

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Reads replies out loud with the phone's own speech engine. Free, offline,
 * and no permission. If the phone has no voice for the app language it falls
 * back to English rather than staying silent.
 *
 * The engine is created on the first spoken word, not when the screen opens,
 * so nothing heavy happens on a screen that may never speak.
 */
class Speaker(private val context: Context) {

    private var engine: TextToSpeech? = null
    private var ready = false
    private var language: Locale = Locale.getDefault()
    private var pending: Pair<String, Locale>? = null

    fun speak(text: String, spokenLocale: Locale = Locale.getDefault()) {
        val existing = engine
        if (existing == null) {
            pending = text to spokenLocale
            engine = TextToSpeech(context.applicationContext) { status ->
                ready = status == TextToSpeech.SUCCESS
                if (ready) {
                    pending?.let { (queued, locale) ->
                        language = locale
                        applyLanguage()
                        engine?.speak(queued, TextToSpeech.QUEUE_FLUSH, null, "sanad-reply")
                    }
                }
                pending = null
            }
            return
        }
        if (!ready) return
        language = spokenLocale
        applyLanguage()
        existing.speak(text, TextToSpeech.QUEUE_FLUSH, null, "sanad-reply")
    }

    private fun applyLanguage() {
        val tts = engine ?: return
        val result = tts.setLanguage(language)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts.setLanguage(Locale.US)
        }
    }

    fun shutdown() {
        engine?.stop()
        engine?.shutdown()
        engine = null
        ready = false
        pending = null
    }
}
