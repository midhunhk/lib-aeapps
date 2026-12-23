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

import android.net.Uri
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mockStatic
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify

class ContactsQueriesTest {

    private fun contactAt(row: Array<String?>) = contactsCursor(row).apply {
        moveToFirst()
    }.toContactInfo()

    @Test
    fun `reads a contact without phone numbers`() {
        val contact = contactAt(contactRow("42", "Alice", "1"))!!

        assertEquals("42", contact.id)
        assertEquals("Alice", contact.name)
        assertTrue(contact.hasPhoneNumber)
        assertNull(contact.phoneNumbers)
    }

    @Test
    fun `a row without an id is skipped`() {
        assertNull(contactAt(contactRow(null, "Alice", "1")))
    }

    @Test
    fun `a contact may have no name`() {
        assertNull(contactAt(contactRow("7", null, "1"))!!.name)
    }

    @Test
    fun `has phone number follows the provider count`() {
        assertFalse(contactAt(contactRow("1", "Bob", "0"))!!.hasPhoneNumber)
        assertTrue(contactAt(contactRow("1", "Bob", "2"))!!.hasPhoneNumber)
    }

    @Test
    fun `a missing or unreadable phone count means no phone number`() {
        assertFalse(contactAt(contactRow("1", "Bob", null))!!.hasPhoneNumber)
        assertFalse(contactAt(contactRow("1", "Bob", "yes"))!!.hasPhoneNumber)
    }

    @Test
    fun `reads photo links`() {
        val photo = mock<Uri>()
        val thumbnail = mock<Uri>()
        mockStatic(Uri::class.java).use { uris ->
            uris.`when`<Uri> { Uri.parse("content://photo") }.thenReturn(photo)
            uris.`when`<Uri> { Uri.parse("content://thumbnail") }.thenReturn(thumbnail)

            val contact = contactAt(
                contactRow("1", "Alice", "1", "content://photo", "content://thumbnail")
            )!!

            assertEquals(photo, contact.photoUri)
            assertEquals(thumbnail, contact.photoThumbnailUri)
        }
    }

    @Test
    fun `a contact without a photo has no photo links`() {
        val contact = contactAt(contactRow("1", "Alice", "1", null, ""))!!

        assertNull(contact.photoUri)
        assertNull(contact.photoThumbnailUri)
    }

    @Test
    fun `reads every contact row in order`() {
        val contacts = contactsCursor(
            contactRow("1", "Alice", "1"),
            contactRow(null, "No id", "1"),
            contactRow("3", "Charlie", "0")
        ).toContactList()

        assertEquals(listOf("1", "3"), contacts.map { it.id })
    }

    @Test
    fun `reads phone numbers and works out the digits`() {
        val numbers = phonesCursor("+1 (555) 123-4567", "98112 37896").toPhoneNumberList(null)

        assertEquals(listOf("+1 (555) 123-4567", "98112 37896"), numbers.map { it.number })
        assertEquals(listOf("15551234567", "9811237896"), numbers.map { it.unformattedNumber })
    }

    @Test
    fun `numbers with the same digits are returned once, first one kept`() {
        val numbers = phonesCursor("+1 555 0100", "1-555-0100", "555 0199").toPhoneNumberList(null)

        assertEquals(listOf("+1 555 0100", "555 0199"), numbers.map { it.number })
    }

    @Test
    fun `rows without a number are skipped`() {
        val numbers = phonesCursor(null, "12345").toPhoneNumberList(null)

        assertEquals(listOf("12345"), numbers.map { it.number })
    }

    @Test
    fun `without resources the type label is not read`() {
        val cursor = fakeCursor(ContactsQueries.PHONE_COLUMNS, arrayOf("12345", "2", "Custom"))

        val numbers = cursor.toPhoneNumberList(null)

        assertNull(numbers.single().type)
        verify(cursor, never()).getString(2)
    }

    @Test
    fun `reads memberships, skipping incomplete rows`() {
        val cursor = fakeCursor(
            ContactsQueries.MEMBERSHIP_COLUMNS,
            arrayOf("1", "10"),
            arrayOf(null, "10"),
            arrayOf("2", null)
        )

        assertEquals(listOf(LabelMembership("1", "10")), cursor.toMemberships())
    }

    @Test
    fun `reads labels with member counts, each contact counted once`() {
        val memberships = listOf(
            LabelMembership("1", "10"),
            LabelMembership("1", "10"),
            LabelMembership("2", "10"),
            LabelMembership("1", "20")
        )
        val labels = labelsCursor(
            labelRow("10", "Friends"),
            labelRow("20", "Work", accountName = null),
            labelRow("30", "Empty")
        ).toLabelList(memberships)

        assertEquals(listOf(2, 1, 0), labels.map { it.memberCount })
        assertEquals("a@example.com", labels[0].accountName)
        assertEquals("com.google", labels[0].accountType)
        assertNull(labels[1].accountName)
    }

    @Test
    fun `labels without an id or title are skipped`() {
        val labels = labelsCursor(
            labelRow(null, "No id"),
            labelRow("2", null),
            labelRow("3", "  "),
            labelRow("4", "Kept")
        ).toLabelList(emptyList())

        assertEquals(listOf("Kept"), labels.map { it.title })
    }

    @Test
    fun `reads the lookup key, treating an empty one as unknown`() {
        assertEquals(
            "0r1-ABC",
            contactAt(contactRow("1", "Ann", "0", lookupKey = "0r1-ABC"))!!.lookupKey
        )
        assertNull(contactAt(contactRow("1", "Ann", "0", lookupKey = ""))!!.lookupKey)
        assertNull(contactAt(contactRow("1", "Ann", "0"))!!.lookupKey)
    }
}
