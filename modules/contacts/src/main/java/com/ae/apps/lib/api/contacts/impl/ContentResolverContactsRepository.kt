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
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.Contacts
import android.provider.ContactsContract.PhoneLookup
import android.provider.ContactsContract.RawContacts
import com.ae.apps.lib.api.contacts.ContactsRepository
import com.ae.apps.lib.common.models.ContactInfo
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
     * Emits once when collected and again on every change to the address book. The observer is
     * registered before the first emission, so a change made while the first query runs is not
     * missed.
     */
    internal fun contactChanges(): Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(null) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        contentResolver.registerContentObserver(Contacts.CONTENT_URI, true, observer)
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
        contact?.withPhoneNumbers()
    }

    override suspend fun getRandomContact(
        withPhoneNumbersOnly: Boolean,
        random: Random
    ): ContactInfo? {
        val contacts = getContacts(withPhoneNumbersOnly)
        if (contacts.isEmpty()) {
            return null
        }
        return withContext(ioDispatcher) { contacts.random(random).withPhoneNumbers() }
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

    /** Must run on [ioDispatcher]. */
    private fun ContactInfo.withPhoneNumbers(): ContactInfo = if (hasPhoneNumber) {
        copy(
            phoneNumbers = queryPhoneNumbers(id)
        )
    } else {
        copy(phoneNumbers = emptyList())
    }

    private fun queryPhoneNumbers(contactId: String): List<PhoneNumber> = contentResolver.query(
        Phone.CONTENT_URI,
        ContactsQueries.PHONE_COLUMNS,
        ContactsQueries.SELECT_PHONES_BY_CONTACT_ID,
        arrayOf(contactId),
        null
    )?.use { it.toPhoneNumberList(resources) }.orEmpty()
}
