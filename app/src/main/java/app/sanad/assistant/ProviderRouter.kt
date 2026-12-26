package app.sanad.assistant

/**
 * Tries the free providers in order, with a daily counter kept on the phone.
 *
 * Nothing here can spend money: a provider is only used while its own key is
 * present and its local counter is under the cap. When a provider reports that
 * the free quota is done, it is marked exhausted for the day and the next one
 * is tried. When every provider is done, the app says so and keeps doing
 * reminders, which never need any of this.
 */
class ProviderRouter(
    private val settings: SettingsStore,
    private val strings: EngineStrings,
    systemPrompt: () -> String,
) : AssistantEngine {

    private val engines: Map<ProviderId, AssistantEngine> = mapOf(
        ProviderId.GEMINI to GeminiEngine(settings, ProviderId.GEMINI, systemPrompt),
        ProviderId.GROQ to OpenAiEngine(
            baseUrl = "https://api.groq.com/openai/v1",
            settings = settings,
            provider = ProviderId.GROQ,
            systemPrompt = systemPrompt,
        ),
        ProviderId.OPENROUTER to OpenAiEngine(
            baseUrl = "https://openrouter.ai/api/v1",
            settings = settings,
            provider = ProviderId.OPENROUTER,
            systemPrompt = systemPrompt,
        ),
    )

    override suspend fun reply(prompt: String): String {
        for (provider in ProviderId.values()) {
            if (settings.key(provider).isBlank()) continue
            if (settings.usageToday(provider) >= provider.dailyCap) continue

            val engine = engines[provider] ?: continue
            try {
                val text = engine.reply(prompt)
                settings.incrementUsage(provider)
                return text
            } catch (quota: QuotaExceededException) {
                settings.markExhausted(provider)
            } catch (auth: ProviderAuthException) {
                // This key is not accepted here; leave it and try the next provider.
            } catch (unavailable: Exception) {
                // Network or server trouble; try the next provider.
            }
        }
        return strings.allExhausted
    }
}
