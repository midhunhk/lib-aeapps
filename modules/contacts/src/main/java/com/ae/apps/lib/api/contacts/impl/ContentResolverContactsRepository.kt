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
package com.ae.apps.lib.api.contacts.impl

import android.content.ContentResolver
import android.content.res.Resources
import android.database.ContentObserver
import android.net.Uri
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.Contacts
import android.provider.ContactsContract.Data
import android.provider.ContactsContract.Groups
import android.provider.ContactsContract.PhoneLookup
import android.provider.ContactsContract.RawContacts
import com.ae.apps.lib.api.contacts.ContactsRepository
import com.ae.apps.lib.common.models.ContactInfo
import com.ae.apps.lib.common.models.ContactLabel
import com.ae.apps.lib.common.models.PhoneNumber
import kotlin.random.Random
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** [ContactsRepository] backed by the Contacts provider. Holds no state between calls. */
internal class ContentResolverContactsRepository(
    private val contentResolver: ContentResolver,
    private val resources: Resources?,
    private val ioDispatcher: CoroutineDispatcher
) : ContactsRepository {

    override suspend fun getContacts(withPhoneNumbersOnly: Boolean): List<ContactInfo> =
        withContext(ioDispatcher) {
            contentResolver.query(
                Contacts.CONTENT_URI,
                ContactsQueries.CONTACT_COLUMNS,
                if (withPhoneNumbersOnly) ContactsQueries.SELECT_WITH_PHONE_NUMBER else null,
                null,
                null
            )?.use { it.toContactList() }.orEmpty()
        }

    override fun observeContacts(withPhoneNumbersOnly: Boolean): Flow<List<ContactInfo>> =
        contactChanges()
            .conflate()
            .map { getContacts(withPhoneNumbersOnly) }
            .distinctUntilChanged()

    /**
     * Emits once when collected and again on every change to the contacts, or with
     * [includeLabels] to anything in the provider, which covers labels and memberships. The observer is
     * registered before the first emission, so a change made while the first query runs is not
     * missed.
     */
    internal fun contactChanges(includeLabels: Boolean = false): Flow<Unit> = callbackFlow {
        val uri = if (includeLabels) ContactsContract.AUTHORITY_URI else Contacts.CONTENT_URI
        val observer = object : ContentObserver(null) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        contentResolver.registerContentObserver(uri, true, observer)
        trySend(Unit)
        awaitClose { contentResolver.unregisterContentObserver(observer) }
    }

    override suspend fun getContact(contactId: String): ContactInfo? = withContext(ioDispatcher) {
        val contact = contentResolver.query(
            Contacts.CONTENT_URI,
            ContactsQueries.CONTACT_COLUMNS,
            ContactsQueries.SELECT_CONTACT_BY_ID,
            arrayOf(contactId),
            null
        )?.use { cursor -> if (cursor.moveToFirst()) cursor.toContactInfo() else null }
        contact?.withDetails()
    }

    override suspend fun getContactByLookupKey(
        lookupKey: String,
        contactIdHint: String?
    ): ContactInfo? {
        if (lookupKey.isBlank()) {
            return null
        }
        return withContext(ioDispatcher) {
            val hint = contactIdHint?.toLongOrNull()
            // The provider resolves the lookup URI to the contact's current row, after any merge or split
            val uri = if (hint == null) {
                Uri.withAppendedPath(Contacts.CONTENT_LOOKUP_URI, lookupKey)
            } else {
                Contacts.getLookupUri(hint, lookupKey)
            }
            val contact = contentResolver.query(
                uri,
                ContactsQueries.CONTACT_COLUMNS,
                null,
                null,
                null
            )
                ?.use { cursor -> if (cursor.moveToFirst()) cursor.toContactInfo() else null }
            contact?.withDetails()
        }
    }

    override suspend fun getRandomContact(
        withPhoneNumbersOnly: Boolean,
        random: Random,
        labelId: String?
    ): ContactInfo? {
        val contacts = if (labelId == null) {
            getContacts(withPhoneNumbersOnly)
        } else {
            getContactsInLabel(labelId, withPhoneNumbersOnly)
        }
        if (contacts.isEmpty()) {
            return null
        }
        return withContext(ioDispatcher) { contacts.random(random).withDetails() }
    }

    override suspend fun getLabels(): List<ContactLabel> = withContext(ioDispatcher) {
        val memberships =
            queryMemberships(
                ContactsQueries.SELECT_MEMBERSHIPS,
                arrayOf(ContactsQueries.MEMBERSHIP_MIME_TYPE)
            )
        queryLabels(memberships)
            .sortedWith(
                compareBy(String.CASE_INSENSITIVE_ORDER, ContactLabel::title).thenBy {
                    it.accountName.orEmpty()
                }
            )
    }

    override fun observeLabels(): Flow<List<ContactLabel>> = contactChanges(includeLabels = true)
        .conflate()
        .map { getLabels() }
        .distinctUntilChanged()

    override suspend fun getContactsInLabel(
        labelId: String,
        withPhoneNumbersOnly: Boolean
    ): List<ContactInfo> {
        val memberIds = withContext(ioDispatcher) {
            queryMemberships(
                ContactsQueries.SELECT_MEMBERSHIPS_OF_LABEL,
                arrayOf(ContactsQueries.MEMBERSHIP_MIME_TYPE, labelId)
            ).mapTo(HashSet()) { it.contactId }
        }
        if (memberIds.isEmpty()) {
            return emptyList()
        }
        return getContacts(withPhoneNumbersOnly).filter { it.id in memberIds }
    }

    override suspend fun getPhoneNumbers(contactId: String): List<PhoneNumber> =
        withContext(ioDispatcher) {
            queryPhoneNumbers(contactId)
        }

    override suspend fun findContactIdByPhoneNumber(phoneNumber: String): String? {
        if (phoneNumber.isBlank()) {
            return null
        }
        return withContext(ioDispatcher) {
            val uri = Uri.withAppendedPath(PhoneLookup.CONTENT_FILTER_URI, Uri.encode(phoneNumber))
            contentResolver.query(uri, ContactsQueries.PHONE_LOOKUP_COLUMNS, null, null, null)
                ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
        }
    }

    override suspend fun findContactIdByRawContactId(rawContactId: String): String? =
        withContext(ioDispatcher) {
            contentResolver.query(
                RawContacts.CONTENT_URI,
                ContactsQueries.RAW_CONTACT_COLUMNS,
                ContactsQueries.SELECT_RAW_CONTACT_BY_ID,
                arrayOf(rawContactId),
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(
                        cursor.getColumnIndexOrThrow(RawContacts.CONTACT_ID)
                    )
                } else {
                    null
                }
            }
        }

    /** Adds the phone numbers and label ids. Must run on [ioDispatcher]. */
    private fun ContactInfo.withDetails(): ContactInfo {
        val labelIds = queryMemberships(
            ContactsQueries.SELECT_MEMBERSHIPS_OF_CONTACT,
            arrayOf(ContactsQueries.MEMBERSHIP_MIME_TYPE, id)
        ).map { it.labelId }.distinct()
        // Keep only the labels the user made, not system groups
        val userLabelIds = if (labelIds.isEmpty()) {
            emptySet()
        } else {
            queryLabels(
                emptyList()
            ).mapTo(HashSet()) {
                it.id
            }
        }
        return copy(
            phoneNumbers = if (hasPhoneNumber) queryPhoneNumbers(id) else emptyList(),
            labelIds = labelIds.filter { it in userLabelIds }
        )
    }

    private fun queryMemberships(
        selection: String,
        selectionArgs: Array<String>
    ): List<LabelMembership> = contentResolver.query(
        Data.CONTENT_URI,
        ContactsQueries.MEMBERSHIP_COLUMNS,
        selection,
        selectionArgs,
        null
    )?.use { it.toMemberships() }.orEmpty()

    private fun queryLabels(memberships: List<LabelMembership>): List<ContactLabel> =
        contentResolver.query(
            Groups.CONTENT_URI,
            ContactsQueries.LABEL_COLUMNS,
            ContactsQueries.SELECT_USER_LABELS,
            null,
            null
        )?.use { it.toLabelList(memberships) }.orEmpty()

    private fun queryPhoneNumbers(contactId: String): List<PhoneNumber> = contentResolver.query(
        Phone.CONTENT_URI,
        ContactsQueries.PHONE_COLUMNS,
        ContactsQueries.SELECT_PHONES_BY_CONTACT_ID,
        arrayOf(contactId),
        null
    )?.use { it.toPhoneNumberList(resources) }.orEmpty()
}
