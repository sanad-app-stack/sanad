package app.sanad.assistant

/** Errors a provider can raise, so the router knows what to do next. */
class QuotaExceededException : Exception()
class ProviderAuthException : Exception()
class ProviderUnavailableException : Exception()

/**
 * The free providers the app can use, in the order it tries them.
 *
 * Each has a daily cap kept on the phone. The cap is a safety net, not a
 * billing mechanism: the app stops before it can cost anything, even if a
 * provider changes its free tier without telling anyone.
 */
enum class ProviderId(val storageKey: String, val dailyCap: Int, val defaultModel: String) {
    GEMINI("gemini", 200, "gemini-3.5-flash-lite"),
    GROQ("groq", 1000, "llama-3.3-70b-versatile"),
    OPENROUTER("openrouter", 50, "meta-llama/llama-3.3-70b-instruct:free"),
}
