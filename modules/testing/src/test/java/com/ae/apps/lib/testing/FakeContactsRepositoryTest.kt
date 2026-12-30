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

import kotlin.random.Random
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FakeContactsRepositoryTest {

    private val ann = testContact(id = "1", name = "Ann", phoneNumbers = listOf("+1 555 0100"))
    private val bob = testContact(id = "2", name = "Bob", phoneNumbers = emptyList())

    @Test
    fun filtersContactsWithoutPhoneNumbers() = runTest {
        val repository = FakeContactsRepository(listOf(ann, bob))

        assertEquals(listOf(ann, bob), repository.getContacts())
        assertEquals(listOf(ann), repository.getContacts(withPhoneNumbersOnly = true))
        assertEquals(ann, repository.getRandomContact(random = Random(1)))
    }

    @Test
    fun looksUpContacts() = runTest {
        val repository = FakeContactsRepository(listOf(ann, bob), rawContactIds = mapOf("9" to "2"))

        assertEquals(bob, repository.getContact("2"))
        assertNull(repository.getContact("3"))
        assertEquals("1", repository.findContactIdByPhoneNumber("1-555-0100"))
        assertNull(repository.findContactIdByPhoneNumber(""))
        assertEquals("2", repository.findContactIdByRawContactId("9"))
        assertEquals(listOf("+1 555 0100"), repository.getPhoneNumbers("1").map { it.number })
    }

    @Test
    fun observeContactsSeesChanges() = runTest {
        val repository = FakeContactsRepository(listOf(ann))
        val emissions = mutableListOf<List<String?>>()
        val job =
            launch {
                repository.observeContacts().take(2).toList().forEach { list ->
                    emissions +=
                        list.map { it.name }
                }
            }
        yield()

        repository.contacts = listOf(ann, bob)
        job.join()

        assertEquals(listOf(listOf("Ann"), listOf("Ann", "Bob")), emissions)
    }

    @Test
    fun errorIsThrownByEveryCall() = runTest {
        val repository = FakeContactsRepository(listOf(ann))
        repository.error = SecurityException("READ_CONTACTS")

        assertTrue(runCatching { repository.getContacts() }.exceptionOrNull() is SecurityException)
        assertTrue(
            runCatching {
                repository.observeContacts().first()
            }.exceptionOrNull() is SecurityException
        )
    }

    @Test
    fun labelsCountTheirMembers() = runTest {
        val repository = FakeContactsRepository(
            contacts = listOf(
                testContact(id = "1", name = "Ann", labelIds = listOf("7")),
                testContact(id = "2", name = "Bob", labelIds = listOf("7", "8"))
            ),
            labels = listOf(
                testLabel(id = "8", title = "Work"),
                testLabel(id = "7", title = "Book club", memberCount = 99)
            )
        )

        assertEquals(
            listOf("Book club" to 2, "Work" to 1),
            repository.getLabels().map {
                it.title to
                    it.memberCount
            }
        )
        assertEquals(listOf("2"), repository.getContactsInLabel("8").map { it.id })
        assertEquals("2", repository.getRandomContact(labelId = "8")!!.id)
        assertNull(repository.getRandomContact(labelId = "9"))
    }

    @Test
    fun observeLabelsSeesNewMembers() = runTest {
        val repository = FakeContactsRepository(labels = listOf(testLabel(id = "7")))
        val counts = mutableListOf<Int>()
        val job = launch {
            repository.observeLabels().take(2).toList().forEach {
                counts +=
                    it.single().memberCount
            }
        }
        runCurrent()

        repository.contacts = listOf(testContact(labelIds = listOf("7")))
        job.join()

        assertEquals(listOf(0, 1), counts)
    }

    @Test
    fun findsContactsByLookupKey() = runTest {
        val repository =
            FakeContactsRepository(listOf(testContact(id = "9", lookupKey = "0r1-ABC")))

        assertEquals("9", repository.getContactByLookupKey("0r1-ABC", contactIdHint = "5")!!.id)
        assertNull(repository.getContactByLookupKey("gone"))
        assertNull(repository.getContactByLookupKey(""))
    }
}
