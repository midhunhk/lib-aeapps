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

package com.ae.apps.lib.common.models

import android.net.Uri

/**
 * A contact read from the device's address book.
 *
 * Instances are immutable: to add details, use [copy] (for example
 * `contact.copy(phoneNumbers = numbers)`). Two contacts are equal when all their values are equal;
 * [compareTo] orders by [id] only.
 *
 * @property id the contact's row id in `ContactsContract.Contacts`
 * @property name the display name, or `null` if the contact has none
 * @property hasPhoneNumber whether the address book has at least one phone number for this contact
 * @property phoneNumbers the contact's phone numbers, or `null` if they have not been read yet.
 *   An empty list means they were read and there are none.
 * @property photoUri a `content://` link to the contact's photo, or `null` if it has none. Load it
 *   with an image loader, or `ImageView.setImageURI`, when it is shown; the contact does not hold
 *   the image itself. Reading it needs the `READ_CONTACTS` permission.
 * @property photoThumbnailUri a link to a small version of the photo, for lists, or `null` if the
 *   contact has none
 * @property labelIds the ids of the [ContactLabel]s the contact has, or `null` if they have not been
 *   read yet. An empty list means they were read and there are none.
 * @property lookupKey the contact's `ContactsContract.Contacts.LOOKUP_KEY`, or `null` if unknown. Unlike
 *   [id], it survives the provider merging or splitting contacts, so store it (with the id as a
 *   hint) to find the same person later.
 * @since 6.0 (a mutable Java class with setters before 6.0)
 */
public data class ContactInfo
@JvmOverloads
constructor(
    val id: String,
    val name: String? = null,
    @get:JvmName("hasPhoneNumber")
    val hasPhoneNumber: Boolean = false,
    val phoneNumbers: List<PhoneNumber>? = null,
    val photoUri: Uri? = null,
    val photoThumbnailUri: Uri? = null,
    val labelIds: List<String>? = null,
    val lookupKey: String? = null
) : Comparable<ContactInfo> {
    override fun compareTo(other: ContactInfo): Int = id.compareTo(other.id)
}
