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
package com.ae.apps.lib.multicontact

import com.ae.apps.lib.common.models.ContactInfo
import com.ae.apps.lib.testing.testContact
import java.util.Locale
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ContactSelectionTest {

    @Test
    fun `keeps the order of selection and starts from the preselected ids`() {
        val selection = ContactSelection(listOf("3", "1"))

        selection.setSelected("2", true)
        selection.setSelected("3", false)
        selection.setSelected("1", true)

        assertEquals(listOf("1", "2"), selection.selectedIds)
        assertTrue(selection.isSelected("2"))
        assertFalse(selection.isSelected("3"))
        assertFalse(selection.isEmpty)
    }

    @Test
    fun `an empty selection`() {
        assertTrue(ContactSelection().isEmpty)
    }

    private val contacts = listOf(
        testContact(id = "1", name = "émile"),
        ContactInfo(id = "2"),
        testContact(id = "3", name = "Bob"),
        testContact(id = "4", name = "anna")
    )

    @Test
    fun `sorts by name for the locale, contacts without a name last`() {
        assertEquals(listOf("4", "3", "1", "2"), contacts.sortedByName(Locale.FRENCH).map { it.id })
    }

    @Test
    fun `matches part of a name, ignoring case`() {
        assertEquals(listOf("3"), contacts.matching(" BO ", Locale.ROOT).map { it.id })
        assertEquals(listOf("4"), contacts.matching("NN", Locale.ROOT).map { it.id })
    }

    @Test
    fun `a blank query matches everything`() {
        assertEquals(contacts, contacts.matching(""))
        assertEquals(contacts, contacts.matching(null))
    }
}
