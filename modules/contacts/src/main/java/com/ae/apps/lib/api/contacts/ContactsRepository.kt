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
package com.ae.apps.lib.api.contacts

import android.content.Context
import com.ae.apps.lib.api.contacts.impl.ContentResolverContactsRepository
import com.ae.apps.lib.common.models.ContactInfo
import com.ae.apps.lib.common.models.ContactLabel
import com.ae.apps.lib.common.models.PhoneNumber
import kotlin.random.Random
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow

/**
 * Reads contacts from the device address book.
 *
 * Every call queries the Contacts provider, so results are always current and there is nothing
 * to initialize first. Queries run on the dispatcher given to [ContactsRepository] (the IO
 * dispatcher by default), so the functions are safe to call from the main thread.
 *
 * All functions need the `READ_CONTACTS` permission and throw [SecurityException] without it.
 * Asking for the permission is up to the app.
 *
 * Contacts in lists carry no phone numbers or labels ([ContactInfo.phoneNumbers] and
 * [ContactInfo.labelIds] are null), which keeps large address books fast; [getContact] and
 * [getRandomContact] load them.
 *
 * Labels ([ContactLabel]) are the ones the user made, such as Google Contacts labels. System
 * groups ("My Contacts", "Starred in Android") and deleted labels are left out.
 */
public interface ContactsRepository {
    /**
     * Returns the contacts in the address book, in the order the provider returns them.
     *
     * @param withPhoneNumbersOnly when true, leaves out contacts that have no phone number
     */
    public suspend fun getContacts(withPhoneNumbersOnly: Boolean = false): List<ContactInfo>

    /**
     * Emits the contacts when collected, and again whenever the address book changes, for
     * example after a contact is added or edited in the Contacts app. Consecutive identical lists
     * are emitted once. The observer is unregistered when collection stops.
     *
     * @param withPhoneNumbersOnly when true, leaves out contacts that have no phone number
     */
    public fun observeContacts(withPhoneNumbersOnly: Boolean = false): Flow<List<ContactInfo>>

    /**
     * Returns the contact with this id, including its phone numbers and label ids, or null if
     * there is no such contact, for example because it was deleted.
     */
    public suspend fun getContact(contactId: String): ContactInfo?

    /**
     * Finds a contact by its [ContactInfo.lookupKey], including its phone numbers and label ids,
     * or returns null if the contact was deleted or the key is blank.
     *
     * Contact ids change when the provider merges or splits contacts, for example after a sync;
     * the lookup key follows the person, so the result may have a different [ContactInfo.id] from
     * the one stored. Store the lookup key and the id together and update the id from the result.
     *
     * @param contactIdHint the last known [ContactInfo.id], which makes the lookup faster and more
     *   reliable when the key alone has changed; ignored when it is not a number
     */
    public suspend fun getContactByLookupKey(
        lookupKey: String,
        contactIdHint: String? = null
    ): ContactInfo?

    /**
     * Returns a contact picked at random, including its phone numbers and label ids, or null if
     * the address book has no matching contacts.
     *
     * @param withPhoneNumbersOnly when true (the default), picks only from contacts that have a
     *   phone number
     * @param random the source of randomness; pass a seeded one for repeatable results
     * @param labelId when given, picks only from contacts with this label ([ContactLabel.id])
     */
    public suspend fun getRandomContact(
        withPhoneNumbersOnly: Boolean = true,
        random: Random = Random.Default,
        labelId: String? = null
    ): ContactInfo?

    /**
     * Returns the labels the user made, sorted by title and then account, each with its member
     * count.
     */
    public suspend fun getLabels(): List<ContactLabel>

    /**
     * Emits the labels when collected, and again whenever labels or their members change.
     * Consecutive identical lists are emitted once.
     */
    public fun observeLabels(): Flow<List<ContactLabel>>

    /**
     * Returns the contacts that have this label, in the order the provider returns them, or an
     * empty list if the label has no members or does not exist.
     *
     * @param labelId the label's [ContactLabel.id]
     * @param withPhoneNumbersOnly when true, leaves out contacts that have no phone number
     */
    public suspend fun getContactsInLabel(
        labelId: String,
        withPhoneNumbersOnly: Boolean = false
    ): List<ContactInfo>

    /**
     * Returns the phone numbers of a contact, in the order the provider returns them. Numbers
     * that differ only in formatting (the same digits) are returned once.
     */
    public suspend fun getPhoneNumbers(contactId: String): List<PhoneNumber>

    /**
     * Returns the id of the contact that has this phone number, or null if no contact has it or
     * the number is blank.
     */
    public suspend fun findContactIdByPhoneNumber(phoneNumber: String): String?

    /**
     * Returns the id of the contact that a raw contact belongs to, or null if there is no such
     * raw contact. Raw contact ids come, for example, from sync adapters and some intents.
     */
    public suspend fun findContactIdByRawContactId(rawContactId: String): String?
}

/**
 * Creates a [ContactsRepository] that reads the device address book.
 *
 * It holds the application context only, so one instance can be shared for the life of the app.
 *
 * @param ioDispatcher where queries run; tests can pass a test dispatcher
 */
@JvmOverloads
public fun ContactsRepository(
    context: Context,
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO
): ContactsRepository = ContentResolverContactsRepository(
    contentResolver = context.applicationContext.contentResolver,
    resources = context.applicationContext.resources,
    ioDispatcher = ioDispatcher
)
