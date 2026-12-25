package com.sameerasw.overcast.mcp

import com.sameerasw.overcast.weather.provider.ProviderHttp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

class McpHttpClient(
    override val name: String,
    private val endpoint: String,
    private val token: String?,
) : McpServer {
    override var version: String = "2025-03-26"
        private set

    private val _tools = MutableStateFlow<List<McpTool>>(emptyList())
    override val tools: Flow<List<McpTool>> = _tools.asStateFlow()

    private val _resources = MutableStateFlow<List<McpResource>>(emptyList())
    override val resources: Flow<List<McpResource>> = _resources.asStateFlow()

    private val _prompts = MutableStateFlow<List<McpPrompt>>(emptyList())
    override val prompts: Flow<List<McpPrompt>> = _prompts.asStateFlow()

    private var nextId = 1

    override suspend fun connect() {
        val result = rpc(
            "initialize",
            JSONObject()
                .put("protocolVersion", version)
                .put("capabilities", JSONObject())
                .put(
                    "clientInfo",
                    JSONObject()
                        .put("name", "Overcast")
                        .put("version", "1.0"),
                ),
        )
        version = result.optString("protocolVersion", version)
        listTools()
        try {
            listResources()
        } catch (_: Exception) {
        }
        try {
            listPrompts()
        } catch (_: Exception) {
        }
    }

    override suspend fun listTools(): List<McpTool> {
        val result = rpc("tools/list", JSONObject())
        val parsed = parseTools(result.optJSONArray("tools"))
        _tools.value = parsed
        return parsed
    }

    override suspend fun callTool(name: String, arguments: JSONObject): JSONObject = rpc(
        "tools/call",
        JSONObject()
            .put("name", name)
            .put("arguments", arguments),
    )

    override suspend fun listResources(): List<McpResource> {
        val result = rpc("resources/list", JSONObject())
        val parsed = parseResources(result.optJSONArray("resources"))
        _resources.value = parsed
        return parsed
    }

    override suspend fun readResource(uri: String): JSONObject = rpc(
        "resources/read",
        JSONObject().put("uri", uri),
    )

    override suspend fun listPrompts(): List<McpPrompt> {
        val result = rpc("prompts/list", JSONObject())
        val parsed = parsePrompts(result.optJSONArray("prompts"))
        _prompts.value = parsed
        return parsed
    }

    override suspend fun getPrompt(name: String, arguments: JSONObject): JSONObject = rpc(
        "prompts/get",
        JSONObject()
            .put("name", name)
            .put("arguments", arguments),
    )

    private suspend fun rpc(method: String, params: JSONObject): JSONObject {
        val request = JSONObject()
            .put("jsonrpc", "2.0")
            .put("id", nextId++)
            .put("method", method)
            .put("params", params)
        val headers = mutableMapOf(
            "Accept" to "application/json, text/event-stream",
            "Content-Type" to "application/json",
        )
        token?.takeIf { it.isNotBlank() }?.let { headers["Authorization"] = "Bearer $it" }
        val response = ProviderHttp.postForResponse(endpoint, request.toString(), headers)
        if (response.code !in 200..299) {
            throw IllegalStateException("MCP HTTP ${response.code}: ${response.body}")
        }
        val message = parseResponse(response.body)
        message.optJSONObject("error")?.let {
            throw IllegalStateException(it.optString("message", "MCP request failed"))
        }
        return message.optJSONObject("result") ?: JSONObject()
    }

    private fun parseResponse(body: String): JSONObject {
        val trimmed = body.trim()
        if (trimmed.startsWith("{")) return JSONObject(trimmed)
        val data = trimmed.lineSequence()
            .filter { it.startsWith("data:") }
            .map { it.removePrefix("data:").trim() }
            .lastOrNull()
            ?: throw IllegalArgumentException("Invalid MCP response")
        return JSONObject(data)
    }

    private fun parseTools(array: JSONArray?): List<McpTool> {
        if (array == null) return emptyList()
        return (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            val name = item.optString("name").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            McpTool(
                name = name,
                description = item.optString("description"),
                inputSchema = item.optJSONObject("inputSchema") ?: JSONObject(),
            )
        }
    }

    private fun parseResources(array: JSONArray?): List<McpResource> {
        if (array == null) return emptyList()
        return (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            val uri = item.optString("uri").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            McpResource(
                uri = uri,
                name = item.optString("name"),
                description = item.optString("description").ifBlank { null },
                mimeType = item.optString("mimeType").ifBlank { null },
            )
        }
    }

    private fun parsePrompts(array: JSONArray?): List<McpPrompt> {
        if (array == null) return emptyList()
        return (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            val name = item.optString("name").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val arguments = item.optJSONArray("arguments")?.let { args ->
                (0 until args.length()).mapNotNull { argIndex ->
                    val arg = args.optJSONObject(argIndex) ?: return@mapNotNull null
                    val argName = arg.optString("name").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    McpPromptArgument(
                        name = argName,
                        description = arg.optString("description").ifBlank { null },
                        required = arg.optBoolean("required"),
                    )
                }
            }.orEmpty()
            McpPrompt(
                name = name,
                description = item.optString("description"),
                arguments = arguments,
            )
        }
    }
}
