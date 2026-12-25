package com.sameerasw.overcast.notifications

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class OvercastNotificationListener : NotificationListenerService() {
    companion object {
        private val _notifications = MutableStateFlow<List<AppNotification>>(emptyList())
        val notifications = _notifications.asStateFlow()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn?.let { notification ->
            val appNotification = AppNotification(
                id = notification.key,
                packageName = notification.packageName,
                appName = runCatching {
                    val info = packageManager.getApplicationInfo(notification.packageName, 0)
                    packageManager.getApplicationLabel(info).toString()
                }.getOrNull() ?: notification.packageName,
                title = notification.notification.extras.getString("android.title") ?: "",
                text = notification.notification.extras.getString("android.text") ?: "",
                timestamp = notification.postTime,
                isOngoing = notification.isOngoing,
                priority = notification.notification.priority
            )
            _notifications.value = _notifications.value + appNotification
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn?.let { notification ->
            _notifications.value = _notifications.value.filter { it.id != notification.key }
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        // Load existing notifications
        activeNotifications?.forEach { sbn ->
            onNotificationPosted(sbn)
        }
    }
}
