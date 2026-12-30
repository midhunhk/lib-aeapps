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
package com.ae.apps.lib.preferences.impl

import android.content.Context
import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.ae.apps.lib.preferences.LegacyPreferences
import com.ae.apps.lib.preferences.PreferenceKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock

@OptIn(ExperimentalCoroutinesApi::class)
class DataStorePreferenceStoreTest {
    private val enabled = PreferenceKey.booleanKey("enabled")
    private val count = PreferenceKey.intKey("count", defaultValue = 3)
    private val since = PreferenceKey.longKey("since")
    private val ratio = PreferenceKey.floatKey("ratio")
    private val group = PreferenceKey.stringKey("group", defaultValue = "all")
    private val tags = PreferenceKey.stringSetKey("tags")

    // DataStore's file storage replaces its file with File.renameTo, which fails on Windows once
    // the file exists. These tests are about the store, so they keep the values in memory.
    private class InMemoryDataStore(initial: Preferences = emptyPreferences()) :
        DataStore<Preferences> {
        private val state = MutableStateFlow(initial)
        private val mutex = Mutex()

        override val data: StateFlow<Preferences> = state

        override suspend fun updateData(
            transform: suspend (t: Preferences) -> Preferences
        ): Preferences = mutex.withLock { transform(state.value).also { state.value = it } }
    }

    private fun store() = DataStorePreferenceStore(InMemoryDataStore())

    /** Runs [migration] the way DataStore does when it first reads its file. */
    private suspend fun migrate(
        migration: DataMigration<Preferences>,
        start: Preferences = emptyPreferences()
    ): Preferences {
        if (!migration.shouldMigrate(start)) return start
        return migration.migrate(start).also { migration.cleanUp() }
    }

    @Test
    fun readsDefaultsUntilValuesAreSaved() = runTest {
        val store = store()
        assertEquals(false, store.get(enabled))
        assertEquals(3, store.get(count))
        assertEquals("all", store.get(group))
        assertEquals(emptySet<String>(), store.get(tags))

        store.set(enabled, true)
        store.set(count, 7)
        store.set(since, 1_700_000_000_000L)
        store.set(ratio, 0.5f)
        store.set(group, "42")
        store.set(tags, setOf("a", "b"))

        assertEquals(true, store.get(enabled))
        assertEquals(7, store.get(count))
        assertEquals(1_700_000_000_000L, store.get(since))
        assertEquals(0.5f, store.get(ratio))
        assertEquals("42", store.get(group))
        assertEquals(setOf("a", "b"), store.get(tags))
    }

    @Test
    fun observeEmitsTheValueAndEachChange() = runTest {
        val store = store()
        val seen = mutableListOf<String>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            store.observe(group).toList(seen)
        }
        store.set(group, "1")
        // Another key changing, or the same value saved again, emits nothing
        store.set(count, 9)
        store.set(group, "1")
        store.set(group, "2")
        store.remove(group)
        testScheduler.advanceUntilIdle()

        assertEquals(listOf("all", "1", "2", "all"), seen)
    }

    @Test
    fun removeAndClearGoBackToDefaults() = runTest {
        val store = store()
        store.set(count, 1)
        store.set(group, "x")
        store.remove(count)
        assertEquals(3, store.get(count))
        assertEquals("x", store.get(group))

        store.clear()
        assertEquals("all", store.get(group))
    }

    @Test
    fun editAppliesSeveralChangesTogether() = runTest {
        val store = store()
        store.set(count, 1)
        store.edit {
            this[count] = this[count] + 1
            this[group] = "edited"
            remove(enabled)
        }
        assertEquals(2, store.get(count))
        assertEquals("edited", store.get(group))
    }

    @Test
    fun aValueOfAnotherTypeReadsAsTheDefault() = runTest {
        val store = store()
        store.set(PreferenceKey.stringKey("count"), "seven")
        assertEquals(3, store.get(count))
    }

    @Test
    fun importMovesTheListedValuesFromSharedPreferences() = runTest {
        val legacy =
            MapSharedPreferences(
                mapOf(
                    "group" to "42",
                    "enabled" to true,
                    "tags" to setOf("x"),
                    "unrelated" to 5
                )
            )
        val context =
            mock<Context> {
                on { packageName } doReturn "com.example.app"
                on {
                    getSharedPreferences("com.example.app_preferences", Context.MODE_PRIVATE)
                } doReturn legacy
            }
        val migration = LegacyPreferences.defaultPreferences(
            group,
            enabled,
            tags
        ).migration(context)
        val store = DataStorePreferenceStore(InMemoryDataStore(migrate(migration)))

        assertEquals("42", store.get(group))
        assertEquals(true, store.get(enabled))
        assertEquals(setOf("x"), store.get(tags))
        assertEquals(3, store.get(count))
        // Values that were not listed stay where they were, and are not imported
        assertEquals(mapOf("unrelated" to 5), legacy.values)
        assertEquals(0, store.get(PreferenceKey.intKey("unrelated")))
    }

    @Test
    fun importRunsOnce() = runTest {
        val legacy = MapSharedPreferences(mapOf("group" to "old", "unrelated" to 5))
        val migration = LegacyPreferences.file(
            "old_settings",
            group
        ).migration(contextWith(legacy))

        val imported = migrate(migration)
        assertEquals("old", DataStorePreferenceStore(InMemoryDataStore(imported)).get(group))
        assertEquals(mapOf("unrelated" to 5), legacy.values)
        assertFalse(migration.shouldMigrate(imported))
    }

    @Test
    fun importKeepsWhatTheStoreHolds() = runTest {
        val legacy = MapSharedPreferences(mapOf("group" to "old"))
        val migration = LegacyPreferences.file(
            "old_settings",
            group
        ).migration(contextWith(legacy))

        val imported =
            migrate(migration, preferencesOf(stringPreferencesKey("group") to "held"))
        assertEquals("held", DataStorePreferenceStore(InMemoryDataStore(imported)).get(group))
    }

    private fun contextWith(oldSettings: MapSharedPreferences) = mock<Context> {
        on { getSharedPreferences("old_settings", Context.MODE_PRIVATE) } doReturn oldSettings
    }

    @Test
    fun storeNamesMustBePlainFileNames() {
        val context = mock<Context>()
        listOf("", "../escape", "a/b", "with space").forEach { name ->
            assertThrows<IllegalArgumentException> {
                DataStorePreferenceStore.forFile(context, name, emptyList())
            }
        }
    }
}
