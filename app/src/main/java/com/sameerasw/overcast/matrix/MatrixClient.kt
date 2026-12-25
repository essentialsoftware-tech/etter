package com.sameerasw.overcast.matrix

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MatrixEvent(
    val id: String,
    val sender: String,
    val body: String,
    val timestamp: Long,
    val type: EventType
)

enum class EventType {
    MESSAGE, CALL_INVITE, CALL_ANSWER, CALL_HANGUP, REACTION, EDIT
}

data class MatrixRoom(
    val id: String,
    val name: String,
    val isDirect: Boolean,
    val lastEvent: MatrixEvent? = null
)

interface MatrixClient {
    val connectionState: Flow<ConnectionState>
    val rooms: Flow<List<MatrixRoom>>
    val events: Flow<List<MatrixEvent>>

    suspend fun connect(homeserver: String, accessToken: String, userId: String)
    suspend fun disconnect()
    suspend fun sendMessage(roomId: String, body: String)
    suspend fun inviteToCall(roomId: String)
    suspend fun answerCall(callId: String)
    suspend fun hangupCall(callId: String)
    suspend fun joinRoom(roomIdOrAlias: String)
    suspend fun createRoom(name: String, isDirect: Boolean = false): String
}

enum class ConnectionState {
    DISCONNECTED, CONNECTING, CONNECTED, ERROR
}

class MatrixClientImpl : MatrixClient {
    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    override val connectionState = _connectionState.asStateFlow()

    private val _rooms = MutableStateFlow<List<MatrixRoom>>(emptyList())
    override val rooms = _rooms.asStateFlow()

    private val _events = MutableStateFlow<List<MatrixEvent>>(emptyList())
    override val events = _events.asStateFlow()

    override suspend fun connect(homeserver: String, accessToken: String, userId: String) {
        _connectionState.value = ConnectionState.CONNECTING
        // TODO: Implementar conexión real con Matrix SDK o API REST
        _connectionState.value = ConnectionState.CONNECTED
    }

    override suspend fun disconnect() {
        _connectionState.value = ConnectionState.DISCONNECTED
    }

    override suspend fun sendMessage(roomId: String, body: String) {
        // TODO: Implementar envío de mensaje
    }

    override suspend fun inviteToCall(roomId: String) {
        // TODO: Implementar invitación a llamada
    }

    override suspend fun answerCall(callId: String) {
        // TODO: Implementar respuesta a llamada
    }

    override suspend fun hangupCall(callId: String) {
        // TODO: Implementar colgar llamada
    }

    override suspend fun joinRoom(roomIdOrAlias: String) {
        // TODO: Implementar unirse a sala
    }

    override suspend fun createRoom(name: String, isDirect: Boolean): String {
        // TODO: Implementar creación de sala
        return "!placeholder:matrix.org"
    }
}
