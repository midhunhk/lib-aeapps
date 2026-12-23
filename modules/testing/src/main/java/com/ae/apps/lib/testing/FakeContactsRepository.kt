/*
 * Copyright (c) 2026 Midhun Harikumar
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */
package com.ae.apps.lib.testing

import com.ae.apps.lib.api.contacts.ContactsRepository
import com.ae.apps.lib.common.models.ContactInfo
import com.ae.apps.lib.common.models.PhoneNumber
import kotlin.random.Random
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

/**
 * An in-memory [ContactsRepository] for tests. It needs no device, no permission and no
 * dispatcher.
 *
 * Set [contacts] to change the address book; [observeContacts] emits the new list. Phone numbers
 * come from each contact's [ContactInfo.phoneNumbers]. Set [error] to make every call throw it,
 * for example a [SecurityException] to act out a missing permission.
 *
 * ```
 * val repository = FakeContactsRepository(listOf(testContact(id = "1", name = "Ann")))
 * ```
 */
public class FakeContactsRepository(
    contacts: List<ContactInfo> = emptyList(),
    /** Maps raw contact ids to contact ids, for [findContactIdByRawContactId]. */
    public var rawContactIds: Map<String, String> = emptyMap()
) : ContactsRepository {

    private val state = MutableStateFlow(contacts)

    /** The address book. Changing it is seen by every collector of [observeContacts]. */
    public var contacts: List<ContactInfo>
        get() = state.value
        set(value) {
            state.value = value
        }

    /** When set, every call throws this instead of returning. */
    public var error: Throwable? = null

    private fun checkError() {
        error?.let { throw it }
    }

    private fun List<ContactInfo>.filtered(withPhoneNumbersOnly: Boolean) =
        if (withPhoneNumbersOnly) {
            filter {
                it.hasPhoneNumber
            }
        } else {
            this
        }

    override suspend fun getContacts(withPhoneNumbersOnly: Boolean): List<ContactInfo> {
        checkError()
        return contacts.filtered(withPhoneNumbersOnly)
    }

    override fun observeContacts(withPhoneNumbersOnly: Boolean): Flow<List<ContactInfo>> = state
        .onStart { checkError() }
        .map { it.filtered(withPhoneNumbersOnly) }
        .distinctUntilChanged()

    override suspend fun getContact(contactId: String): ContactInfo? {
        checkError()
        return contacts.firstOrNull { it.id == contactId }
    }

    override suspend fun getRandomContact(
        withPhoneNumbersOnly: Boolean,
        random: Random
    ): ContactInfo? {
        checkError()
        return contacts.filtered(withPhoneNumbersOnly).randomOrNull(random)
    }

    override suspend fun getPhoneNumbers(contactId: String): List<PhoneNumber> {
        checkError()
        return getContact(contactId)?.phoneNumbers.orEmpty()
    }

    override suspend fun findContactIdByPhoneNumber(phoneNumber: String): String? {
        checkError()
        val digits = phoneNumber.filter { it.isDigit() }
        if (digits.isEmpty()) {
            return null
        }
        return contacts.firstOrNull { contact ->
            contact.phoneNumbers.orEmpty().any { it.unformattedNumber == digits }
        }?.id
    }

    override suspend fun findContactIdByRawContactId(rawContactId: String): String? {
        checkError()
        return rawContactIds[rawContactId]
    }
}
