package app.sanad.assistant

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Any provider that speaks the OpenAI chat-completions shape: Groq and
 * OpenRouter today. Same interface, same behaviour, different host.
 */
class OpenAiEngine(
    private val baseUrl: String,
    private val settings: SettingsStore,
    private val provider: ProviderId,
    private val systemPrompt: () -> String = { "" },
) : AssistantEngine {

    private val history = ArrayDeque<Pair<String, String>>()

    override suspend fun reply(prompt: String): String = withContext(Dispatchers.IO) {
        val key = settings.key(provider)
        if (key.isBlank()) throw ProviderAuthException()

        val messages = JSONArray().apply {
            if (systemPrompt().isNotBlank()) {
                put(JSONObject().put("role", "system").put("content", systemPrompt()))
            }
            history.forEach { (user, model) ->
                put(JSONObject().put("role", "user").put("content", user))
                put(JSONObject().put("role", "assistant").put("content", model))
            }
            put(JSONObject().put("role", "user").put("content", prompt))
        }

        val body = JSONObject().apply {
            put("model", settings.model(provider))
            put("messages", messages)
            put("temperature", 0.6)
            put("max_tokens", 512)
        }

        val connection = (URL("$baseUrl/chat/completions").openConnection() as HttpURLConnection)
            .apply {
                requestMethod = "POST"
                connectTimeout = 20_000
                readTimeout = 30_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Authorization", "Bearer $key")
            }

        val response = try {
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            code to stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        } catch (e: IOException) {
            throw ProviderUnavailableException()
        } finally {
            connection.disconnect()
        }

        val (code, text) = response
        when {
            code == 429 -> throw QuotaExceededException()
            code == 401 || code == 403 -> throw ProviderAuthException()
            code !in 200..299 -> throw ProviderUnavailableException()
        }

        val reply = runCatching {
            JSONObject(text)
                .optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                .orEmpty()
                .trim()
        }.getOrDefault("")

        if (reply.isBlank()) throw ProviderUnavailableException()
        history.addLast(prompt to reply)
        while (history.size > 6) history.removeFirst()
        reply
    }
}
