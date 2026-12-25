package com.sameerasw.overcast.weather.ai

import androidx.annotation.StringRes
import com.sameerasw.overcast.R

data class AiProvider(
    val id: String,
    val displayName: String,
    val defaultModel: String,
    val defaultBaseUrl: String?,
    val signupUrl: String?,
    val needsBaseUrl: Boolean = false,
    val requiresApiKey: Boolean = true,
    @param:StringRes val descriptionRes: Int? = null,
) {
    val isOff: Boolean get() = id == AiProviders.OFF_ID
    val isOnDevice: Boolean get() = id == AiProviders.ON_DEVICE_ID
    val isLocal: Boolean get() = id in AiProviders.LOCAL_PROVIDER_IDS
}

object AiProviders {
    const val OFF_ID = "off"
    const val ON_DEVICE_ID = "ondevice"
    const val OLLAMA_ID = "ollama"
    const val LMSTUDIO_ID = "lmstudio"
    const val LOCAL_AI_ID = "localai"

    val LOCAL_PROVIDER_IDS = setOf(OLLAMA_ID, LMSTUDIO_ID, LOCAL_AI_ID)

    val off = AiProvider(
        id = OFF_ID,
        displayName = "",
        defaultModel = "",
        defaultBaseUrl = null,
        signupUrl = null,
    )
    val onDevice = AiProvider(
        id = ON_DEVICE_ID,
        displayName = "",
        defaultModel = "gemini-nano",
        defaultBaseUrl = null,
        signupUrl = null,
        requiresApiKey = false,
        descriptionRes = R.string.ai_about_ondevice,
    )
    val gemini = AiProvider(
        id = "gemini",
        displayName = "Gemini (AI Studio)",
        defaultModel = "gemini-3.5-flash-lite",
        defaultBaseUrl = null,
        signupUrl = "https://aistudio.google.com/apikey",
        descriptionRes = R.string.ai_about_gemini,
    )
    val openai = AiProvider(
        id = "openai",
        displayName = "OpenAI",
        defaultModel = "gpt-4o-mini",
        defaultBaseUrl = "https://api.openai.com/v1",
        signupUrl = "https://platform.openai.com/api-keys",
        descriptionRes = R.string.ai_about_openai,
        needsBaseUrl = true,
    )
    val openrouter = AiProvider(
        id = "openrouter",
        displayName = "OpenRouter",
        defaultModel = "google/gemini-2.5-flash-lite",
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        signupUrl = "https://openrouter.ai/keys",
        descriptionRes = R.string.ai_about_openrouter,
        needsBaseUrl = true,
    )
    val anthropic = AiProvider(
        id = "anthropic",
        displayName = "Anthropic",
        defaultModel = "claude-3-5-haiku-latest",
        defaultBaseUrl = "https://api.anthropic.com/v1",
        signupUrl = "https://console.anthropic.com/settings/keys",
        needsBaseUrl = true,
    )
    val deepseek = AiProvider(
        id = "deepseek",
        displayName = "DeepSeek",
        defaultModel = "deepseek-chat",
        defaultBaseUrl = "https://api.deepseek.com/v1",
        signupUrl = "https://platform.deepseek.com/",
        needsBaseUrl = true,
    )
    val groq = AiProvider(
        id = "groq",
        displayName = "Groq",
        defaultModel = "llama-3.1-8b-instant",
        defaultBaseUrl = "https://api.groq.com/openai/v1",
        signupUrl = "https://console.groq.com/keys",
        needsBaseUrl = true,
    )
    val ollama = AiProvider(
        id = OLLAMA_ID,
        displayName = "Ollama (Local)",
        defaultModel = "llama3.2",
        defaultBaseUrl = "http://localhost:11434/v1",
        signupUrl = null,
        requiresApiKey = false,
        needsBaseUrl = true,
    )
    val lmstudio = AiProvider(
        id = LMSTUDIO_ID,
        displayName = "LM Studio (Local)",
        defaultModel = "local-model",
        defaultBaseUrl = "http://localhost:1234/v1",
        signupUrl = null,
        requiresApiKey = false,
        needsBaseUrl = true,
    )
    val localai = AiProvider(
        id = LOCAL_AI_ID,
        displayName = "LocalAI",
        defaultModel = "ggml-model",
        defaultBaseUrl = "http://localhost:8080/v1",
        signupUrl = null,
        requiresApiKey = false,
        needsBaseUrl = true,
    )

    val all: List<AiProvider> = listOf(
        off, onDevice, gemini, openai, openrouter, anthropic, deepseek, groq,
        ollama, lmstudio, localai
    )

    fun byId(id: String?): AiProvider = all.firstOrNull { it.id == id } ?: off
}
