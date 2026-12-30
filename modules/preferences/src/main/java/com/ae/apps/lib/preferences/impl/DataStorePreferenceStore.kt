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
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.ae.apps.lib.preferences.LegacyPreferences
import com.ae.apps.lib.preferences.PreferenceEditor
import com.ae.apps.lib.preferences.PreferenceKey
import com.ae.apps.lib.preferences.PreferenceStore
import com.ae.apps.lib.preferences.PreferenceType
import com.ae.apps.lib.preferences.valueIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** [PreferenceStore] on a DataStore of [Preferences]. */
internal class DataStorePreferenceStore(private val dataStore: DataStore<Preferences>) :
    PreferenceStore {
    override fun <T : Any> observe(key: PreferenceKey<T>): Flow<T> = dataStore.data
        .map { key.valueIn(it.byName()) }
        .distinctUntilChanged()

    override suspend fun <T : Any> get(key: PreferenceKey<T>): T =
        key.valueIn(dataStore.data.first().byName())

    override suspend fun <T : Any> set(key: PreferenceKey<T>, value: T) {
        dataStore.edit { it.put(key, value) }
    }

    override suspend fun remove(key: PreferenceKey<*>) {
        dataStore.edit { it.remove(key.storeKey()) }
    }

    override suspend fun edit(changes: PreferenceEditor.() -> Unit) {
        dataStore.edit { Editor(it).changes() }
    }

    override suspend fun clear() {
        dataStore.edit { it.clear() }
    }

    private class Editor(private val preferences: MutablePreferences) : PreferenceEditor {
        override fun <T : Any> get(key: PreferenceKey<T>): T = key.valueIn(preferences.byName())

        override fun <T : Any> set(key: PreferenceKey<T>, value: T) {
            preferences.put(key, value)
        }

        override fun remove(key: PreferenceKey<*>) {
            preferences.remove(key.storeKey())
        }
    }

    internal companion object {
        private val validName = Regex("[A-Za-z0-9._-]+")

        // DataStore allows one instance per file in a process
        private val stores = HashMap<String, PreferenceStore>()

        fun forFile(
            context: Context,
            name: String,
            importFrom: List<LegacyPreferences>
        ): PreferenceStore {
            require(validName.matches(name)) {
                "A preference store name may hold letters, digits, '.', '_' and '-': \"$name\""
            }
            return synchronized(stores) {
                stores.getOrPut(name) {
                    DataStorePreferenceStore(
                        PreferenceDataStoreFactory.create(
                            migrations = importFrom.map { it.migration(context) },
                            produceFile = { context.preferencesDataStoreFile(name) }
                        )
                    )
                }
            }
        }
    }
}

/** The DataStore migration that moves these `SharedPreferences` values. */
internal fun LegacyPreferences.migration(context: Context): DataMigration<Preferences> {
    // The name PreferenceManager.getDefaultSharedPreferences uses
    val file = fileName ?: "${context.packageName}_preferences"
    // An empty set would move nothing; leaving it out moves everything
    return if (keyNames.isEmpty()) {
        SharedPreferencesMigration(context, file)
    } else {
        SharedPreferencesMigration(context, file, keyNames)
    }
}

/** The stored values by key name. */
internal fun Preferences.byName(): Map<String, Any> = asMap().mapKeys { it.key.name }

private fun <T : Any> MutablePreferences.put(key: PreferenceKey<T>, value: T) {
    val stored: Any = if (value is Set<*>) value.toSet() else value
    @Suppress("UNCHECKED_CAST")
    set(key.storeKey() as Preferences.Key<Any>, stored)
}

/** The DataStore key for [PreferenceKey]; DataStore compares keys by name. */
private fun PreferenceKey<*>.storeKey(): Preferences.Key<*> = when (type) {
    PreferenceType.BOOLEAN -> booleanPreferencesKey(name)
    PreferenceType.INT -> intPreferencesKey(name)
    PreferenceType.LONG -> longPreferencesKey(name)
    PreferenceType.FLOAT -> floatPreferencesKey(name)
    PreferenceType.STRING -> stringPreferencesKey(name)
    PreferenceType.STRING_SET -> stringSetPreferencesKey(name)
}
