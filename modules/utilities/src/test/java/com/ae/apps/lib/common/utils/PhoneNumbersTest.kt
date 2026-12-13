package com.ae.apps.lib.common.utils

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class PhoneNumbersTest {
    @ParameterizedTest
    @CsvSource(
        "981 123 7896, 9811237896",
        "+1 981 123 7896, 19811237896",
        "981-123-7896, 9811237896",
        "+1 (981) 123-7896, 19811237896",
        "9811237896, 9811237896"
    )
    fun formattingIsRemoved(formatted: String, expected: String) {
        assertEquals(expected, formatted.normalizePhoneNumber())
    }

    @Test
    fun tabsAndOtherWhitespaceAreRemoved() {
        assertEquals("9811237896", " 981\t123\n7896 ".normalizePhoneNumber())
    }

    @Test
    fun formattedNumbersAreFoundInNormalizedLists() {
        val numbers = listOf("9811237896", "9811237897", "19811231234", "9811234567")

        assertTrue(numbers.containsPhoneNumber("981-123-7896"))
        assertTrue(numbers.containsPhoneNumber("+1 981 123 1234"))
        assertTrue(numbers.containsPhoneNumber("981 1234 567"))
        assertFalse(numbers.containsPhoneNumber("+1 211 237 896"))
    }
}
