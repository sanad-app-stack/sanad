package app.sanad.assistant

import kotlinx.coroutines.delay

/**
 * Anything that can answer a message.
 *
 * The UI only depends on this interface, so a real engine (on-device model,
 * a server, a rule engine) can be dropped in without touching the screens.
 */
interface AssistantEngine {
    suspend fun reply(prompt: String): String
}

/**
 * Offline stand-in used by version 0.1.
 *
 * It returns the same placeholder line after a short pause so the conversation
 * screen has something to show. It sends nothing anywhere and needs no network
 * permission. Replace it with a real [AssistantEngine] implementation.
 */
class OfflineEngine(
    private val placeholderReply: String,
    private val delayMillis: Long = 500L
) : AssistantEngine {

    override suspend fun reply(prompt: String): String {
        delay(delayMillis)
        return placeholderReply
    }
}
