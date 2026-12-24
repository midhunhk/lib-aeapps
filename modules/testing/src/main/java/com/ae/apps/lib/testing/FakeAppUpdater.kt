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

import com.ae.apps.lib.appupdate.AppUpdater
import com.ae.apps.lib.appupdate.UpdateState
import com.ae.apps.lib.appupdate.UpdateType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * An [AppUpdater] for unit tests. A check returns [checkResult]; [deliver] sets the state the way
 * Play's progress reports would.
 *
 * ```
 * val updater = FakeAppUpdater()
 * updater.checkResult = updater.available(recommended = UpdateType.FLEXIBLE)
 * ```
 */
public class FakeAppUpdater : AppUpdater {
    private val mutableState = MutableStateFlow<UpdateState>(UpdateState.NotChecked)
    override val state: StateFlow<UpdateState> = mutableState

    /** What the next check finds; [UpdateState.UpToDate] by default. */
    public var checkResult: UpdateState = UpdateState.UpToDate

    private val started = mutableListOf<UpdateType>()

    /** The update types [startUpdate] started, in order. */
    public val startedTypes: List<UpdateType> get() = started.toList()

    /** True after [completeUpdate] installed a downloaded update. */
    public var completed: Boolean = false
        private set

    override suspend fun checkForUpdate(): UpdateState = checkResult.also {
        mutableState.value = it
    }

    override fun startUpdate(type: UpdateType): Boolean {
        val available = mutableState.value as? UpdateState.Available ?: return false
        if (type !in available.allowedTypes) return false
        started += type
        return true
    }

    override suspend fun checkAndStartUpdate(): UpdateState {
        val result = checkForUpdate()
        (result as? UpdateState.Available)?.recommended?.let { startUpdate(it) }
        return result
    }

    override fun completeUpdate() {
        if (mutableState.value == UpdateState.Downloaded) completed = true
    }

    /** Sets [state], for example to [UpdateState.Downloaded]. */
    public fun deliver(state: UpdateState) {
        mutableState.value = state
    }

    /** An available update with both types allowed. */
    @JvmOverloads
    public fun available(
        versionCode: Int = 2,
        recommended: UpdateType? = UpdateType.FLEXIBLE,
        priority: Int = 0
    ): UpdateState.Available = UpdateState.Available(
        versionCode = versionCode,
        stalenessDays = 0,
        priority = priority,
        allowedTypes = setOf(UpdateType.FLEXIBLE, UpdateType.IMMEDIATE),
        recommended = recommended
    )
}
