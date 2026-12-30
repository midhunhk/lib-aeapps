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
package com.ae.apps.lib.appupdate.impl

import android.app.Activity
import com.ae.apps.lib.appupdate.AppUpdater
import com.ae.apps.lib.appupdate.UpdateError
import com.ae.apps.lib.appupdate.UpdatePolicy
import com.ae.apps.lib.appupdate.UpdateState
import com.ae.apps.lib.appupdate.UpdateType
import com.ae.apps.lib.preferences.PreferenceKey
import com.ae.apps.lib.preferences.PreferenceStore
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The update logic: turns what Play reports into [UpdateState] and applies the [UpdatePolicy]. */
internal class UpdateController(
    private val source: UpdateSource,
    private val policy: UpdatePolicy,
    openStore: () -> PreferenceStore,
    private val now: () -> Long = System::currentTimeMillis
) : AppUpdater {
    private val store by lazy(openStore)
    private val mutableState = MutableStateFlow<UpdateState>(UpdateState.NotChecked)
    override val state: StateFlow<UpdateState> = mutableState.asStateFlow()

    /** The type of the flow started last, until its result arrives. */
    private var flowType: UpdateType? = null

    override suspend fun checkForUpdate(): UpdateState {
        mutableState.value = UpdateState.Checking
        return refresh()
    }

    /** Checks again without passing through [UpdateState.Checking]. */
    suspend fun refresh(): UpdateState {
        val result =
            try {
                stateFor(source.check())
            } catch (e: UpdateCheckFailed) {
                UpdateState.Failed(e.error)
            }
        mutableState.value = result
        return result
    }

    /** Called when the activity resumes, once the app has checked at least once. */
    suspend fun onResume() {
        when (mutableState.value) {
            UpdateState.NotChecked, UpdateState.Checking -> Unit
            else -> refresh()
        }
    }

    override fun startUpdate(type: UpdateType): Boolean {
        val available = mutableState.value as? UpdateState.Available ?: return false
        if (type !in available.allowedTypes || !source.startFlow(type)) return false
        flowType = type
        return true
    }

    override suspend fun checkAndStartUpdate(): UpdateState {
        val result = checkForUpdate()
        (result as? UpdateState.Available)?.recommended?.let { startUpdate(it) }
        return mutableState.value
    }

    override fun completeUpdate() {
        if (mutableState.value == UpdateState.Downloaded) source.completeUpdate()
    }

    /** The result of Play's update flow. */
    suspend fun onFlowResult(resultCode: Int) {
        val type = flowType ?: return
        flowType = null
        val available = mutableState.value as? UpdateState.Available
        when (resultCode) {
            Activity.RESULT_OK ->
                if (type == UpdateType.FLEXIBLE) mutableState.value = UpdateState.Downloading(0, 0)

            Activity.RESULT_CANCELED ->
                if (available != null) {
                    if (type == UpdateType.FLEXIBLE) postpone(available.versionCode)
                    mutableState.value = available.copy(recommended = recommend(available))
                }

            else -> mutableState.value = UpdateState.Failed(UpdateError.ERROR)
        }
    }

    fun startListening() {
        source.setInstallListener(::onInstallProgress)
    }

    fun stopListening() {
        source.setInstallListener(null)
    }

    private fun onInstallProgress(progress: InstallProgress) {
        mutableState.value =
            when (progress) {
                InstallProgress.Canceled, InstallProgress.Installed -> UpdateState.NotChecked
                else -> stateFor(progress)
            }
    }

    private suspend fun stateFor(snapshot: UpdateSnapshot): UpdateState {
        snapshot.install?.let { progress ->
            if (progress !is InstallProgress.Canceled && progress !is InstallProgress.Installed) {
                return stateFor(progress)
            }
        }
        if (snapshot.immediateInProgress) {
            // Play asks apps to bring back an immediate update the user left
            flowType = UpdateType.IMMEDIATE
            return if (source.startFlow(
                    UpdateType.IMMEDIATE
                )
            ) {
                UpdateState.Installing
            } else {
                UpdateState.UpToDate
            }
        }
        if (!snapshot.updateAvailable) return UpdateState.UpToDate
        val available =
            UpdateState.Available(
                versionCode = snapshot.versionCode,
                stalenessDays = snapshot.stalenessDays,
                priority = snapshot.priority,
                allowedTypes = snapshot.allowedTypes,
                recommended = null
            )
        return available.copy(recommended = recommend(available))
    }

    private fun stateFor(progress: InstallProgress): UpdateState = when (progress) {
        InstallProgress.Pending -> UpdateState.Downloading(0, 0)

        is InstallProgress.Downloading -> UpdateState.Downloading(
            progress.bytesDownloaded,
            progress.totalBytes
        )

        InstallProgress.Downloaded -> UpdateState.Downloaded

        InstallProgress.Installing -> UpdateState.Installing

        is InstallProgress.Failed -> UpdateState.Failed(progress.error)

        InstallProgress.Canceled, InstallProgress.Installed -> UpdateState.NotChecked
    }

    private suspend fun recommend(available: UpdateState.Available): UpdateType? = policy.recommend(
        priority = available.priority,
        stalenessDays = available.stalenessDays,
        allowedTypes = available.allowedTypes,
        daysSincePostponed = daysSincePostponed(available.versionCode)
    )

    private suspend fun daysSincePostponed(versionCode: Int): Long? {
        if (store.get(POSTPONED_VERSION) != versionCode) return null
        val elapsed = (now() - store.get(POSTPONED_AT)).coerceAtLeast(0)
        return TimeUnit.MILLISECONDS.toDays(elapsed)
    }

    private suspend fun postpone(versionCode: Int) {
        store.edit {
            this[POSTPONED_VERSION] = versionCode
            this[POSTPONED_AT] = now()
        }
    }

    private companion object {
        val POSTPONED_VERSION = PreferenceKey.intKey("postponed_version_code", defaultValue = -1)
        val POSTPONED_AT = PreferenceKey.longKey("postponed_at")
    }
}
