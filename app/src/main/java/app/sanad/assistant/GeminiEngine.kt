package app.sanad.assistant

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Gemini, with the user's own key. The model name comes from settings so a
 * free tier that moves to another model does not break the app.
 */
class GeminiEngine(
    private val settings: SettingsStore,
    private val provider: ProviderId = ProviderId.GEMINI,
    private val systemPrompt: () -> String = { "" },
) : AssistantEngine {

    private val history = ArrayDeque<Pair<String, String>>()

    override suspend fun reply(prompt: String): String = withContext(Dispatchers.IO) {
        val key = settings.key(provider)
        if (key.isBlank()) throw ProviderAuthException()

        val url = "https://generativelanguage.googleapis.com/v1beta/models/" +
            "${settings.model(provider)}:generateContent"

        val body = JSONObject().apply {
            put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt()))),
            )
            put("contents", contentsArray(prompt))
            put(
                "generationConfig",
                JSONObject().put("temperature", 0.6).put("maxOutputTokens", 512),
            )
        }

        val response = post(url, key, body.toString())
        if (response.code !in 200..299) throw response.toError()

        val text = parseReply(response.body)
        if (text.isBlank()) throw ProviderUnavailableException()
        history.addLast(prompt to text)
        while (history.size > 6) history.removeFirst()
        text
    }

    private fun contentsArray(prompt: String) = JSONArray().apply {
        history.forEach { (user, model) ->
            put(turn("user", user))
            put(turn("model", model))
        }
        put(turn("user", prompt))
    }

    private fun turn(role: String, text: String): JSONObject = JSONObject()
        .put("role", role)
        .put("parts", JSONArray().put(JSONObject().put("text", text)))

    private fun post(url: String, key: String, payload: String): Response {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20_000
            readTimeout = 30_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("x-goog-api-key", key)
        }
        return try {
            connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            Response(code, stream?.bufferedReader()?.use { it.readText() }.orEmpty())
        } catch (e: IOException) {
            throw ProviderUnavailableException()
        } finally {
            connection.disconnect()
        }
    }

    private fun parseReply(body: String): String = runCatching {
        val candidates = JSONObject(body).optJSONArray("candidates") ?: return ""
        val parts = candidates.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
            ?: return ""
        buildString {
            for (i in 0 until parts.length()) {
                val piece = parts.optJSONObject(i)?.optString("text").orEmpty()
                if (piece.isNotEmpty()) append(piece)
            }
        }.trim()
    }.getOrDefault("")

    internal data class Response(val code: Int, val body: String)

    private fun Response.toError(): Exception = when (code) {
        429 -> QuotaExceededException()
        400, 401, 403 -> ProviderAuthException()
        else -> ProviderUnavailableException()
    }
}
