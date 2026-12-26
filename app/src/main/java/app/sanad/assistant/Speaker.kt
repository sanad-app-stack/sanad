package app.sanad.assistant

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Reads replies out loud with the phone's own speech engine. Free, offline,
 * and no permission. If the phone has no voice for the app language it falls
 * back to English rather than staying silent.
 */
class Speaker(context: Context) {

    private var engine: TextToSpeech? = null
    private var ready = false
    private var language: Locale = Locale.getDefault()

    init {
        engine = TextToSpeech(context.applicationContext) { status ->
            ready = status == TextToSpeech.SUCCESS
            if (ready) applyLanguage()
        }
    }

    fun speak(text: String, spokenLocale: Locale = Locale.getDefault()) {
        language = spokenLocale
        if (!ready) return
        applyLanguage()
        engine?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "sanad-reply")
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
    }
}
