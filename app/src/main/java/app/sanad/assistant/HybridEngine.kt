package app.sanad.assistant

/**
 * Reminders are handled on the phone, always, with no key and no network.
 * Anything else goes to the model when one is configured; otherwise the app
 * says plainly what it can and cannot do.
 */
class HybridEngine(
    private val local: LocalEngine,
    private val remote: AssistantEngine?,
) : AssistantEngine {

    override suspend fun reply(prompt: String): String {
        local.tryReply(prompt)?.let { return it }
        return remote?.reply(prompt) ?: local.capabilityNote()
    }
}
