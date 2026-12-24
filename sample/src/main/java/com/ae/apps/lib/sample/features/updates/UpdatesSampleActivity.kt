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
package com.ae.apps.lib.sample.features.updates

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.ae.apps.lib.appupdate.UpdateError
import com.ae.apps.lib.appupdate.UpdatePolicy
import com.ae.apps.lib.appupdate.UpdateState
import com.ae.apps.lib.appupdate.UpdateType
import com.ae.apps.lib.appupdate.appUpdater
import com.ae.apps.lib.sample.R
import com.ae.apps.lib.ui.applySystemBarInsets
import kotlinx.coroutines.launch

/**
 * Google Play in-app updates (`app-update`): checks for an update, starts a flexible or an
 * immediate update, shows the download and installs it.
 *
 * Play offers updates only to apps installed from Google Play, so this screen needs the sample
 * uploaded to an internal test track with a higher versionCode released after the installed one.
 * Elsewhere the check reports that the app is not from Google Play.
 */
class UpdatesSampleActivity : AppCompatActivity() {
    // Created before onCreate, as it registers for an activity result
    private val updater = appUpdater(UpdatePolicy(immediatePriority = 4, remindAfterDays = 3))

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_updates_sample)
        findViewById<View>(R.id.updatesSampleRoot).applySystemBarInsets(top = true, bottom = true)

        val status = findViewById<TextView>(R.id.updateStatus)
        val progress = findViewById<ProgressBar>(R.id.updateProgress)
        val flexible = findViewById<Button>(R.id.startFlexible)
        val immediate = findViewById<Button>(R.id.startImmediate)
        val install = findViewById<Button>(R.id.installUpdate)

        findViewById<View>(R.id.checkForUpdate).setOnClickListener {
            lifecycleScope.launch { updater.checkForUpdate() }
        }
        flexible.setOnClickListener { updater.startUpdate(UpdateType.FLEXIBLE) }
        immediate.setOnClickListener { updater.startUpdate(UpdateType.IMMEDIATE) }
        install.setOnClickListener { updater.completeUpdate() }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                updater.state.collect { state ->
                    status.text = describe(state)
                    val available = state as? UpdateState.Available
                    flexible.isEnabled = available != null && UpdateType.FLEXIBLE in available.allowedTypes
                    immediate.isEnabled = available != null && UpdateType.IMMEDIATE in available.allowedTypes
                    install.visibility = if (state == UpdateState.Downloaded) View.VISIBLE else View.GONE
                    progress.visibility = if (state is UpdateState.Downloading) View.VISIBLE else View.GONE
                    if (state is UpdateState.Downloading) {
                        progress.isIndeterminate = state.totalBytes == 0L
                        progress.progress = (state.progress * 100).toInt()
                    }
                }
            }
        }
    }

    private fun describe(state: UpdateState): String =
        when (state) {
            UpdateState.NotChecked -> getString(R.string.updates_sample_not_checked)
            UpdateState.Checking -> getString(R.string.updates_sample_checking)
            UpdateState.UpToDate -> getString(R.string.updates_sample_up_to_date)
            is UpdateState.Available ->
                getString(
                    R.string.updates_sample_available,
                    state.versionCode,
                    state.recommended?.name?.lowercase() ?: getString(R.string.updates_sample_none),
                )
            is UpdateState.Downloading -> getString(R.string.updates_sample_downloading)
            UpdateState.Downloaded -> getString(R.string.updates_sample_downloaded)
            UpdateState.Installing -> getString(R.string.updates_sample_installing)
            is UpdateState.Failed ->
                getString(
                    when (state.error) {
                        UpdateError.NOT_FROM_PLAY -> R.string.updates_sample_not_from_play
                        UpdateError.PLAY_UNAVAILABLE -> R.string.updates_sample_play_unavailable
                        // Play also says this for apps it did not install, as on emulators
                        UpdateError.NOT_ALLOWED -> R.string.updates_sample_not_allowed
                        UpdateError.ERROR -> R.string.updates_sample_failed
                    },
                )
        }
}
