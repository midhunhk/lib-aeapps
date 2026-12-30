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
package com.ae.apps.lib.testing

import com.ae.apps.lib.preferences.PreferenceKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FakePreferenceStoreTest {

    private val group = PreferenceKey.stringKey("group", "all")
    private val count = PreferenceKey.intKey("count")

    @Test
    fun `starts with the given values and reads defaults for the rest`() = runTest {
        val store = FakePreferenceStore(mapOf("group" to "42", "count" to "not a number"))
        assertEquals("42", store.get(group))
        assertEquals(0, store.get(count))
    }

    @Test
    fun `writes show in values and in observers`() = runTest {
        val store = FakePreferenceStore()
        val seen = mutableListOf<String>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            store.observe(group).toList(seen)
        }

        store.set(group, "1")
        store.edit {
            this[count] = this[count] + 2
            this[group] = "2"
        }
        store.remove(group)

        assertEquals(listOf("all", "1", "2", "all"), seen)
        assertEquals(mapOf("count" to 2), store.values)

        store.clear()
        assertEquals(emptyMap<String, Any>(), store.values)
    }
}
