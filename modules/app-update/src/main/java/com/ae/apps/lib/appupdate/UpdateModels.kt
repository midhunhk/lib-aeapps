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
package com.ae.apps.lib.appupdate

/** How Google Play installs an update. */
public enum class UpdateType {
    /** Downloads in the background while the app stays usable; install with `completeUpdate()`. */
    FLEXIBLE,

    /** A full-screen Play flow that downloads and installs before the app can be used again. */
    IMMEDIATE
}

/** Why an update check or update failed. */
public enum class UpdateError {
    /** The app was not installed from Google Play, as with debug builds and sideloaded apps. */
    NOT_FROM_PLAY,

    /** Google Play is missing, disabled or too old on this device. */
    PLAY_UNAVAILABLE,

    /**
     * Google Play does not allow the install now, for example for lack of storage. Play also
     * reports this on some devices and emulators for apps it did not install.
     */
    NOT_ALLOWED,

    /** Any other failure, including a failed download. */
    ERROR
}

/** Where the app's update stands, as [AppUpdater.state] reports it. */
public sealed interface UpdateState {
    /** No check has been made yet. */
    public data object NotChecked : UpdateState

    /** Google Play is being asked. */
    public data object Checking : UpdateState

    /** The installed version is the newest. */
    public data object UpToDate : UpdateState

    /**
     * A newer version is available.
     *
     * @property versionCode the new version's `versionCode`
     * @property stalenessDays days since Play learned of the update, when it knows
     * @property priority the priority set when the release was published, 0 (default) to 5
     * @property allowedTypes the update types Play allows for this update
     * @property recommended the type the [UpdatePolicy] suggests now, or `null` when the user
     * postponed this version recently or no allowed type fits the policy
     */
    public data class Available(
        val versionCode: Int,
        val stalenessDays: Int?,
        val priority: Int,
        val allowedTypes: Set<UpdateType>,
        val recommended: UpdateType?
    ) : UpdateState

    /** A flexible update is downloading. [totalBytes] is 0 until Play knows the size. */
    public data class Downloading(val bytesDownloaded: Long, val totalBytes: Long) : UpdateState {
        /** The share downloaded, from 0 to 1, or 0 while the size is unknown. */
        val progress: Float get() = if (totalBytes >
            0
        ) {
            bytesDownloaded.toFloat() / totalBytes
        } else {
            0f
        }
    }

    /**
     * A flexible update is downloaded and waits to be installed. Tell the user, for example in a
     * snackbar, and call [AppUpdater.completeUpdate] when they agree; installing restarts the app.
     */
    public data object Downloaded : UpdateState

    /** The update is being installed. */
    public data object Installing : UpdateState

    /** The check or the update failed. */
    public data class Failed(val error: UpdateError) : UpdateState
}
