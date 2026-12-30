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
package com.ae.apps.lib.review

import android.content.Context
import android.content.SharedPreferences

/** The review counters, kept in the library's own preferences file. */
internal class ReviewCounters(private val store: SharedPreferences) {

    var interactions: Int
        get() = store.getInt(KEY_INTERACTIONS, 0)
        set(value) = store.edit().putInt(KEY_INTERACTIONS, value).apply()

    var timesPrompted: Int
        get() = store.getInt(KEY_TIMES_PROMPTED, 0)
        set(value) = store.edit().putInt(KEY_TIMES_PROMPTED, value).apply()

    companion object {
        const val STORE_NAME = "com.ae.apps.lib.review"

        const val KEY_INTERACTIONS = "interactions"
        const val KEY_TIMES_PROMPTED = "times_prompted"
        const val KEY_MIGRATED = "migrated_from_default_preferences"

        // Where versions before 6.0 kept the counters, in the app's default preferences
        const val LEGACY_KEY_INTERACTIONS = "key_review_user_interaction_count"
        const val LEGACY_KEY_TIMES_PROMPTED = "key_review_times_prompted"

        fun of(context: Context): ReviewCounters {
            val app = context.applicationContext ?: context
            val store = app.getSharedPreferences(STORE_NAME, Context.MODE_PRIVATE)
            // The file androidx.preference's getDefaultSharedPreferences uses
            val legacy = app.getSharedPreferences(
                app.packageName + "_preferences",
                Context.MODE_PRIVATE
            )
            migrate(legacy, store)
            return ReviewCounters(store)
        }

        /** Moves counters from [legacy] to [store] once, and removes them from [legacy]. */
        fun migrate(legacy: SharedPreferences, store: SharedPreferences) {
            if (store.getBoolean(KEY_MIGRATED, false)) return
            val hadInteractions = legacy.contains(LEGACY_KEY_INTERACTIONS)
            val hadPrompts = legacy.contains(LEGACY_KEY_TIMES_PROMPTED)

            val editor = store.edit()
            if (hadInteractions) {
                editor.putInt(
                    KEY_INTERACTIONS,
                    legacy.getInt(LEGACY_KEY_INTERACTIONS, 0)
                )
            }
            if (hadPrompts) {
                editor.putInt(
                    KEY_TIMES_PROMPTED,
                    legacy.getInt(LEGACY_KEY_TIMES_PROMPTED, 0)
                )
            }
            editor.putBoolean(KEY_MIGRATED, true).apply()

            if (hadInteractions || hadPrompts) {
                legacy.edit()
                    .remove(LEGACY_KEY_INTERACTIONS)
                    .remove(LEGACY_KEY_TIMES_PROMPTED)
                    .apply()
            }
        }
    }
}
