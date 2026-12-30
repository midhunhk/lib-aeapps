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

import android.database.Cursor
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.doAnswer
import org.mockito.kotlin.mock

/**
 * A mocked [Cursor] over the given rows, positioned before the first row. Only the methods the
 * repository uses are stubbed; the stub android.jar has no working cursor.
 */
internal fun fakeCursor(columns: Array<String>, vararg rows: Array<String?>): Cursor {
    var position = -1
    return mock {
        on { count } doAnswer { rows.size }
        on { moveToNext() } doAnswer { ++position < rows.size }
        on { moveToFirst() } doAnswer {
            position = 0
            rows.isNotEmpty()
        }
        on { getColumnIndex(anyOrNull()) } doAnswer { columns.indexOf(it.getArgument<String>(0)) }
        on { getColumnIndexOrThrow(anyOrNull()) } doAnswer
            { columns.indexOf(it.getArgument<String>(0)) }
        on { getString(any()) } doAnswer { rows[position][it.getArgument<Int>(0)] }
        on { getInt(any()) } doAnswer { rows[position][it.getArgument<Int>(0)]?.toInt() ?: 0 }
    }
}

internal fun contactRow(
    id: String?,
    name: String?,
    hasPhoneNumber: String?,
    photo: String? = null,
    thumbnail: String? = null,
    lookupKey: String? = null
): Array<String?> = arrayOf(id, name, hasPhoneNumber, photo, thumbnail, lookupKey)

internal fun contactsCursor(vararg rows: Array<String?>): Cursor =
    fakeCursor(ContactsQueries.CONTACT_COLUMNS, *rows)

internal fun phonesCursor(vararg numbers: String?): Cursor = fakeCursor(
    ContactsQueries.PHONE_COLUMNS,
    *numbers.map {
        arrayOf(it, "2", null)
    }.toTypedArray()
)

/** A membership cursor; each pair is (contact id, label id). */
internal fun membershipsCursor(vararg rows: Pair<String, String>): Cursor = fakeCursor(
    ContactsQueries.MEMBERSHIP_COLUMNS,
    *rows.map { arrayOf<String?>(it.first, it.second) }.toTypedArray()
)

/** A label row: id, title, account name, account type. */
internal fun labelRow(
    id: String?,
    title: String?,
    accountName: String? = "a@example.com"
): Array<String?> = arrayOf(id, title, accountName, accountName?.let { "com.google" })

internal fun labelsCursor(vararg rows: Array<String?>): Cursor =
    fakeCursor(ContactsQueries.LABEL_COLUMNS, *rows)
