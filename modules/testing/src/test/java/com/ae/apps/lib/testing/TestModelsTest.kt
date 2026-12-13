package com.ae.apps.lib.testing

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class TestModelsTest {

    @Test
    fun contactDefaults() {
        val contact = testContact()

        assertEquals("1", contact.id)
        assertEquals("Test Contact", contact.name)
        assertTrue(contact.hasPhoneNumber())
        assertEquals("15550100", contact.phoneNumbersList.single().unformattedPhoneNumber)
    }

    @Test
    fun contactWithoutNumbers() {
        val contact = testContact(phoneNumbers = emptyList())

        assertFalse(contact.hasPhoneNumber())
        assertTrue(contact.phoneNumbersList.isEmpty())
    }

    @Test
    fun theSameArgumentsGiveTheSameContact() {
        // ContactInfo compares by identity until it becomes a data class (#61), so compare fields
        val first = testContact(id = "7", name = "Ann")
        val second = testContact(id = "7", name = "Ann")

        assertEquals(first.id, second.id)
        assertEquals(first.name, second.name)
        assertEquals(
            first.phoneNumbersList.map { it.phoneNumber },
            second.phoneNumbersList.map { it.phoneNumber }
        )
    }

    @Test
    fun messages_haveSequentialIdsAndDates() {
        val messages = testMessages(3)

        assertEquals(listOf("1", "2", "3"), messages.map { it.id })
        assertTrue(messages.zipWithNext().all { (a, b) -> a.date < b.date })
        assertEquals(testMessage(id = "2", date = messages[1].date), messages[1])
    }

    @Test
    fun noMessages() {
        assertTrue(testMessages(0).isEmpty())
        assertThrows<IllegalArgumentException> { testMessages(-1) }
    }
}
