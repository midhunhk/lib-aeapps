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

import com.ae.apps.lib.preferences.PreferenceEditor
import com.ae.apps.lib.preferences.PreferenceKey
import com.ae.apps.lib.preferences.PreferenceStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * An in-memory [PreferenceStore] for unit tests. Start it with stored values by key name, the way
 * they would be in the store or in the `SharedPreferences` an app imports from:
 *
 * ```
 * val preferences = FakePreferenceStore(mapOf("pref_key_selected_contact_group" to "42"))
 * ```
 *
 * [values] shows what is stored, for assertions. Like the real store, a value of another type
 * than the key reads as the key's default.
 */
public class FakePreferenceStore(initialValues: Map<String, Any> = emptyMap()) : PreferenceStore {
    private val state = MutableStateFlow(initialValues.toMap())

    /** The stored values by key name. */
    public val values: Map<String, Any> get() = state.value

    override fun <T : Any> observe(key: PreferenceKey<T>): Flow<T> = state.map {
        key.readFrom(it)
    }.distinctUntilChanged()

    override suspend fun <T : Any> get(key: PreferenceKey<T>): T = key.readFrom(state.value)

    override suspend fun <T : Any> set(key: PreferenceKey<T>, value: T) {
        edit { this[key] = value }
    }

    override suspend fun remove(key: PreferenceKey<*>) {
        edit { remove(key) }
    }

    override suspend fun edit(changes: PreferenceEditor.() -> Unit) {
        val editor = Editor(state.value.toMutableMap())
        editor.changes()
        state.value = editor.values.toMap()
    }

    override suspend fun clear() {
        state.value = emptyMap()
    }

    private class Editor(val values: MutableMap<String, Any>) : PreferenceEditor {
        override fun <T : Any> get(key: PreferenceKey<T>): T = key.readFrom(values)

        override fun <T : Any> set(key: PreferenceKey<T>, value: T) {
            values[key.name] = if (value is Set<*>) value.toSet() else value
        }

        override fun remove(key: PreferenceKey<*>) {
            values.remove(key.name)
        }
    }
}

@Suppress("UNCHECKED_CAST")
private fun <T : Any> PreferenceKey<T>.readFrom(values: Map<String, Any>): T {
    val stored = values[name] ?: return defaultValue
    val sameType =
        if (defaultValue is Set<*>) {
            stored is Set<*> && stored.all { it is String }
        } else {
            defaultValue::class.javaObjectType.isInstance(stored)
        }
    return if (sameType) stored as T else defaultValue
}
