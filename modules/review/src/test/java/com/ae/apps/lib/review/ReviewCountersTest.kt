package com.ae.apps.lib.review

import com.ae.apps.lib.review.ReviewCounters.Companion.KEY_INTERACTIONS
import com.ae.apps.lib.review.ReviewCounters.Companion.KEY_TIMES_PROMPTED
import com.ae.apps.lib.review.ReviewCounters.Companion.LEGACY_KEY_INTERACTIONS
import com.ae.apps.lib.review.ReviewCounters.Companion.LEGACY_KEY_TIMES_PROMPTED
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

class ReviewCountersTest {

    @Test
    fun countersStartAtZeroAndAreSaved() {
        val store = FakeSharedPreferences()
        val counters = ReviewCounters(store)

        assertEquals(0, counters.interactions)
        counters.interactions += 1
        counters.interactions += 1
        counters.timesPrompted += 1

        assertEquals(2, ReviewCounters(store).interactions)
        assertEquals(1, ReviewCounters(store).timesPrompted)
    }

    @Test
    fun oldCountersMoveOutOfTheAppsPreferences() {
        val legacy = FakeSharedPreferences(
            mapOf(
                LEGACY_KEY_INTERACTIONS to 12,
                LEGACY_KEY_TIMES_PROMPTED to 2,
                "app_setting" to true
            )
        )
        val store = FakeSharedPreferences()

        ReviewCounters.migrate(legacy, store)

        assertEquals(12, store.getInt(KEY_INTERACTIONS, 0))
        assertEquals(2, store.getInt(KEY_TIMES_PROMPTED, 0))
        // No library keys left in the app's preferences; the app's own settings are untouched
        assertEquals(mapOf("app_setting" to true), legacy.all)
    }

    @Test
    fun migrationRunsOnlyOnce() {
        val store = FakeSharedPreferences()
        ReviewCounters.migrate(FakeSharedPreferences(), store)
        ReviewCounters(store).interactions = 3

        // Keys reappearing in the app's preferences later (for example from an old backup) are not copied over
        val legacy = FakeSharedPreferences(mapOf(LEGACY_KEY_INTERACTIONS to 40))
        ReviewCounters.migrate(legacy, store)

        assertEquals(3, store.getInt(KEY_INTERACTIONS, 0))
        assertEquals(40, legacy.getInt(LEGACY_KEY_INTERACTIONS, 0))
    }

    @Test
    fun withNothingToMove_theAppsPreferencesAreNotWritten() {
        val legacy = FakeSharedPreferences(mapOf("app_setting" to "x"))
        val store = FakeSharedPreferences()

        ReviewCounters.migrate(legacy, store)

        assertEquals(mapOf("app_setting" to "x"), legacy.all)
        assertFalse(store.contains(KEY_INTERACTIONS))
    }
}
