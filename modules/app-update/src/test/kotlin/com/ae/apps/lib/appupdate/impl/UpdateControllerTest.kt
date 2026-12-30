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
import com.ae.apps.lib.appupdate.UpdateError
import com.ae.apps.lib.appupdate.UpdatePolicy
import com.ae.apps.lib.appupdate.UpdateState
import com.ae.apps.lib.appupdate.UpdateType
import com.ae.apps.lib.appupdate.UpdateType.FLEXIBLE
import com.ae.apps.lib.appupdate.UpdateType.IMMEDIATE
import com.ae.apps.lib.testing.FakePreferenceStore
import com.google.android.play.core.install.model.InstallErrorCode
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class UpdateControllerTest {
    private class FakeSource : UpdateSource {
        var snapshot = UpdateSnapshot(updateAvailable = false)
        var failure: UpdateError? = null
        val started = mutableListOf<UpdateType>()
        var completed = false
        var listener: ((InstallProgress) -> Unit)? = null

        override suspend fun check(): UpdateSnapshot {
            failure?.let { throw UpdateCheckFailed(it) }
            return snapshot
        }

        override fun startFlow(type: UpdateType): Boolean {
            started += type
            return true
        }

        override fun completeUpdate() {
            completed = true
        }

        override fun setInstallListener(listener: ((InstallProgress) -> Unit)?) {
            this.listener = listener
        }
    }

    private val day = TimeUnit.DAYS.toMillis(1)
    private val source = FakeSource()
    private val store = FakePreferenceStore()
    private var clock = 100 * day
    private val controller =
        UpdateController(source, UpdatePolicy(remindAfterDays = 3), { store }) { clock }

    private val update =
        UpdateSnapshot(
            updateAvailable = true,
            versionCode = 42,
            stalenessDays = 2,
            priority = 0,
            allowedTypes = setOf(FLEXIBLE, IMMEDIATE)
        )

    @Test
    fun `reports up to date, available and failed checks`() = runTest {
        assertEquals(UpdateState.NotChecked, controller.state.value)
        assertEquals(UpdateState.UpToDate, controller.checkForUpdate())

        source.snapshot = update
        assertEquals(
            UpdateState.Available(42, 2, 0, setOf(FLEXIBLE, IMMEDIATE), recommended = FLEXIBLE),
            controller.checkForUpdate()
        )

        source.failure = UpdateError.NOT_FROM_PLAY
        assertEquals(UpdateState.Failed(UpdateError.NOT_FROM_PLAY), controller.checkForUpdate())
    }

    @Test
    fun `checkAndStartUpdate starts the recommended type`() = runTest {
        source.snapshot = update.copy(priority = 5)
        controller.checkAndStartUpdate()
        assertEquals(listOf(IMMEDIATE), source.started)
    }

    @Test
    fun `startUpdate needs an available update that allows the type`() = runTest {
        assertFalse(controller.startUpdate(FLEXIBLE))
        source.snapshot = update.copy(allowedTypes = setOf(FLEXIBLE))
        controller.checkForUpdate()
        assertFalse(controller.startUpdate(IMMEDIATE))
        assertTrue(controller.startUpdate(FLEXIBLE))
    }

    @Test
    fun `an accepted flexible update downloads, then waits to be installed`() = runTest {
        source.snapshot = update
        controller.checkAndStartUpdate()
        controller.onFlowResult(Activity.RESULT_OK)
        assertEquals(UpdateState.Downloading(0, 0), controller.state.value)

        controller.startListening()
        source.listener!!(InstallProgress.Downloading(50, 200))
        assertEquals(0.25f, (controller.state.value as UpdateState.Downloading).progress)
        controller.completeUpdate()
        assertFalse(source.completed)

        source.listener!!(InstallProgress.Downloaded)
        assertEquals(UpdateState.Downloaded, controller.state.value)
        controller.completeUpdate()
        assertTrue(source.completed)

        controller.stopListening()
        assertEquals(null, source.listener)
    }

    @Test
    fun `a postponed flexible update is suggested again after remindAfterDays`() = runTest {
        source.snapshot = update
        controller.checkAndStartUpdate()
        controller.onFlowResult(Activity.RESULT_CANCELED)
        assertEquals(null, (controller.state.value as UpdateState.Available).recommended)

        clock += 2 * day
        assertEquals(null, (controller.checkForUpdate() as UpdateState.Available).recommended)

        // A newer version is suggested at once
        source.snapshot = update.copy(versionCode = 43)
        assertEquals(
            FLEXIBLE,
            (controller.checkForUpdate() as UpdateState.Available).recommended
        )

        source.snapshot = update
        clock += day
        assertEquals(
            FLEXIBLE,
            (controller.checkForUpdate() as UpdateState.Available).recommended
        )
    }

    @Test
    fun `a turned down immediate update stays recommended and is not postponed`() = runTest {
        source.snapshot = update.copy(priority = 5)
        controller.checkAndStartUpdate()
        controller.onFlowResult(Activity.RESULT_CANCELED)
        assertEquals(IMMEDIATE, (controller.state.value as UpdateState.Available).recommended)
        assertEquals(emptyMap<String, Any>(), store.values)
    }

    @Test
    fun `a failed flow is reported`() = runTest {
        source.snapshot = update
        controller.checkAndStartUpdate()
        controller.onFlowResult(1) // ActivityResult.RESULT_IN_APP_UPDATE_FAILED
        assertEquals(UpdateState.Failed(UpdateError.ERROR), controller.state.value)
    }

    @Test
    fun `on resume, a downloaded update is reported and an immediate one is brought back`() =
        runTest {
            source.snapshot = update.copy(install = InstallProgress.Downloaded)
            controller.onResume()
            // Nothing happens before the app's first check
            assertEquals(UpdateState.NotChecked, controller.state.value)

            controller.checkForUpdate()
            assertEquals(UpdateState.Downloaded, controller.state.value)

            source.snapshot = UpdateSnapshot(updateAvailable = false, immediateInProgress = true)
            controller.onResume()
            assertEquals(listOf(IMMEDIATE), source.started)
            assertEquals(UpdateState.Installing, controller.state.value)
        }

    @Test
    fun `Play error codes map to update errors`() {
        assertEquals(UpdateError.NOT_FROM_PLAY, errorFor(InstallErrorCode.ERROR_APP_NOT_OWNED))
        assertEquals(
            UpdateError.PLAY_UNAVAILABLE,
            errorFor(InstallErrorCode.ERROR_PLAY_STORE_NOT_FOUND)
        )
        assertEquals(UpdateError.NOT_ALLOWED, errorFor(InstallErrorCode.ERROR_INSTALL_NOT_ALLOWED))
        assertEquals(UpdateError.ERROR, errorFor(InstallErrorCode.ERROR_INTERNAL_ERROR))
    }
}
