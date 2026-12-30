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
@file:JvmName("ContactActions")

package com.ae.apps.lib.common.utils

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract

/** What happened when a contact action was asked to start another app. */
public enum class ContactActionResult {
    /** The other app was started. */
    STARTED,

    /** Nothing was started because the number or id is not usable (blank, or not a valid id). */
    INVALID,

    /** No installed app can handle the action. */
    NO_APP,

    /** The app does not hold the permission the action needs. */
    NOT_PERMITTED
}

/**
 * Opens the dialer with [number] filled in. The user places the call, so no permission is needed.
 *
 * From Java: `ContactActions.dialNumber(context, number)`.
 */
public fun Context.dialNumber(number: String): ContactActionResult {
    if (number.isBlank()) return ContactActionResult.INVALID
    return start(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number.trim(), null)))
}

/**
 * Calls [number] straight away, without the dialer. Needs the `CALL_PHONE` permission, which the
 * app must declare and request; without it nothing happens and [ContactActionResult.NOT_PERMITTED]
 * is returned. Prefer [dialNumber] unless the app has a reason to skip the user's confirmation.
 *
 * From Java: `ContactActions.callNumber(context, number)`.
 */
public fun Context.callNumber(number: String): ContactActionResult {
    if (number.isBlank()) return ContactActionResult.INVALID
    if (checkSelfPermission(Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
        return ContactActionResult.NOT_PERMITTED
    }
    return start(Intent(Intent.ACTION_CALL, Uri.fromParts("tel", number.trim(), null)))
}

/**
 * Opens the messaging app with a new text message to [number].
 *
 * From Java: `ContactActions.textNumber(context, number)`.
 */
public fun Context.textNumber(number: String): ContactActionResult {
    if (number.isBlank()) return ContactActionResult.INVALID
    return start(Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", number.trim(), null)))
}

/**
 * Shows the contact with [contactId] (`ContactsContract.Contacts._ID`) in the contacts app.
 *
 * From Java: `ContactActions.showContact(context, contactId)`.
 */
public fun Context.showContact(contactId: Long): ContactActionResult {
    if (contactId < 0) return ContactActionResult.INVALID
    val uri = ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId)
    return start(Intent(Intent.ACTION_VIEW, uri))
}

/**
 * Opens the contact data row with [dataId] (`ContactsContract.Data._ID`) in the app that owns it,
 * for example a WhatsApp chat for a WhatsApp data row.
 *
 * From Java: `ContactActions.openContactData(context, dataId)`.
 */
public fun Context.openContactData(dataId: Long): ContactActionResult {
    if (dataId < 0) return ContactActionResult.INVALID
    val uri = ContentUris.withAppendedId(ContactsContract.Data.CONTENT_URI, dataId)
    return start(Intent(Intent.ACTION_VIEW, uri))
}

/**
 * Opens the WhatsApp chat with [number], found through the contact data WhatsApp adds to the
 * address book. The number must include its country code, as WhatsApp stores it.
 *
 * Needs the `READ_CONTACTS` permission, which the app must declare and request; without it nothing
 * happens and [ContactActionResult.NOT_PERMITTED] is returned. Returns
 * [ContactActionResult.INVALID] when the number is blank or no WhatsApp contact has it.
 *
 * From Java: `ContactActions.openWhatsAppChat(context, number)`.
 */
public fun Context.openWhatsAppChat(number: String): ContactActionResult {
    if (number.isBlank()) return ContactActionResult.INVALID
    if (checkSelfPermission(Manifest.permission.READ_CONTACTS) !=
        PackageManager.PERMISSION_GRANTED
    ) {
        return ContactActionResult.NOT_PERMITTED
    }
    val whatsAppId = number.normalizePhoneNumber() + WHATSAPP_ID_SUFFIX
    val dataId =
        contentResolver
            .query(
                ContactsContract.Data.CONTENT_URI,
                arrayOf(ContactsContract.Data._ID),
                "${ContactsContract.Data.DATA1}=?",
                arrayOf(whatsAppId),
                null
            )?.use { cursor -> if (cursor.moveToFirst()) cursor.getLong(0) else null }
            ?: return ContactActionResult.INVALID
    return openContactData(dataId)
}

private const val WHATSAPP_ID_SUFFIX = "@s.whatsapp.net"

private fun Context.start(intent: Intent): ContactActionResult {
    // Starting an activity from outside an activity needs a new task
    if (this !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return try {
        startActivity(intent)
        ContactActionResult.STARTED
    } catch (e: ActivityNotFoundException) {
        ContactActionResult.NO_APP
    } catch (e: SecurityException) {
        ContactActionResult.NOT_PERMITTED
    }
}
