package com.ae.apps.lib.testing

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TestModelsTest {
    @Test
    fun contactDefaults() {
        val contact = testContact()

        assertEquals("1", contact.id)
        assertEquals("Test Contact", contact.name)
        assertTrue(contact.hasPhoneNumber)
        assertEquals("15550100", contact.phoneNumbers!!.single().unformattedNumber)
    }

    @Test
    fun contactWithoutNumbers() {
        val contact = testContact(phoneNumbers = emptyList())

        assertFalse(contact.hasPhoneNumber)
        assertEquals(emptyList<Any>(), contact.phoneNumbers)
    }

    @Test
    fun theSameArgumentsGiveTheSameContact() {
        assertEquals(testContact(id = "7", name = "Ann"), testContact(id = "7", name = "Ann"))
    }

    @Test
    fun phoneNumberDefaults() {
        val number = testPhoneNumber("+44 (20) 7946-0018", "work")

        assertEquals("+44 (20) 7946-0018", number.number)
        assertEquals("work", number.type)
        assertEquals("442079460018", number.unformattedNumber)
    }
}
