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

import android.content.Context
import com.ae.apps.lib.preferences.impl.DataStorePreferenceStore
import kotlinx.coroutines.flow.Flow

/**
 * Typed preferences kept in a file of the app's own storage, on Jetpack DataStore.
 *
 * Reads are [Flow]s that emit the current value and then each change, and writes are `suspend`
 * functions that return once the value is saved. Nothing is read or written on the main thread.
 *
 * Get a store with [PreferenceStore] (the function) and keep it for the life of the process, for
 * example in the `Application` or a dependency-injection singleton:
 *
 * ```
 * val store = PreferenceStore(context, "settings")
 *
 * store.observe(AppKeys.selectedGroup).collect { groupId -> showGroup(groupId) }
 * store.set(AppKeys.selectedGroup, "42")
 * ```
 *
 * In tests, use `FakePreferenceStore` from the `testing` module.
 */
public interface PreferenceStore {
    /** The value of [key], emitted now and again each time it changes. */
    public fun <T : Any> observe(key: PreferenceKey<T>): Flow<T>

    /** The current value of [key], or its default when nothing is stored. */
    public suspend fun <T : Any> get(key: PreferenceKey<T>): T

    /** Saves [value] for [key]. */
    public suspend fun <T : Any> set(key: PreferenceKey<T>, value: T)

    /** Removes the stored value of [key], so it reads as its default again. */
    public suspend fun remove(key: PreferenceKey<*>)

    /**
     * Applies several changes at once: other readers see all of them or none. [changes] runs
     * before anything is saved, and must not suspend or do slow work.
     */
    public suspend fun edit(changes: PreferenceEditor.() -> Unit)

    /** Removes every value in this store. */
    public suspend fun clear()
}

/** The changes to make in one [PreferenceStore.edit]. */
public interface PreferenceEditor {
    /** The value of [key] as it stands in this edit. */
    public operator fun <T : Any> get(key: PreferenceKey<T>): T

    /** Saves [value] for [key]. */
    public operator fun <T : Any> set(key: PreferenceKey<T>, value: T)

    /** Removes the stored value of [key]. */
    public fun remove(key: PreferenceKey<*>)
}

/**
 * Returns the store kept in the file named [name], in the app's private storage
 * (`files/datastore/<name>.preferences_pb`). Each name gives one store per process: calling this
 * again with the same name returns the same instance.
 *
 * [importFrom] moves values that earlier versions of the app kept in `SharedPreferences` into
 * this store, the first time it is read; see [LegacyPreferences]. Only the first call for a name
 * sets what is imported.
 *
 * [name] may hold letters, digits, `.`, `_` and `-`.
 */
@JvmOverloads
public fun PreferenceStore(
    context: Context,
    name: String,
    importFrom: List<LegacyPreferences> = emptyList()
): PreferenceStore = DataStorePreferenceStore.forFile(context.applicationContext, name, importFrom)
