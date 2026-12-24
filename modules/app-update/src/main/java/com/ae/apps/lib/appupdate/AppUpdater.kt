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
@file:JvmName("AppUpdaters")

package com.ae.apps.lib.appupdate

import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.ae.apps.lib.appupdate.impl.PlayUpdateSource
import com.ae.apps.lib.appupdate.impl.UpdateController
import com.ae.apps.lib.appupdate.impl.UpdateLifecycleObserver
import com.ae.apps.lib.preferences.PreferenceStore
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Google Play in-app updates for one screen. Create it with [appUpdater] while the activity is
 * being created, then check when the screen starts:
 *
 * ```
 * class MainActivity : AppCompatActivity() {
 *     private val updater = appUpdater(UpdatePolicy(immediatePriority = 4))
 *
 *     override fun onCreate(savedInstanceState: Bundle?) {
 *         super.onCreate(savedInstanceState)
 *         lifecycleScope.launch {
 *             repeatOnLifecycle(Lifecycle.State.STARTED) {
 *                 updater.state.collect { state ->
 *                     if (state is UpdateState.Downloaded) showRestartSnackbar { updater.completeUpdate() }
 *                 }
 *             }
 *         }
 *         if (savedInstanceState == null) lifecycleScope.launch { updater.checkAndStartUpdate() }
 *     }
 * }
 * ```
 *
 * The updater follows the activity: it listens for download progress while the activity is
 * started, and when the activity resumes it reports a flexible update that finished downloading
 * meanwhile and brings back an immediate update the user left. When the user turns down a flexible
 * update, it is not suggested again for [UpdatePolicy.remindAfterDays] days.
 *
 * Updates work only in apps installed from Google Play, for example from an internal test track.
 * Elsewhere checks end in [UpdateState.Failed], usually with [UpdateError.NOT_FROM_PLAY]; some
 * devices and emulators report [UpdateError.NOT_ALLOWED] instead. In tests, use `FakeAppUpdater`
 * from the `testing` module.
 */
public interface AppUpdater {
    /** Where the update stands; starts as [UpdateState.NotChecked]. */
    public val state: StateFlow<UpdateState>

    /** Asks Google Play for an update and returns the new [state]. */
    public suspend fun checkForUpdate(): UpdateState

    /**
     * Starts Play's update flow of [type] for the update found by the last check. Returns `false`
     * when there is no available update or Play does not allow [type] for it. The outcome shows in
     * [state]: [UpdateState.Downloading] for a flexible update the user accepted, or
     * [UpdateState.Available] again when they turned it down.
     *
     * After an immediate update is turned down, the app decides what happens, for example
     * closing a screen that needs the new version.
     */
    public fun startUpdate(type: UpdateType): Boolean

    /** Checks for an update and starts the type the [UpdatePolicy] recommends, if any. */
    public suspend fun checkAndStartUpdate(): UpdateState

    /**
     * Installs a flexible update in state [UpdateState.Downloaded]. The app restarts. Does
     * nothing in any other state.
     */
    public fun completeUpdate()
}

/**
 * Returns an [AppUpdater] for this activity, using [policy] to suggest update types. Call it
 * before the activity is started, for example as a property initializer, because it registers
 * for an activity result.
 */
@JvmOverloads
public fun ComponentActivity.appUpdater(policy: UpdatePolicy = UpdatePolicy()): AppUpdater {
    lateinit var controller: UpdateController
    val launcher =
        registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
            lifecycleScope.launch { controller.onFlowResult(result.resultCode) }
        }
    // The activity has no context yet when this runs as a property initializer, so the Play
    // manager and the store are created on first use, at onStart at the earliest
    val source = PlayUpdateSource({ AppUpdateManagerFactory.create(applicationContext) }, launcher)
    controller =
        UpdateController(source, policy, { PreferenceStore(applicationContext, STORE_NAME) })
    lifecycle.addObserver(UpdateLifecycleObserver(controller, lifecycleScope))
    return controller
}

/** The library's own preferences file, for the postponed update. */
private const val STORE_NAME = "com.ae.apps.lib.appupdate"
