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
}
