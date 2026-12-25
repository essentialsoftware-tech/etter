package com.sameerasw.overcast.notifications

import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AppNotification(
    val id: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val timestamp: Long,
    val isOngoing: Boolean,
    val priority: Int
)

interface NotificationReader {
    val notifications: Flow<List<AppNotification>>
    val isListening: Flow<Boolean>

    suspend fun startListening()
    suspend fun stopListening()
    suspend fun getNotificationsForPackage(packageName: String): List<AppNotification>
    suspend fun cancelNotification(key: String)
}

class NotificationReaderImpl : NotificationReader {
    private val _notifications = MutableStateFlow<List<AppNotification>>(emptyList())
    override val notifications = _notifications.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    override val isListening = _isListening.asStateFlow()

    override suspend fun startListening() {
        // TODO: Requiere NotificationListenerService
        _isListening.value = true
    }

    override suspend fun stopListening() {
        _isListening.value = false
    }

    override suspend fun getNotificationsForPackage(packageName: String): List<AppNotification> {
        return _notifications.value.filter { it.packageName == packageName }
    }

    override suspend fun cancelNotification(key: String) {
        // TODO: Implementar cancelación
    }
}
