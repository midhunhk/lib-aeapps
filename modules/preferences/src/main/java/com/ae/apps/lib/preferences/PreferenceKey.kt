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
 * A typed preference: its [name] in the store and the [defaultValue] read while nothing is stored.
 *
 * Declare keys once, for example in an object, and use them with a [PreferenceStore]:
 *
 * ```
 * object AppKeys {
 *     val selectedGroup = PreferenceKey.stringKey("pref_key_selected_contact_group", "0")
 *     val welcomeShown = PreferenceKey.booleanKey("pref_key_welcome_shown")
 * }
 * ```
 *
 * Two keys with the same name refer to the same stored value, so give each name one type. A stored
 * value of another type, for example one imported from `SharedPreferences` under the same name, is
 * read as [defaultValue].
 */
public class PreferenceKey<T : Any> private constructor(
    public val name: String,
    public val defaultValue: T,
    internal val type: PreferenceType
) {
    init {
        require(name.isNotBlank()) { "A preference key needs a name" }
    }

    override fun equals(other: Any?): Boolean = other is PreferenceKey<*> &&
        other.name == name &&
        other.type == type &&
        other.defaultValue == defaultValue

    override fun hashCode(): Int =
        (name.hashCode() * 31 + type.hashCode()) * 31 + defaultValue.hashCode()

    override fun toString(): String =
        "PreferenceKey($name: ${type.name.lowercase()} = $defaultValue)"

    public companion object {
        /** A `Boolean` preference, `false` unless [defaultValue] says otherwise. */
        @JvmStatic
        @JvmOverloads
        public fun booleanKey(name: String, defaultValue: Boolean = false): PreferenceKey<Boolean> =
            PreferenceKey(name, defaultValue, PreferenceType.BOOLEAN)

        /** An `Int` preference, `0` unless [defaultValue] says otherwise. */
        @JvmStatic
        @JvmOverloads
        public fun intKey(name: String, defaultValue: Int = 0): PreferenceKey<Int> =
            PreferenceKey(name, defaultValue, PreferenceType.INT)

        /** A `Long` preference, `0` unless [defaultValue] says otherwise. Use it for timestamps. */
        @JvmStatic
        @JvmOverloads
        public fun longKey(name: String, defaultValue: Long = 0L): PreferenceKey<Long> =
            PreferenceKey(name, defaultValue, PreferenceType.LONG)

        /** A `Float` preference, `0` unless [defaultValue] says otherwise. */
        @JvmStatic
        @JvmOverloads
        public fun floatKey(name: String, defaultValue: Float = 0f): PreferenceKey<Float> =
            PreferenceKey(name, defaultValue, PreferenceType.FLOAT)

        /** A `String` preference, empty unless [defaultValue] says otherwise. */
        @JvmStatic
        @JvmOverloads
        public fun stringKey(name: String, defaultValue: String = ""): PreferenceKey<String> =
            PreferenceKey(name, defaultValue, PreferenceType.STRING)

        /** A preference holding a set of strings, empty unless [defaultValue] says otherwise. */
        @JvmStatic
        @JvmOverloads
        public fun stringSetKey(
            name: String,
            defaultValue: Set<String> = emptySet()
        ): PreferenceKey<Set<String>> =
            PreferenceKey(name, defaultValue.toSet(), PreferenceType.STRING_SET)
    }
}

/** The value types a [PreferenceKey] can hold, the same as those of `SharedPreferences`. */
internal enum class PreferenceType {
    BOOLEAN,
    INT,
    LONG,
    FLOAT,
    STRING,
    STRING_SET
    ;

    /** Whether [value], as stored, has this type. */
    fun matches(value: Any): Boolean = when (this) {
        BOOLEAN -> value is Boolean
        INT -> value is Int
        LONG -> value is Long
        FLOAT -> value is Float
        STRING -> value is String
        STRING_SET -> value is Set<*> && value.all { it is String }
    }
}

/** The value stored for this key in [values], or [PreferenceKey.defaultValue]. */
@Suppress("UNCHECKED_CAST")
internal fun <T : Any> PreferenceKey<T>.valueIn(values: Map<String, Any>): T {
    val stored = values[name] ?: return defaultValue
    return if (type.matches(stored)) stored as T else defaultValue
}
