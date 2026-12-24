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

import com.ae.apps.lib.appupdate.UpdateError
import com.ae.apps.lib.appupdate.UpdateType

/** What Google Play reports about updates, without Play's types, so the logic can be tested. */
internal data class UpdateSnapshot(
    val updateAvailable: Boolean,
    /** An immediate update the app started earlier is still waiting to finish. */
    val immediateInProgress: Boolean = false,
    val versionCode: Int = 0,
    val stalenessDays: Int? = null,
    val priority: Int = 0,
    val allowedTypes: Set<UpdateType> = emptySet(),
    /** A flexible update the app started earlier, or `null`. */
    val install: InstallProgress? = null
)

/** The progress of a flexible update. */
internal sealed interface InstallProgress {
    data object Pending : InstallProgress

    data class Downloading(val bytesDownloaded: Long, val totalBytes: Long) : InstallProgress

    data object Downloaded : InstallProgress

    data object Installing : InstallProgress

    data object Installed : InstallProgress

    data object Canceled : InstallProgress

    data class Failed(val error: UpdateError) : InstallProgress
}

/** Google Play's update API, reduced to what [UpdateController] needs. */
internal interface UpdateSource {
    /** Asks Play about updates. Throws [UpdateCheckFailed] when Play can't answer. */
    suspend fun check(): UpdateSnapshot

    /** Starts the flow for the update found by the last [check]; each check can start one flow. */
    fun startFlow(type: UpdateType): Boolean

    fun completeUpdate()

    /** Sets the listener for flexible update progress, or removes it with `null`. */
    fun setInstallListener(listener: ((InstallProgress) -> Unit)?)
}

internal class UpdateCheckFailed(val error: UpdateError, cause: Throwable? = null) :
    Exception("Update check failed: $error", cause)
