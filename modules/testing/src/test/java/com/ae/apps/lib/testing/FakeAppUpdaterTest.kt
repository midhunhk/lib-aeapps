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
package com.ae.apps.lib.testing

import com.ae.apps.lib.appupdate.UpdateState
import com.ae.apps.lib.appupdate.UpdateType
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FakeAppUpdaterTest {

    private val updater = FakeAppUpdater()

    @Test
    fun `checkAndStartUpdate starts the recommended type`() = runTest {
        updater.checkResult = updater.available(recommended = UpdateType.IMMEDIATE)
        updater.checkAndStartUpdate()
        assertEquals(listOf(UpdateType.IMMEDIATE), updater.startedTypes)
    }

    @Test
    fun `completeUpdate installs only a downloaded update`() = runTest {
        assertEquals(UpdateState.UpToDate, updater.checkForUpdate())
        assertFalse(updater.startUpdate(UpdateType.FLEXIBLE))
        updater.completeUpdate()
        assertFalse(updater.completed)

        updater.deliver(UpdateState.Downloaded)
        updater.completeUpdate()
        assertTrue(updater.completed)
    }
}
