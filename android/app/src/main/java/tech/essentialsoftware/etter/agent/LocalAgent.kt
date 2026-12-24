package tech.essentialsoftware.etter.agent

import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import tech.essentialsoftware.etter.data.SettingsStore
import tech.essentialsoftware.etter.mcp.JsonHttp
import tech.essentialsoftware.etter.mcp.McpHttpClient
import tech.essentialsoftware.etter.mcp.McpTool

class LocalAgent(private val settings: SettingsStore) {
    private val mcp = McpHttpClient(settings.mcpUrl, settings.mcpToken)
    private val tools = mutableListOf<McpTool>()
    private var started = false
    private var mcpUnavailable = false

    @Synchronized
    fun start() {
        if (started || mcpUnavailable) return
        try {
            mcp.initialize()
            tools.clear()
            tools.addAll(mcp.listTools())
            started = true
        } catch (_: Exception) {
            mcpUnavailable = true
        }
    }

    fun toolNames(): List<String> {
        start()
        return tools.map { it.name }
    }

    fun chat(input: String): String {
        validateModelConfiguration()
        start()
        val messages = mutableListOf(
            ChatMessage("system", SYSTEM_PROMPT),
            ChatMessage("user", input),
        )
        repeat(MAX_TOOL_ROUNDS) {
            val response = ollamaChat(messages)
            val content = response.optString("content", "")
            val calls = response.optJSONArray("tool_calls")
            if (calls == null || calls.length() == 0) return content
            val assistant = ChatMessage("assistant", content, calls)
            messages.add(assistant)
            for (index in 0 until calls.length()) {
                val call = calls.optJSONObject(index) ?: continue
                val function = call.optJSONObject("function") ?: call
                val name = function.optString("name", "")
                if (name.isEmpty()) continue
                val arguments = when (val value = function.opt("arguments")) {
                    is JSONObject -> value
                    is String -> try {
                        JSONObject(value)
                    } catch (_: Exception) {
                        JSONObject()
                    }
                    else -> JSONObject()
                }
                val callId = call.optString("id", "call_$index")
                val result = try {
                    mcp.callTool(name, arguments)
                } catch (error: Exception) {
                    "Error de la herramienta $name: ${error.message}"
                }
                messages.add(ChatMessage("tool", result, toolCallId = callId))
            }
        }
        return "El modelo superó el límite de rondas de herramientas"
    }

    private fun validateModelConfiguration() {
        if (!settings.modelUrl.isLoopbackHttpUrl()) {
            throw IllegalArgumentException(
                "El modelo Qwen debe usar Ollama en 127.0.0.1 o localhost",
            )
        }
        if (!settings.modelName.contains("qwen", ignoreCase = true)) {
            throw IllegalArgumentException("El modelo local debe ser de la familia Qwen")
        }
    }

    private fun ollamaChat(messages: List<ChatMessage>): JSONObject {
        val request = JSONObject()
            .put("model", settings.modelName)
            .put("messages", jsonArray(messages.map { it.toJson() }))
            .put("stream", false)
        if (tools.isNotEmpty()) {
            request.put("tools", jsonArray(tools.map { tool ->
                JSONObject()
                    .put("type", "function")
                    .put(
                        "function",
                        JSONObject()
                            .put("name", tool.name)
                            .put("description", tool.description)
                            .put("parameters", tool.inputSchema),
                    )
            }))
        }
        val response = try {
            JsonHttp.post("${settings.modelUrl}/api/chat", request)
        } catch (error: Exception) {
            throw IllegalStateException(
                "No se pudo conectar con Ollama en ${settings.modelUrl}. " +
                    "Comprueba que Ollama esté en ejecución y que el modelo esté descargado.",
                error,
            )
        }
        if (response.code !in 200..299) {
            throw IllegalStateException("Ollama HTTP ${response.code}: ${response.body}")
        }
        return JSONObject(response.body).getJSONObject("message")
    }

    private data class ChatMessage(
        val role: String,
        val content: String,
        val toolCalls: JSONArray? = null,
        val toolCallId: String? = null,
    ) {
        fun toJson(): JSONObject {
            val json = JSONObject().put("role", role).put("content", content)
            toolCalls?.let { json.put("tool_calls", it) }
            toolCallId?.let { json.put("tool_call_id", it) }
            return json
        }
    }

    companion object {
        private const val MAX_TOOL_ROUNDS = 8
        private const val SYSTEM_PROMPT =
            "Eres Etter, un asistente local de tareas diarias. Usa las herramientas MCP cuando sean necesarias. No inventes acciones. Responde en el idioma del usuario y sé breve."

        private fun jsonArray(values: List<JSONObject>): JSONArray {
            val array = JSONArray()
            values.forEach { value -> array.put(value) }
            return array
        }
    }
}

private fun String.isLoopbackHttpUrl(): Boolean {
    val uri = try {
        URI(this)
    } catch (_: Exception) {
        return false
    }
    return uri.scheme == "http" &&
        uri.userInfo == null &&
        uri.query == null &&
        uri.fragment == null &&
        (uri.host == "127.0.0.1" || uri.host == "localhost") &&
        (uri.port == -1 || uri.port > 0)
}
