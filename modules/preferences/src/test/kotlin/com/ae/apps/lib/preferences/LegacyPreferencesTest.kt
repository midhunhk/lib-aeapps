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
package com.ae.apps.lib.preferences

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class LegacyPreferencesTest {
    private val group = PreferenceKey.stringKey("group")
    private val shown = PreferenceKey.booleanKey("shown")

    @Test
    fun defaultPreferencesNeedsKeys() {
        assertThrows<IllegalArgumentException> { LegacyPreferences.defaultPreferences() }

        val legacy = LegacyPreferences.defaultPreferences(group, shown)
        assertNull(legacy.fileName)
        assertEquals(setOf("group", "shown"), legacy.keyNames)
    }

    @Test
    fun aNamedFileCanMoveEverything() {
        val legacy = LegacyPreferences.file("settings")
        assertEquals("settings", legacy.fileName)
        assertEquals(emptySet<String>(), legacy.keyNames)
    }

    @Test
    fun keysNeedANameAndCompareByValue() {
        assertThrows<IllegalArgumentException> { PreferenceKey.intKey(" ") }
        assertEquals(PreferenceKey.intKey("a", 1), PreferenceKey.intKey("a", 1))
        assert(PreferenceKey.intKey("a", 1) != PreferenceKey.intKey("a", 2))
        assert(PreferenceKey.intKey("a") != PreferenceKey.longKey("a"))
    }
}
