package com.ae.apps.lib.review

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class AppReviewImplTest {

    @Test
    fun asksOnEveryThresholdthInteraction() {
        val asked = (1..20).filter { shouldRequestReview(it, timesPrompted = 0, threshold = 5) }
        assertEquals(listOf(5, 10, 15, 20), asked)
    }

    @Test
    fun neverAsksBeforeAnyInteraction() {
        assertFalse(shouldRequestReview(interactions = 0, timesPrompted = 0, threshold = 5))
    }

    @Test
    fun afterBeingAskedThresholdTimes_asksOnlyWhenTheCountIsAMultipleAgain() {
        // Asked 5 times: 5 is a multiple of 5, so the next qualifying interaction asks again
        assertTrue(shouldRequestReview(interactions = 30, timesPrompted = 5, threshold = 5))
        // Asked 6 to 9 times: stop asking
        (6..9).forEach {
            assertFalse(shouldRequestReview(interactions = 30, timesPrompted = it, threshold = 5))
        }
        assertTrue(shouldRequestReview(interactions = 30, timesPrompted = 10, threshold = 5))
    }

    @Test
    fun aThresholdOfOne_asksEveryTime() {
        (1..3).forEach {
            assertTrue(shouldRequestReview(it, timesPrompted = it - 1, threshold = 1))
        }
    }

    @ParameterizedTest
    @ValueSource(ints = [0, -1])
    fun thresholdBelowOneIsRejected(threshold: Int) {
        assertThrows<IllegalArgumentException> { AppReviewImpl(threshold) }
    }

    @Test
    fun theSharedInstanceIsReused() {
        assertTrue(AppReviewImpl.getInstance() === AppReviewImpl.getInstance())
    }
}
