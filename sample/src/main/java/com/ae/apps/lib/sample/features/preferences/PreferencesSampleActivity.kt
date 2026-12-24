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
package com.ae.apps.lib.sample.features.preferences

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.ae.apps.lib.preferences.PreferenceKey
import com.ae.apps.lib.preferences.PreferenceStore
import com.ae.apps.lib.sample.R
import com.ae.apps.lib.ui.applySystemBarInsets
import kotlinx.coroutines.launch

/** The sample's preference keys, declared once. */
object SampleKeys {
    val timesOpened = PreferenceKey.intKey("times_opened")
    val compactList = PreferenceKey.booleanKey("compact_list")
}

/**
 * Typed preferences on DataStore (`preferences`): a counter saved each time the screen opens and
 * a switch whose value survives restarts. Both views follow the store, so a change made anywhere
 * shows here.
 */
class PreferencesSampleActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_preferences_sample)
        findViewById<View>(R.id.preferencesSampleRoot).applySystemBarInsets(top = true, bottom = true)

        // One store per name and process; an app would keep it in its Application or DI graph
        val store = PreferenceStore(this, "sample_settings")
        val timesOpened = findViewById<TextView>(R.id.timesOpened)
        val compactList = findViewById<SwitchCompat>(R.id.compactList)

        if (savedInstanceState == null) {
            lifecycleScope.launch {
                store.edit { this[SampleKeys.timesOpened] = this[SampleKeys.timesOpened] + 1 }
            }
        }
        compactList.setOnCheckedChangeListener { button, checked ->
            if (button.isPressed) lifecycleScope.launch { store.set(SampleKeys.compactList, checked) }
        }
        findViewById<View>(R.id.resetPreferences).setOnClickListener {
            lifecycleScope.launch { store.clear() }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    store.observe(SampleKeys.timesOpened).collect {
                        timesOpened.text = resources.getQuantityString(R.plurals.preferences_sample_times_opened, it, it)
                    }
                }
                launch {
                    store.observe(SampleKeys.compactList).collect { compactList.isChecked = it }
                }
            }
        }
    }
}
