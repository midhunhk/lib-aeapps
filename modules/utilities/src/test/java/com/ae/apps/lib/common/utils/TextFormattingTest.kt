package com.ae.apps.lib.common.utils

import java.util.Locale
import java.util.TimeZone
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class TextFormattingTest {
    @Test
    fun timestampsAreFormattedWithThePattern() {
        val defaultZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
        try {
            // 10 June 2021, 18:20 UTC
            assertEquals("10/06/2021", formatTimestamp(1_623_349_200_000, "dd/MM/yyyy"))
            assertEquals(
                "Jun 10, 2021",
                formatTimestamp(1_623_349_200_000, "MMM d, yyyy", Locale.US)
            )
        } finally {
            TimeZone.setDefault(defaultZone)
        }
    }

    @ParameterizedTest
    @ValueSource(longs = [0, -1, -1_623_349_200_000])
    fun timestampsOfZeroOrLessMeanNever(timestamp: Long) {
        assertNull(formatTimestamp(timestamp, "dd/MM/yyyy"))
    }

    @Test
    fun longTextIsCutWithAnEllipsis() {
        assertEquals("abcdefghijklmnopqrstuvwxyz...", "abcdefghijklmnopqrstuvwxyz1234".truncate())
        assertEquals(
            "The quick brown fox jumped...",
            "The quick brown fox jumped over the lazy dog!".truncate()
        )
        assertEquals("The q...", "The quick".truncate(5))
    }

    @Test
    fun shortTextIsUnchanged() {
        assertEquals("Hello", "Hello".truncate())
        assertEquals("abcdefghijklmnopqrstuvwxyz", "abcdefghijklmnopqrstuvwxyz".truncate())
    }

    @Test
    fun nullTextBecomesEmpty() {
        val text: String? = null
        assertEquals("", text.truncate())
    }

    @Test
    fun negativeLengthsAreRejected() {
        assertThrows<IllegalArgumentException> { "Hello".truncate(-1) }
    }
}
