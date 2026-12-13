package com.ae.apps.lib.common.utils

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ValueComparatorTest {
    @Test
    fun keysAreOrderedByValueLargestFirst() {
        val counts = mapOf("a" to 1, "b" to 3, "c" to 2)

        assertEquals(listOf("b", "c", "a"), counts.keys.sortedWith(ValueComparator(counts)))
    }

    @Test
    fun keysNotInTheMapCompareAsEqual() {
        val comparator = ValueComparator(mapOf("a" to 1))

        assertEquals(0, comparator.compare("a", "missing"))
        assertEquals(0, comparator.compare("missing", "a"))
    }
}
