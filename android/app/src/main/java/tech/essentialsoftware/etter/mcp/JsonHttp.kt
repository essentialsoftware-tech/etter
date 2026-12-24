package tech.essentialsoftware.etter.mcp

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class HttpResult(
    val code: Int,
    val body: String,
    val headers: Map<String, String>,
)

object JsonHttp {
    fun post(
        url: String,
        payload: JSONObject,
        headers: Map<String, String> = emptyMap(),
        timeoutMs: Int = 120_000,
    ): HttpResult {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.requestMethod = "POST"
        connection.connectTimeout = timeoutMs
        connection.readTimeout = timeoutMs
        connection.doOutput = true
        connection.instanceFollowRedirects = false
        connection.setRequestProperty("Content-Type", "application/json")
        connection.setRequestProperty("Accept", "application/json, text/event-stream")
        headers.forEach { (name, value) -> connection.setRequestProperty(name, value) }
        connection.outputStream.use { output ->
            output.write(payload.toString().toByteArray(Charsets.UTF_8))
        }
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
        val responseHeaders = connection.headerFields.mapNotNull { (name, values) ->
            name?.let { it to values.joinToString(",") }
        }.toMap()
        connection.disconnect()
        return HttpResult(code, body, responseHeaders)
    }
}
