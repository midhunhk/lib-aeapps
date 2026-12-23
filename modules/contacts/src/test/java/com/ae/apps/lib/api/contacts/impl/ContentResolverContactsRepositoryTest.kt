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
import android.database.ContentObserver
import android.database.Cursor
import android.net.Uri
import android.provider.ContactsContract.Contacts
import kotlin.random.Random
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mockStatic
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.eq
import org.mockito.kotlin.isNull
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.same
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class ContentResolverContactsRepositoryTest {

    private val dispatcher = StandardTestDispatcher()
    private val resolver = mock<ContentResolver>()
    private val repository = ContentResolverContactsRepository(resolver, null, dispatcher)

    private fun test(block: suspend TestScope.() -> Unit) = runTest(dispatcher) { block() }

    private fun stubContacts(vararg cursors: Cursor?) {
        whenever(
            resolver.query(
                anyOrNull(),
                same(ContactsQueries.CONTACT_COLUMNS),
                anyOrNull(),
                anyOrNull(),
                anyOrNull()
            )
        )
            .thenReturn(cursors.first(), *cursors.drop(1).toTypedArray())
    }

    private fun stubPhones(contactId: String, cursor: Cursor?) {
        whenever(
            resolver.query(
                anyOrNull(),
                same(ContactsQueries.PHONE_COLUMNS),
                anyOrNull(),
                eq(arrayOf(contactId)),
                anyOrNull()
            )
        ).thenReturn(cursor)
    }

    @Test
    fun `getContacts reads every contact and closes the cursor`() = test {
        val cursor = contactsCursor(contactRow("1", "Alice", "1"), contactRow("2", "Bob", "0"))
        stubContacts(cursor)

        val contacts = repository.getContacts()

        assertEquals(listOf("Alice", "Bob"), contacts.map { it.name })
        verify(cursor).close()
        verify(resolver).query(anyOrNull(), any(), isNull(), isNull(), isNull())
    }

    @Test
    fun `getContacts can leave out contacts without phone numbers`() = test {
        stubContacts(contactsCursor())

        repository.getContacts(withPhoneNumbersOnly = true)

        verify(
            resolver
        ).query(
            anyOrNull(),
            any(),
            eq(ContactsQueries.SELECT_WITH_PHONE_NUMBER),
            isNull(),
            isNull()
        )
    }

    @Test
    fun `a null cursor means no contacts`() = test {
        stubContacts(null)

        assertTrue(repository.getContacts().isEmpty())
        assertNull(repository.getContact("1"))
        assertNull(repository.getRandomContact())
    }

    @Test
    fun `a missing permission is not swallowed`() = test {
        whenever(resolver.query(anyOrNull(), any(), anyOrNull(), anyOrNull(), anyOrNull()))
            .doThrow(SecurityException("READ_CONTACTS"))

        val error = runCatching { repository.getContacts() }.exceptionOrNull()

        assertTrue(error is SecurityException)
    }

    @Test
    fun `getContact loads the contact with its phone numbers`() = test {
        val phones = phonesCursor("+1 555 0100", "1 555 0100", "555 0199")
        stubContacts(contactsCursor(contactRow("7", "Ann", "1")))
        stubPhones("7", phones)

        val contact = repository.getContact("7")!!

        assertEquals("Ann", contact.name)
        assertEquals(listOf("+1 555 0100", "555 0199"), contact.phoneNumbers!!.map { it.number })
        verify(
            resolver
        ).query(
            anyOrNull(),
            any(),
            eq(ContactsQueries.SELECT_CONTACT_BY_ID),
            eq(arrayOf("7")),
            anyOrNull()
        )
        verify(phones).close()
    }

    @Test
    fun `getContact without a phone number does not query phones`() = test {
        stubContacts(contactsCursor(contactRow("7", "Ann", "0")))

        val contact = repository.getContact("7")!!

        assertEquals(emptyList<Any>(), contact.phoneNumbers)
        verify(
            resolver,
            never()
        ).query(
            anyOrNull(),
            same(ContactsQueries.PHONE_COLUMNS),
            anyOrNull(),
            anyOrNull(),
            anyOrNull()
        )
    }

    @Test
    fun `getContact returns null for a deleted contact`() = test {
        stubContacts(contactsCursor())

        assertNull(repository.getContact("gone"))
    }

    @Test
    fun `getRandomContact picks with the given random and loads phone numbers`() = test {
        stubContacts(
            contactsCursor(
                contactRow("1", "Alice", "1"),
                contactRow("2", "Bob", "1"),
                contactRow("3", "Cy", "1")
            )
        )
        stubPhones("2", phonesCursor("12345"))
        val random = object : Random() {
            override fun nextBits(bitCount: Int) = 0
            override fun nextInt(until: Int) = 1
        }

        val contact = repository.getRandomContact(random = random)!!

        assertEquals("Bob", contact.name)
        assertEquals(listOf("12345"), contact.phoneNumbers!!.map { it.number })
        verify(
            resolver
        ).query(
            anyOrNull(),
            any(),
            eq(ContactsQueries.SELECT_WITH_PHONE_NUMBER),
            isNull(),
            isNull()
        )
    }

    @Test
    fun `getPhoneNumbers returns an empty list for a null cursor`() = test {
        stubPhones("1", null)

        assertTrue(repository.getPhoneNumbers("1").isEmpty())
    }

    @Test
    fun `findContactIdByPhoneNumber looks the number up`() = test {
        val lookupUri = mock<Uri>()
        mockStatic(Uri::class.java).use { uris ->
            uris.`when`<String> { Uri.encode("+1 555 0100") }.thenReturn("encoded")
            uris.`when`<Uri> {
                Uri.withAppendedPath(anyOrNull(), eq("encoded"))
            }.thenReturn(lookupUri)
            val cursor = fakeCursor(ContactsQueries.PHONE_LOOKUP_COLUMNS, arrayOf("42"))
            whenever(
                resolver.query(same(lookupUri), any(), anyOrNull(), anyOrNull(), anyOrNull())
            ).doReturn(cursor)

            assertEquals("42", repository.findContactIdByPhoneNumber("+1 555 0100"))
        }
    }

    @Test
    fun `findContactIdByPhoneNumber ignores a blank number`() = test {
        assertNull(repository.findContactIdByPhoneNumber("  "))
        verify(
            resolver,
            never()
        ).query(anyOrNull(), anyOrNull(), anyOrNull(), anyOrNull(), anyOrNull())
    }

    @Test
    fun `findContactIdByRawContactId reads the contact id`() = test {
        val cursor = fakeCursor(ContactsQueries.RAW_CONTACT_COLUMNS, arrayOf("12", "7"))
        whenever(
            resolver.query(
                anyOrNull(),
                same(ContactsQueries.RAW_CONTACT_COLUMNS),
                anyOrNull(),
                eq(arrayOf("12")),
                anyOrNull()
            )
        )
            .doReturn(cursor)

        assertEquals("7", repository.findContactIdByRawContactId("12"))
        verify(cursor).close()
    }

    @Test
    fun `findContactIdByRawContactId returns null when there is no such raw contact`() = test {
        val cursor = fakeCursor(ContactsQueries.RAW_CONTACT_COLUMNS)
        whenever(
            resolver.query(
                anyOrNull(),
                same(ContactsQueries.RAW_CONTACT_COLUMNS),
                anyOrNull(),
                anyOrNull(),
                anyOrNull()
            )
        )
            .doReturn(cursor)

        assertNull(repository.findContactIdByRawContactId("12"))
    }

    @Test
    fun `observeContacts re-emits when the address book changes and unregisters when stopped`() =
        test {
            stubContacts(
                contactsCursor(contactRow("1", "Alice", "1")),
                contactsCursor(contactRow("1", "Alice", "1")),
                contactsCursor(contactRow("1", "Alice", "1"), contactRow("2", "Bob", "1"))
            )
            val emissions = mutableListOf<List<String?>>()
            val job = launch {
                repository.observeContacts().collect { list ->
                    emissions +=
                        list.map { it.name }
                }
            }
            advanceUntilIdle()

            val observer = argumentCaptor<ContentObserver>().run {
                verify(resolver).registerContentObserver(anyOrNull(), eq(true), capture())
                firstValue
            }
            // A change that leaves the list as it was is not emitted again
            observer.onChange(false)
            advanceUntilIdle()
            observer.onChange(false)
            advanceUntilIdle()
            job.cancel()
            advanceUntilIdle()

            assertEquals(listOf(listOf("Alice"), listOf("Alice", "Bob")), emissions)
            verify(resolver).unregisterContentObserver(observer)
        }

    @Test
    fun `contactChanges emits once when collected`() = test {
        val first = mutableListOf<Unit>()
        val job = launch { repository.contactChanges().toList(first) }
        advanceUntilIdle()
        job.cancel()

        assertEquals(1, first.size)
    }

    private fun stubMemberships(selection: String, cursor: Cursor?) {
        whenever(
            resolver.query(
                anyOrNull(),
                same(ContactsQueries.MEMBERSHIP_COLUMNS),
                eq(selection),
                anyOrNull(),
                anyOrNull()
            )
        ).thenReturn(cursor)
    }

    private fun stubLabels(cursor: Cursor?) {
        whenever(
            resolver.query(
                anyOrNull(),
                same(ContactsQueries.LABEL_COLUMNS),
                anyOrNull(),
                anyOrNull(),
                anyOrNull()
            )
        ).thenReturn(cursor)
    }

    @Test
    fun `getLabels lists user labels sorted by title with member counts`() = test {
        stubMemberships(
            ContactsQueries.SELECT_MEMBERSHIPS,
            membershipsCursor(
                "1" to "10",
                "2" to "10",
                "2" to "20"
            )
        )
        stubLabels(labelsCursor(labelRow("20", "work"), labelRow("10", "Friends")))

        val labels = repository.getLabels()

        assertEquals(listOf("Friends", "work"), labels.map { it.title })
        assertEquals(listOf(2, 1), labels.map { it.memberCount })
        verify(
            resolver
        ).query(
            anyOrNull(),
            same(ContactsQueries.LABEL_COLUMNS),
            eq(ContactsQueries.SELECT_USER_LABELS),
            isNull(),
            isNull()
        )
        verify(resolver).query(
            anyOrNull(),
            same(ContactsQueries.MEMBERSHIP_COLUMNS),
            eq(ContactsQueries.SELECT_MEMBERSHIPS),
            eq(arrayOf(ContactsQueries.MEMBERSHIP_MIME_TYPE)),
            isNull()
        )
    }

    @Test
    fun `labels with the same title in two accounts stay apart, ordered by account`() = test {
        stubLabels(
            labelsCursor(
                labelRow("2", "Friends", "z@example.com"),
                labelRow("1", "Friends", "b@example.com")
            )
        )

        assertEquals(listOf("1", "2"), repository.getLabels().map { it.id })
    }

    @Test
    fun `getContactsInLabel returns the members only`() = test {
        stubMemberships(
            ContactsQueries.SELECT_MEMBERSHIPS_OF_LABEL,
            membershipsCursor(
                "1" to "10",
                "3" to "10"
            )
        )
        stubContacts(
            contactsCursor(
                contactRow("1", "Ann", "1"),
                contactRow("2", "Bob", "1"),
                contactRow("3", "Cy", "0")
            )
        )

        val contacts = repository.getContactsInLabel("10")

        assertEquals(listOf("Ann", "Cy"), contacts.map { it.name })
        verify(resolver).query(
            anyOrNull(),
            same(ContactsQueries.MEMBERSHIP_COLUMNS),
            eq(ContactsQueries.SELECT_MEMBERSHIPS_OF_LABEL),
            eq(arrayOf(ContactsQueries.MEMBERSHIP_MIME_TYPE, "10")),
            isNull()
        )
    }

    @Test
    fun `an empty label does not read the contacts`() = test {
        stubMemberships(ContactsQueries.SELECT_MEMBERSHIPS_OF_LABEL, membershipsCursor())

        assertTrue(repository.getContactsInLabel("10").isEmpty())
        verify(
            resolver,
            never()
        ).query(
            anyOrNull(),
            same(ContactsQueries.CONTACT_COLUMNS),
            anyOrNull(),
            anyOrNull(),
            anyOrNull()
        )
    }

    @Test
    fun `getContact lists the user labels only, not system groups`() = test {
        stubContacts(contactsCursor(contactRow("7", "Ann", "0")))
        // Group 1 is a system group such as My Contacts, so the label query does not return it
        stubMemberships(
            ContactsQueries.SELECT_MEMBERSHIPS_OF_CONTACT,
            membershipsCursor(
                "7" to "1",
                "7" to "10",
                "7" to "10"
            )
        )
        stubLabels(labelsCursor(labelRow("10", "Friends")))

        assertEquals(listOf("10"), repository.getContact("7")!!.labelIds)
    }

    @Test
    fun `getContact without labels does not read the labels`() = test {
        stubContacts(contactsCursor(contactRow("7", "Ann", "0")))

        assertEquals(emptyList<String>(), repository.getContact("7")!!.labelIds)
        verify(
            resolver,
            never()
        ).query(
            anyOrNull(),
            same(ContactsQueries.LABEL_COLUMNS),
            anyOrNull(),
            anyOrNull(),
            anyOrNull()
        )
    }

    @Test
    fun `getRandomContact can pick from a label`() = test {
        stubMemberships(ContactsQueries.SELECT_MEMBERSHIPS_OF_LABEL, membershipsCursor("3" to "10"))
        stubContacts(contactsCursor(contactRow("1", "Ann", "1"), contactRow("3", "Cy", "1")))

        assertEquals("Cy", repository.getRandomContact(labelId = "10", random = Random(5))!!.name)
    }

    @Test
    fun `observeLabels re-emits when labels change`() = test {
        stubLabels(labelsCursor(labelRow("10", "Friends")))
        val emissions = mutableListOf<List<String>>()
        val job = launch {
            repository.observeLabels().collect { list ->
                emissions +=
                    list.map { it.title }
            }
        }
        advanceUntilIdle()
        val observer = argumentCaptor<ContentObserver>().run {
            verify(resolver).registerContentObserver(anyOrNull(), eq(true), capture())
            firstValue
        }

        stubLabels(labelsCursor(labelRow("10", "Friends"), labelRow("20", "Work")))
        observer.onChange(false)
        advanceUntilIdle()
        job.cancel()

        assertEquals(listOf(listOf("Friends"), listOf("Friends", "Work")), emissions)
    }

    @Test
    fun `getContactByLookupKey finds the contact through the lookup uri`() = test {
        val lookupUri = mock<Uri>()
        mockStatic(Uri::class.java).use { uris ->
            uris.`when`<Uri> {
                Uri.withAppendedPath(anyOrNull(), eq("0r1-ABC"))
            }.thenReturn(lookupUri)
            val cursor = contactsCursor(contactRow("7", "Ann", "0", lookupKey = "0r1-ABC"))
            whenever(
                resolver.query(
                    same(lookupUri),
                    same(ContactsQueries.CONTACT_COLUMNS),
                    isNull(),
                    isNull(),
                    isNull()
                )
            )
                .doReturn(cursor)

            val contact = repository.getContactByLookupKey("0r1-ABC")!!

            assertEquals("7", contact.id)
            assertEquals("0r1-ABC", contact.lookupKey)
            assertEquals(emptyList<Any>(), contact.phoneNumbers)
            verify(cursor).close()
        }
    }

    @Test
    fun `a re-aggregated contact is found under its new id`() = test {
        val lookupUri = mock<Uri>()
        mockStatic(Contacts::class.java).use { contacts ->
            contacts.`when`<Uri> { Contacts.getLookupUri(5L, "0r1-ABC") }.thenReturn(lookupUri)
            // The contact was merged: id 5 is gone and the provider resolves the key to id 9
            val cursor = contactsCursor(contactRow("9", "Ann", "0", lookupKey = "0r1-ABC.0r2-DEF"))
            whenever(
                resolver.query(same(lookupUri), any(), anyOrNull(), anyOrNull(), anyOrNull())
            ).doReturn(cursor)

            val contact = repository.getContactByLookupKey("0r1-ABC", contactIdHint = "5")!!

            assertEquals("9", contact.id)
            assertEquals("0r1-ABC.0r2-DEF", contact.lookupKey)
        }
    }

    @Test
    fun `a deleted contact is not found`() = test {
        val lookupUri = mock<Uri>()
        mockStatic(Contacts::class.java).use { contacts ->
            contacts.`when`<Uri> { Contacts.getLookupUri(5L, "gone") }.thenReturn(lookupUri)
            val cursor = contactsCursor()
            whenever(
                resolver.query(same(lookupUri), any(), anyOrNull(), anyOrNull(), anyOrNull())
            ).doReturn(cursor)

            assertNull(repository.getContactByLookupKey("gone", contactIdHint = "5"))
        }
    }

    @Test
    fun `a blank lookup key or a non-numeric hint`() = test {
        assertNull(repository.getContactByLookupKey(" "))
        verify(
            resolver,
            never()
        ).query(anyOrNull(), anyOrNull(), anyOrNull(), anyOrNull(), anyOrNull())

        mockStatic(Uri::class.java).use { uris ->
            val lookupUri = mock<Uri>()
            uris.`when`<Uri> { Uri.withAppendedPath(anyOrNull(), eq("key")) }.thenReturn(lookupUri)

            // The hint is ignored, so the key alone is looked up
            assertNull(repository.getContactByLookupKey("key", contactIdHint = "abc"))
            verify(resolver).query(same(lookupUri), any(), anyOrNull(), anyOrNull(), anyOrNull())
        }
    }
}
