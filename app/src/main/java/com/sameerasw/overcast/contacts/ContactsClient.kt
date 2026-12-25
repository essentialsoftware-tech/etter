package com.sameerasw.overcast.contacts

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class Contact(
    val id: String,
    val displayName: String,
    val givenName: String?,
    val familyName: String?,
    val emails: List<Email> = emptyList(),
    val phones: List<Phone> = emptyList(),
    val organizations: List<Organization> = emptyList(),
    val photoUri: String? = null
)

data class Email(val address: String, val type: String = "home")
data class Phone(val number: String, val type: String = "mobile")
data class Organization(val name: String, val title: String? = null)

interface ContactsClient {
    val contacts: Flow<List<Contact>>
    val searchResults: Flow<List<Contact>>

    suspend fun fetchContacts()
    suspend fun searchContacts(query: String): List<Contact>
    suspend fun getContact(contactId: String): Contact?
    suspend fun addContact(contact: Contact): String
    suspend fun updateContact(contact: Contact)
    suspend fun deleteContact(contactId: String)
}

class ContactsClientImpl : ContactsClient {
    private val _contacts = MutableStateFlow<List<Contact>>(emptyList())
    override val contacts = _contacts.asStateFlow()

    private val _searchResults = MutableStateFlow<List<Contact>>(emptyList())
    override val searchResults = _searchResults.asStateFlow()

    override suspend fun fetchContacts() {
        // TODO: Implementar fetch via ContactsContract
    }

    override suspend fun searchContacts(query: String): List<Contact> {
        // TODO: Implementar búsqueda
        return emptyList()
    }

    override suspend fun getContact(contactId: String): Contact? {
        // TODO: Implementar obtencion de contacto
        return null
    }

    override suspend fun addContact(contact: Contact): String {
        // TODO: Implementar adición
        return "contact_placeholder"
    }

    override suspend fun updateContact(contact: Contact) {
        // TODO: Implementar actualización
    }

    override suspend fun deleteContact(contactId: String) {
        // TODO: Implementar eliminación
    }
}
