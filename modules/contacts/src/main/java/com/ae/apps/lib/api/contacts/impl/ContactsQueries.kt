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

import android.content.res.Resources
import android.database.Cursor
import android.net.Uri
import android.provider.ContactsContract.CommonDataKinds.GroupMembership
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.Contacts
import android.provider.ContactsContract.Data
import android.provider.ContactsContract.Groups
import android.provider.ContactsContract.PhoneLookup
import android.provider.ContactsContract.RawContacts
import com.ae.apps.lib.common.models.ContactInfo
import com.ae.apps.lib.common.models.ContactLabel
import com.ae.apps.lib.common.models.PhoneNumber

/** Projections and selections for the Contacts provider queries. */
internal object ContactsQueries {
    val CONTACT_COLUMNS: Array<String> = arrayOf(
        Contacts._ID,
        Contacts.DISPLAY_NAME,
        Contacts.HAS_PHONE_NUMBER,
        Contacts.PHOTO_URI,
        Contacts.PHOTO_THUMBNAIL_URI,
        Contacts.LOOKUP_KEY
    )
    const val SELECT_CONTACT_BY_ID: String = Contacts._ID + " = ?"
    const val SELECT_WITH_PHONE_NUMBER: String = Contacts.HAS_PHONE_NUMBER + " > 0"

    val PHONE_COLUMNS: Array<String> = arrayOf(Phone.NUMBER, Phone.TYPE, Phone.LABEL)
    const val SELECT_PHONES_BY_CONTACT_ID: String = Phone.CONTACT_ID + " = ?"

    val RAW_CONTACT_COLUMNS: Array<String> = arrayOf(RawContacts._ID, RawContacts.CONTACT_ID)
    const val SELECT_RAW_CONTACT_BY_ID: String = RawContacts._ID + " = ?"

    val PHONE_LOOKUP_COLUMNS: Array<String> = arrayOf(PhoneLookup._ID)

    val LABEL_COLUMNS: Array<String> =
        arrayOf(Groups._ID, Groups.TITLE, Groups.ACCOUNT_NAME, Groups.ACCOUNT_TYPE)

    /** Labels the user made: not deleted, and not system groups such as "My Contacts" or "Starred in Android". */
    const val SELECT_USER_LABELS: String =
        Groups.DELETED + " = 0 AND " + Groups.SYSTEM_ID + " IS NULL"

    val MEMBERSHIP_COLUMNS: Array<String> = arrayOf(Data.CONTACT_ID, GroupMembership.GROUP_ROW_ID)
    const val SELECT_MEMBERSHIPS: String = Data.MIMETYPE + " = ?"
    const val SELECT_MEMBERSHIPS_OF_LABEL: String =
        SELECT_MEMBERSHIPS + " AND " + GroupMembership.GROUP_ROW_ID + " = ?"
    const val SELECT_MEMBERSHIPS_OF_CONTACT: String =
        SELECT_MEMBERSHIPS + " AND " + Data.CONTACT_ID + " = ?"
    const val MEMBERSHIP_MIME_TYPE: String = GroupMembership.CONTENT_ITEM_TYPE
}

/**
 * Reads the contact at the cursor's current row, or returns null if the row has no id.
 * Phone numbers are not read here; [ContactInfo.phoneNumbers] is null.
 */
internal fun Cursor.toContactInfo(): ContactInfo? {
    val id = stringOrNull(Contacts._ID) ?: return null
    return ContactInfo(
        id = id,
        name = stringOrNull(Contacts.DISPLAY_NAME),
        hasPhoneNumber = (stringOrNull(Contacts.HAS_PHONE_NUMBER)?.toIntOrNull() ?: 0) > 0,
        phoneNumbers = null,
        photoUri = uriOrNull(Contacts.PHOTO_URI),
        photoThumbnailUri = uriOrNull(Contacts.PHOTO_THUMBNAIL_URI),
        lookupKey = stringOrNull(Contacts.LOOKUP_KEY)?.takeIf { it.isNotEmpty() }
    )
}

/** Reads every row of the cursor as a contact, skipping rows without an id. */
internal fun Cursor.toContactList(): List<ContactInfo> = buildList {
    while (moveToNext()) {
        toContactInfo()?.let(::add)
    }
}

/**
 * Reads every row of a phone cursor, skipping rows without a number and numbers whose digits
 * were already seen. The type label ("Mobile", a custom label) is only resolved when
 * [resources] is given.
 */
internal fun Cursor.toPhoneNumberList(resources: Resources?): List<PhoneNumber> {
    val seenDigits = HashSet<String>()
    return buildList {
        while (moveToNext()) {
            val number = stringOrNull(Phone.NUMBER) ?: continue
            val type = resources?.let {
                val typeIndex = getColumnIndex(Phone.TYPE)
                val phoneType = if (typeIndex < 0) Phone.TYPE_OTHER else getInt(typeIndex)
                Phone.getTypeLabel(it, phoneType, stringOrNull(Phone.LABEL))?.toString()
            }
            val phoneNumber = PhoneNumber(number, type)
            if (seenDigits.add(phoneNumber.unformattedNumber)) {
                add(phoneNumber)
            }
        }
    }
}

/** A contact's membership in a label: one row of the group membership data. */
internal data class LabelMembership(val contactId: String, val labelId: String)

/** Reads every membership row, skipping rows without a contact or label id. */
internal fun Cursor.toMemberships(): List<LabelMembership> = buildList {
    while (moveToNext()) {
        val contactId = stringOrNull(Data.CONTACT_ID) ?: continue
        val labelId = stringOrNull(GroupMembership.GROUP_ROW_ID) ?: continue
        add(LabelMembership(contactId, labelId))
    }
}

/**
 * Reads every label row, skipping rows without an id or title. [memberships] gives the member
 * counts; a contact counts once per label even if several of its raw contacts have the label.
 */
internal fun Cursor.toLabelList(memberships: List<LabelMembership>): List<ContactLabel> {
    val counts = memberships.distinct().groupingBy { it.labelId }.eachCount()
    return buildList {
        while (moveToNext()) {
            val id = stringOrNull(Groups._ID) ?: continue
            val title = stringOrNull(Groups.TITLE)?.takeIf { it.isNotBlank() } ?: continue
            add(
                ContactLabel(
                    id = id,
                    title = title,
                    accountName = stringOrNull(Groups.ACCOUNT_NAME),
                    accountType = stringOrNull(Groups.ACCOUNT_TYPE),
                    memberCount = counts[id] ?: 0
                )
            )
        }
    }
}

private fun Cursor.stringOrNull(column: String): String? {
    val index = getColumnIndex(column)
    return if (index < 0) null else getString(index)
}

private fun Cursor.uriOrNull(column: String): Uri? = stringOrNull(column)?.takeIf {
    it.isNotEmpty()
}?.let(Uri::parse)
