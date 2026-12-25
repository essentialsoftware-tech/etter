package com.sameerasw.overcast.mcp

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class McpTool(
    val name: String,
    val description: String,
    val inputSchema: JSONObject,
)

data class McpResource(
    val uri: String,
    val name: String,
    val description: String? = null,
    val mimeType: String? = null,
)

data class McpPrompt(
    val name: String,
    val description: String,
    val arguments: List<McpPromptArgument> = emptyList(),
)

data class McpPromptArgument(
    val name: String,
    val description: String? = null,
    val required: Boolean = false,
)

interface McpServer {
    val name: String
    val version: String
    val tools: Flow<List<McpTool>>
    val resources: Flow<List<McpResource>>
    val prompts: Flow<List<McpPrompt>>

    suspend fun connect()
    suspend fun listTools(): List<McpTool>
    suspend fun callTool(name: String, arguments: JSONObject): JSONObject
    suspend fun listResources(): List<McpResource>
    suspend fun readResource(uri: String): JSONObject
    suspend fun listPrompts(): List<McpPrompt>
    suspend fun getPrompt(name: String, arguments: JSONObject): JSONObject
}

enum class McpConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    ERROR,
}

data class McpServerConfig(
    val name: String,
    val endpoint: String,
    val token: String? = null,
)

class McpManager {
    private val _servers = MutableStateFlow<List<McpServer>>(emptyList())
    val servers = _servers.asStateFlow()

    private val _connectionStates = MutableStateFlow<Map<String, McpConnectionState>>(emptyMap())
    val connectionStates = _connectionStates.asStateFlow()

    private val _tools = MutableStateFlow<List<McpTool>>(emptyList())
    val tools = _tools.asStateFlow()

    init {
        registerAppTools()
    }

    suspend fun connectServer(config: McpServerConfig): String {
        _connectionStates.value = _connectionStates.value + (config.name to McpConnectionState.CONNECTING)
        return try {
            val server = McpHttpClient(config.name, config.endpoint, config.token)
            server.connect()
            _servers.value = _servers.value.filterNot { it.name == config.name } + server
            _connectionStates.value = _connectionStates.value + (config.name to McpConnectionState.CONNECTED)
            config.name
        } catch (error: Exception) {
            _connectionStates.value = _connectionStates.value + (config.name to McpConnectionState.ERROR)
            throw error
        }
    }

    suspend fun disconnectServer(serverId: String) {
        _servers.value = _servers.value.filterNot { it.name == serverId }
        _connectionStates.value = _connectionStates.value - serverId
    }

    private fun registerAppTools() {
        _tools.value = listOf(
            tool(
                "send_matrix_message",
                "Send a message via Matrix",
                mapOf(
                    "room_id" to schemaString(),
                    "message" to schemaString(),
                ),
                listOf("room_id", "message"),
            ),
            tool(
                "send_email",
                "Send an email",
                mapOf(
                    "to" to schemaArray(),
                    "subject" to schemaString(),
                    "body" to schemaString(),
                ),
                listOf("to", "subject", "body"),
            ),
            tool(
                "get_calendar_events",
                "Get calendar events",
                mapOf(
                    "start_date" to schemaString(),
                    "end_date" to schemaString(),
                ),
            ),
            tool(
                "search_contacts",
                "Search contacts",
                mapOf("query" to schemaString()),
                listOf("query"),
            ),
            tool(
                "get_health_data",
                "Get health data",
                mapOf("data_type" to schemaString()),
            ),
            tool(
                "browser_navigate",
                "Navigate browser to URL",
                mapOf("url" to schemaString()),
                listOf("url"),
            ),
        )
    }

    private fun tool(
        name: String,
        description: String,
        properties: Map<String, JSONObject>,
        required: List<String> = emptyList(),
    ): McpTool {
        val propertiesJson = JSONObject()
        properties.forEach { (key, value) -> propertiesJson.put(key, value) }
        val requiredJson = JSONArray()
        required.forEach { requiredJson.put(it) }
        return McpTool(
            name = name,
            description = description,
            inputSchema = JSONObject()
                .put("type", "object")
                .put("properties", propertiesJson)
                .put("required", requiredJson),
        )
    }

    private fun schemaString() = JSONObject().put("type", "string")

    private fun schemaArray() = JSONObject().put("type", "array")
}
