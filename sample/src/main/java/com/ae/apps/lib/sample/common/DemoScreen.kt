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

package com.ae.apps.lib.sample.common

import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.annotation.LayoutRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import com.ae.apps.lib.sample.R
import com.ae.apps.lib.ui.applySystemBarInsets
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.snackbar.Snackbar

/**
 * Shows [layout] edge-to-edge with the shared toolbar and an up button. The layout includes
 * `@layout/app_bar` and has a view with the id `content`, which is padded for the navigation bar.
 *
 * `applySystemBarInsets` comes from the `ui` module; the title is the activity's label.
 */
internal fun AppCompatActivity.setUpDemoScreen(
    @LayoutRes layout: Int,
    showUp: Boolean = true
) {
    enableEdgeToEdge()
    setContentView(layout)
    val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
    setSupportActionBar(toolbar)
    if (showUp) {
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }
    }
    findViewById<View>(R.id.app_bar).applySystemBarInsets(top = true)
    findViewById<View>(R.id.content).applySystemBarInsets(bottom = true)
}

/** A short message at the bottom of a demo screen. */
internal fun AppCompatActivity.showMessage(@StringRes message: Int) {
    Snackbar.make(findViewById(R.id.content), message, Snackbar.LENGTH_LONG).show()
}

internal fun AppCompatActivity.showMessage(message: CharSequence) {
    Snackbar.make(findViewById(R.id.content), message, Snackbar.LENGTH_LONG).show()
}
