package com.ae.apps.lib.common.models

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ModelsTest {
    @Test
    fun contactsWithTheSameValuesAreEqual() {
        val numbers = listOf(PhoneNumber("+1 555 0100"))

        assertEquals(ContactInfo("1", "Ann", true, numbers), ContactInfo("1", "Ann", true, numbers))
        assertNotEquals(ContactInfo("1", "Ann"), ContactInfo("1", "Anne"))
    }

    @Test
    fun aNewContactHasNoDetailsYet() {
        val contact = ContactInfo("1")

        assertNull(contact.name)
        assertFalse(contact.hasPhoneNumber)
        assertNull(contact.phoneNumbers)
        assertNull(contact.photoUri)
        assertNull(contact.photoThumbnailUri)
    }

    @Test
    fun copyingAddsDetailsWithoutChangingTheOriginal() {
        val contact = ContactInfo("1", "Ann", hasPhoneNumber = true)
        val detailed = contact.copy(phoneNumbers = listOf(PhoneNumber("5550100")))

        assertNull(contact.phoneNumbers)
        assertEquals(listOf(PhoneNumber("5550100")), detailed.phoneNumbers)
    }

    @Test
    fun contactsAreOrderedById() {
        val contacts = listOf(ContactInfo("3", "A"), ContactInfo("1", "C"), ContactInfo("2", "B"))

        assertEquals(listOf("1", "2", "3"), contacts.sorted().map { it.id })
    }

    @Test
    fun unformattedNumbersKeepOnlyDigits() {
        assertEquals("15551234567", PhoneNumber("+1 (555) 123-4567").unformattedNumber)
        assertEquals("442079460018", PhoneNumber("+44 20 7946.0018", "Work").unformattedNumber)
    }
}
