package com.sameerasw.overcast.email

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Date

data class EmailAccount(
    val id: String,
    val email: String,
    val displayName: String,
    val imapHost: String,
    val imapPort: Int,
    val smtpHost: String,
    val smtpPort: Int,
    val useSSL: Boolean = true
)

data class EmailMessage(
    val id: String,
    val accountId: String,
    val from: String,
    val to: List<String>,
    val cc: List<String>,
    val subject: String,
    val body: String,
    val isHtml: Boolean,
    val date: Date,
    val isRead: Boolean = false,
    val attachments: List<EmailAttachment> = emptyList()
)

data class EmailAttachment(
    val filename: String,
    val contentType: String,
    val size: Long,
    val data: ByteArray? = null
)

interface EmailClient {
    val accounts: Flow<List<EmailAccount>>
    val messages: Flow<List<EmailMessage>>

    suspend fun addAccount(account: EmailAccount, password: String)
    suspend fun removeAccount(accountId: String)
    suspend fun fetchMessages(accountId: String, folder: String = "INBOX", limit: Int = 50)
    suspend fun sendMessage(accountId: String, to: List<String>, subject: String, body: String, isHtml: Boolean = false)
    suspend fun replyTo(accountId: String, messageId: String, body: String)
    suspend fun markAsRead(accountId: String, messageId: String)
    suspend fun deleteMessage(accountId: String, messageId: String)
}

class EmailClientImpl : EmailClient {
    private val _accounts = MutableStateFlow<List<EmailAccount>>(emptyList())
    override val accounts = _accounts.asStateFlow()

    private val _messages = MutableStateFlow<List<EmailMessage>>(emptyList())
    override val messages = _messages.asStateFlow()

    override suspend fun addAccount(account: EmailAccount, password: String) {
        // TODO: Implementar adición de cuenta con validación
        val current = _accounts.value.toMutableList()
        current.add(account)
        _accounts.value = current
    }

    override suspend fun removeAccount(accountId: String) {
        _accounts.value = _accounts.value.filter { it.id != accountId }
    }

    override suspend fun fetchMessages(accountId: String, folder: String, limit: Int) {
        // TODO: Implementar fetch via IMAP
    }

    override suspend fun sendMessage(accountId: String, to: List<String>, subject: String, body: String, isHtml: Boolean) {
        // TODO: Implementar envío via SMTP
    }

    override suspend fun replyTo(accountId: String, messageId: String, body: String) {
        // TODO: Implementar respuesta
    }

    override suspend fun markAsRead(accountId: String, messageId: String) {
        // TODO: Implementar marcar como leído
    }

    override suspend fun deleteMessage(accountId: String, messageId: String) {
        // TODO: Implementar eliminación
    }
}
