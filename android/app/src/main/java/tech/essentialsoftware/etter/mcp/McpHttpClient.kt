package tech.essentialsoftware.etter.mcp

import org.json.JSONArray
import org.json.JSONObject

data class McpTool(
    val name: String,
    val description: String,
    val inputSchema: JSONObject,
)

class McpHttpClient(
    private val endpoint: String,
    private val token: String = "",
) {
    private var sessionId: String? = null
    private var nextId = 1L

    fun initialize() {
        rpc(
            "initialize",
            JSONObject()
                .put("protocolVersion", PROTOCOL_VERSION)
                .put("capabilities", JSONObject().put("tools", JSONObject()))
                .put(
                    "clientInfo",
                    JSONObject().put("name", "etter-android").put("version", "0.1.0"),
                ),
        )
        notify("notifications/initialized", JSONObject())
    }

    fun listTools(): List<McpTool> {
        val result = rpc("tools/list", JSONObject())
        val tools = result.optJSONArray("tools") ?: JSONArray()
        return (0 until tools.length()).map { index ->
            val tool = tools.getJSONObject(index)
            McpTool(
                name = tool.getString("name"),
                description = tool.optString("description", ""),
                inputSchema = tool.optJSONObject("inputSchema") ?: JSONObject(),
            )
        }
    }

    fun callTool(name: String, arguments: JSONObject): String {
        val result = rpc(
            "tools/call",
            JSONObject().put("name", name).put("arguments", arguments),
        )
        val content = result.optJSONArray("content")
        if (content != null) {
            val text = (0 until content.length()).mapNotNull { index ->
                content.optJSONObject(index)?.optString("text", "")?.takeIf { it.isNotEmpty() }
            }
            if (text.isNotEmpty()) return text.joinToString("\n")
        }
        return result.toString()
    }

    private fun rpc(method: String, params: JSONObject): JSONObject {
        val request = JSONObject()
            .put("jsonrpc", "2.0")
            .put("id", nextId++)
            .put("method", method)
            .put("params", params)
        return send(request, expectResponse = true) ?: JSONObject()
    }

    private fun notify(method: String, params: JSONObject) {
        val request = JSONObject()
            .put("jsonrpc", "2.0")
            .put("method", method)
            .put("params", params)
        send(request, expectResponse = false)
    }

    private fun send(request: JSONObject, expectResponse: Boolean): JSONObject? {
        val headers = mutableMapOf<String, String>()
        if (token.isNotBlank()) headers["Authorization"] = "Bearer $token"
        sessionId?.let { headers["Mcp-Session-Id"] = it }
        val response = JsonHttp.post(endpoint, request, headers, timeoutMs = 10_000)
        response.headers.entries.firstOrNull { (name, _) ->
            name.equals("Mcp-Session-Id", ignoreCase = true)
        }?.let { sessionId = it.value }
        if (response.code !in 200..299) {
            throw IllegalStateException("MCP HTTP ${response.code}: ${response.body}")
        }
        if (!expectResponse || response.body.isBlank()) return null
        val payload = parsePayload(response.body)
        if (payload.has("error")) {
            throw IllegalStateException("Error MCP: ${payload.getJSONObject("error")}")
        }
        return payload.optJSONObject("result") ?: JSONObject()
    }

    companion object {
        private const val PROTOCOL_VERSION = "2025-03-26"

        private fun parsePayload(body: String): JSONObject {
            val events = body.lineSequence()
                .filter { it.startsWith("data:") }
                .map { it.removePrefix("data:").trim() }
                .toList()
            return JSONObject(if (events.isEmpty()) body else events.last())
        }
    }
}
