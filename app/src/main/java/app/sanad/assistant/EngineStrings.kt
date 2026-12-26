package app.sanad.assistant

/** Every sentence the engines can say, resolved from resources by the UI. */
data class EngineStrings(
    val capabilityNote: String,
    val reminderCreated: String,
    val allExhausted: String,
)
