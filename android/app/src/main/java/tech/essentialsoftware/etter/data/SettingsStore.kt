package tech.essentialsoftware.etter.data

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class SettingsStore(context: Context) {
    private val preferences = EncryptedSharedPreferences.create(
        context,
        "etter_settings",
        MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    var mcpUrl: String
        get() = preferences.getString(KEY_MCP_URL, DEFAULT_MCP_URL) ?: DEFAULT_MCP_URL
        set(value) = preferences.edit().putString(KEY_MCP_URL, value.trim()).apply()

    var mcpToken: String
        get() = preferences.getString(KEY_MCP_TOKEN, "") ?: ""
        set(value) = preferences.edit().putString(KEY_MCP_TOKEN, value).apply()

    var modelUrl: String
        get() = preferences.getString(KEY_MODEL_URL, DEFAULT_MODEL_URL) ?: DEFAULT_MODEL_URL
        set(value) = preferences.edit().putString(KEY_MODEL_URL, value.trim().trimEnd('/')).apply()

    var modelName: String
        get() = preferences.getString(KEY_MODEL_NAME, DEFAULT_MODEL_NAME) ?: DEFAULT_MODEL_NAME
        set(value) = preferences.edit().putString(KEY_MODEL_NAME, value.trim()).apply()

    companion object {
        private const val KEY_MCP_URL = "mcp_url"
        private const val KEY_MCP_TOKEN = "mcp_token"
        private const val KEY_MODEL_URL = "model_url"
        private const val KEY_MODEL_NAME = "model_name"
        private const val DEFAULT_MCP_URL = "http://127.0.0.1:8000/mcp"
        private const val DEFAULT_MODEL_URL = "http://127.0.0.1:11434"
        private const val DEFAULT_MODEL_NAME = "qwen2.5:1.5b"
    }
}
