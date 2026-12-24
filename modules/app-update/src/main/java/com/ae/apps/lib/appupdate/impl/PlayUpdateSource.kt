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

import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.ae.apps.lib.appupdate.UpdateError
import com.ae.apps.lib.appupdate.UpdateType
import com.google.android.gms.tasks.Task
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallException
import com.google.android.play.core.install.InstallState
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallErrorCode
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine

/** [UpdateSource] on Google Play's [AppUpdateManager]. */
internal class PlayUpdateSource(
    createManager: () -> AppUpdateManager,
    private val launcher: ActivityResultLauncher<IntentSenderRequest>
) : UpdateSource {
    private val manager by lazy(createManager)

    /** The info from the last check; Play lets each one start a single flow. */
    private var info: AppUpdateInfo? = null
    private var listener: InstallStateUpdatedListener? = null

    override suspend fun check(): UpdateSnapshot {
        val latest =
            try {
                manager.appUpdateInfo.await()
            } catch (e: InstallException) {
                throw UpdateCheckFailed(errorFor(e.errorCode), e)
            } catch (e: CancellationException) {
                throw e
            } catch (e: RuntimeException) {
                throw UpdateCheckFailed(UpdateError.ERROR, e)
            }
        info = latest
        return latest.toSnapshot()
    }

    override fun startFlow(type: UpdateType): Boolean {
        val latest = info ?: return false
        info = null
        return manager.startUpdateFlowForResult(
            latest,
            launcher,
            AppUpdateOptions.defaultOptions(type.playType)
        )
    }

    override fun completeUpdate() {
        manager.completeUpdate()
    }

    override fun setInstallListener(listener: ((InstallProgress) -> Unit)?) {
        this.listener?.let(manager::unregisterListener)
        this.listener =
            listener?.let { onProgress ->
                InstallStateUpdatedListener { state -> state.toProgress()?.let(onProgress) }
                    .also(manager::registerListener)
            }
    }
}

private val UpdateType.playType: Int
    get() =
        when (this) {
            UpdateType.FLEXIBLE -> AppUpdateType.FLEXIBLE
            UpdateType.IMMEDIATE -> AppUpdateType.IMMEDIATE
        }

private fun AppUpdateInfo.toSnapshot(): UpdateSnapshot = UpdateSnapshot(
    updateAvailable = updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE,
    immediateInProgress =
        updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS &&
            installStatus() != InstallStatus.DOWNLOADED,
    versionCode = availableVersionCode(),
    stalenessDays = clientVersionStalenessDays(),
    priority = updatePriority(),
    allowedTypes = UpdateType.entries.filterTo(mutableSetOf()) {
        isUpdateTypeAllowed(it.playType)
    },
    install = progressFor(
        installStatus(),
        bytesDownloaded(),
        totalBytesToDownload(),
        InstallErrorCode.NO_ERROR
    )
)

private fun InstallState.toProgress(): InstallProgress? =
    progressFor(installStatus(), bytesDownloaded(), totalBytesToDownload(), installErrorCode())

private fun progressFor(
    status: Int,
    bytesDownloaded: Long,
    totalBytes: Long,
    errorCode: Int
): InstallProgress? = when (status) {
    InstallStatus.PENDING -> InstallProgress.Pending
    InstallStatus.DOWNLOADING -> InstallProgress.Downloading(bytesDownloaded, totalBytes)
    InstallStatus.DOWNLOADED -> InstallProgress.Downloaded
    InstallStatus.INSTALLING -> InstallProgress.Installing
    InstallStatus.INSTALLED -> InstallProgress.Installed
    InstallStatus.CANCELED -> InstallProgress.Canceled
    InstallStatus.FAILED -> InstallProgress.Failed(errorFor(errorCode))
    else -> null
}

/** The [UpdateError] for one of Play's [InstallErrorCode]s. */
internal fun errorFor(errorCode: Int): UpdateError = when (errorCode) {
    InstallErrorCode.ERROR_APP_NOT_OWNED -> UpdateError.NOT_FROM_PLAY

    InstallErrorCode.ERROR_API_NOT_AVAILABLE,
    InstallErrorCode.ERROR_PLAY_STORE_NOT_FOUND
    -> UpdateError.PLAY_UNAVAILABLE

    InstallErrorCode.ERROR_INSTALL_NOT_ALLOWED,
    InstallErrorCode.ERROR_INSTALL_UNAVAILABLE
    -> UpdateError.NOT_ALLOWED

    else -> UpdateError.ERROR
}

private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { continuation.resume(it) }
    addOnFailureListener { continuation.resumeWithException(it) }
}
