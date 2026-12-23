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
import com.ae.apps.lib.common.models.ContactLabel
import com.ae.apps.lib.common.models.PhoneNumber
import kotlin.random.Random
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

/**
 * An in-memory [ContactsRepository] for tests. It needs no device, no permission and no
 * dispatcher.
 *
 * Set [contacts] to change the address book; [observeContacts] emits the new list. Phone numbers
 * come from each contact's [ContactInfo.phoneNumbers], and [getContactByLookupKey] matches
 * [ContactInfo.lookupKey]. Set [labels] to change the labels; a
 * contact has the labels listed in its [ContactInfo.labelIds], and member counts are worked out
 * from those. Set [error] to make every call throw it, for example a [SecurityException] to act
 * out a missing permission.
 *
 * ```
 * val repository = FakeContactsRepository(
 *     contacts = listOf(testContact(id = "1", name = "Ann", labelIds = listOf("7"))),
 *     labels = listOf(testLabel(id = "7", title = "Book club"))
 * )
 * ```
 */
public class FakeContactsRepository(
    contacts: List<ContactInfo> = emptyList(),
    labels: List<ContactLabel> = emptyList(),
    /** Maps raw contact ids to contact ids, for [findContactIdByRawContactId]. */
    public var rawContactIds: Map<String, String> = emptyMap()
) : ContactsRepository {

    private val state = MutableStateFlow(contacts)
    private val labelState = MutableStateFlow(labels)

    /**
     * The labels. Their [ContactLabel.memberCount] is ignored: [getLabels] counts the contacts
     * whose [ContactInfo.labelIds] list the label. Changing it is seen by [observeLabels].
     */
    public var labels: List<ContactLabel>
        get() = labelState.value
        set(value) {
            labelState.value = value
        }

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

    override suspend fun getContactByLookupKey(
        lookupKey: String,
        contactIdHint: String?
    ): ContactInfo? {
        checkError()
        if (lookupKey.isBlank()) {
            return null
        }
        return contacts.firstOrNull { it.lookupKey == lookupKey }
    }

    override suspend fun getRandomContact(
        withPhoneNumbersOnly: Boolean,
        random: Random,
        labelId: String?
    ): ContactInfo? {
        checkError()
        val candidates = if (labelId == null) contacts else contacts.inLabel(labelId)
        return candidates.filtered(withPhoneNumbersOnly).randomOrNull(random)
    }

    override suspend fun getLabels(): List<ContactLabel> {
        checkError()
        return countedLabels(labels, contacts)
    }

    override fun observeLabels(): Flow<List<ContactLabel>> =
        combine(labelState, state, ::countedLabels)
            .onStart { checkError() }
            .distinctUntilChanged()

    override suspend fun getContactsInLabel(
        labelId: String,
        withPhoneNumbersOnly: Boolean
    ): List<ContactInfo> {
        checkError()
        return contacts.inLabel(labelId).filtered(withPhoneNumbersOnly)
    }

    private fun List<ContactInfo>.inLabel(labelId: String) = filter {
        labelId in
            it.labelIds.orEmpty()
    }

    private fun countedLabels(labels: List<ContactLabel>, contacts: List<ContactInfo>) = labels
        .map { label -> label.copy(memberCount = contacts.inLabel(label.id).size) }
        .sortedWith(
            compareBy(String.CASE_INSENSITIVE_ORDER, ContactLabel::title).thenBy {
                it.accountName.orEmpty()
            }
        )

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
