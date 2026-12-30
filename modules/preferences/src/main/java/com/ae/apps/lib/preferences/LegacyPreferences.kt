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

/**
 * `SharedPreferences` values to move into a [PreferenceStore], for apps whose earlier versions
 * kept them there. Pass it as `importFrom` when getting the store:
 *
 * ```
 * val store = PreferenceStore(
 *     context,
 *     "settings",
 *     importFrom = listOf(
 *         LegacyPreferences.defaultPreferences(AppKeys.selectedGroup, AppKeys.welcomeShown),
 *     ),
 * )
 * ```
 *
 * The values are moved the first time the store is read, before it returns anything, and keep
 * their names and types. Moved values are removed from the `SharedPreferences` file, and the file
 * is deleted once it is empty, so the import runs only once. A value the store already holds is
 * kept, and the old one is not imported.
 *
 * Only list the keys this store owns: values left out stay in `SharedPreferences`, which matters
 * for the default file if it also backs a settings screen or another library.
 */
public class LegacyPreferences private constructor(
    /** The `SharedPreferences` file, or `null` for the app's default preferences. */
    public val fileName: String?,
    /** The names of the values to move; empty moves every value in the file. */
    public val keyNames: Set<String>
) {
    override fun equals(other: Any?): Boolean =
        other is LegacyPreferences && other.fileName == fileName && other.keyNames == keyNames

    override fun hashCode(): Int = fileName.hashCode() * 31 + keyNames.hashCode()

    override fun toString(): String = "LegacyPreferences(${fileName ?: "default"}, $keyNames)"

    public companion object {
        /**
         * Values of [keys] in the app's default `SharedPreferences`, the file that
         * `PreferenceManager.getDefaultSharedPreferences` returns. At least one key is needed.
         */
        @JvmStatic
        public fun defaultPreferences(vararg keys: PreferenceKey<*>): LegacyPreferences {
            // The default file often backs a settings screen or other libraries too
            require(keys.isNotEmpty()) { "Name the keys to move from the default preferences" }
            return LegacyPreferences(null, names(keys))
        }

        /**
         * Values of [keys] in the `SharedPreferences` file [fileName], the name passed to
         * `Context.getSharedPreferences`. With no keys, every value in the file is moved.
         */
        @JvmStatic
        public fun file(fileName: String, vararg keys: PreferenceKey<*>): LegacyPreferences {
            require(fileName.isNotBlank()) { "A SharedPreferences file needs a name" }
            return LegacyPreferences(fileName, names(keys))
        }

        private fun names(keys: Array<out PreferenceKey<*>>): Set<String> =
            keys.mapTo(linkedSetOf()) {
                it.name
            }
    }
}
