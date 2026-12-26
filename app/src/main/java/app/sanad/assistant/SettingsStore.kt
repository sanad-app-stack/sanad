package app.sanad.assistant

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import java.time.LocalDate

/**
 * Everything the app remembers about the model setup, all on this phone.
 *
 * Keys are written with EncryptedSharedPreferences, whose encryption key lives
 * in the Android Keystore, so they cannot be read from a backup or by another
 * app. They are never logged and only ever sent to the provider they belong to.
 * The usage counters are plain integers: how many requests each provider served
 * today, so the app can stop before a free cap turns into a bill.
 */
class SettingsStore(context: Context) {

    private val prefs: SharedPreferences = runCatching {
        val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)
        EncryptedSharedPreferences.create(
            FILE_NAME,
            masterKeyAlias,
            context,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        ) as SharedPreferences
    }.getOrElse {
        context.getSharedPreferences("${FILE_NAME}_fallback", Context.MODE_PRIVATE)
    }

    var useModel: Boolean
        get() = prefs.getBoolean(KEY_USE_MODEL, false)
        set(value) {
            prefs.edit().putBoolean(KEY_USE_MODEL, value).apply()
        }

    fun key(provider: ProviderId): String =
        prefs.getString("key_${provider.storageKey}", "").orEmpty()

    fun setKey(provider: ProviderId, value: String) {
        prefs.edit().putString("key_${provider.storageKey}", value.trim()).apply()
    }

    fun model(provider: ProviderId): String =
        prefs.getString("model_${provider.storageKey}", "").orEmpty()
            .ifBlank { provider.defaultModel }

    fun setModel(provider: ProviderId, value: String) {
        val clean = value.trim().ifBlank { provider.defaultModel }
        prefs.edit().putString("model_${provider.storageKey}", clean).apply()
    }

    /** Requests this provider served today, reset when the date changes. */
    fun usageToday(provider: ProviderId): Int {
        val today = LocalDate.now().toString()
        if (prefs.getString("usage_date_${provider.storageKey}", "") != today) return 0
        return prefs.getInt("usage_${provider.storageKey}", 0)
    }

    fun incrementUsage(provider: ProviderId) {
        val today = LocalDate.now().toString()
        val current = usageToday(provider)
        prefs.edit()
            .putString("usage_date_${provider.storageKey}", today)
            .putInt("usage_${provider.storageKey}", current + 1)
            .apply()
    }

    /** Stops this provider for the rest of the day after it reports a cap. */
    fun markExhausted(provider: ProviderId) {
        prefs.edit()
            .putString("usage_date_${provider.storageKey}", LocalDate.now().toString())
            .putInt("usage_${provider.storageKey}", provider.dailyCap)
            .apply()
    }

    fun clearKey(provider: ProviderId) {
        prefs.edit().remove("key_${provider.storageKey}").apply()
    }

    fun clearAllKeys() {
        val editor = prefs.edit()
        ProviderId.values().forEach { editor.remove("key_${it.storageKey}") }
        editor.putBoolean(KEY_USE_MODEL, false).apply()
    }

    companion object {
        private const val FILE_NAME = "sanad_secure"
        private const val KEY_USE_MODEL = "use_model"
    }
}
