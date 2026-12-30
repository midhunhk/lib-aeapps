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
package com.ae.apps.lib.permissions

/** The outcome of a permission request. */
public sealed interface PermissionResult {
    /** Every requested permission is granted. */
    public data object Granted : PermissionResult

    /**
     * At least one permission was not granted.
     *
     * @property denied the permissions that are not granted
     * @property permanentlyDenied the denied permissions that Android will not ask for again
     *   ("Don't ask again", or denied twice). The user can only grant them in the app's settings;
     *   see [openAppSettings].
     */
    public data class Denied(val denied: List<String>, val permanentlyDenied: List<String>) :
        PermissionResult {
        /** Whether asking again can show the system dialog for every denied permission. */
        val canAskAgain: Boolean get() = permanentlyDenied.isEmpty()
    }
}

/** Receives the result of [PermissionRequester.request]. */
public fun interface PermissionCallback {
    public fun onResult(result: PermissionResult)
}

/**
 * Asks the user for a set of runtime permissions, through the Activity Result API.
 *
 * Create one with [permissionRequester] on a `ComponentActivity` or `Fragment`, as a property or
 * in `onCreate`: like every Activity Result launcher it must be created before the screen is
 * started. No base class is needed.
 *
 * ```
 * private val contactsPermission = permissionRequester(Manifest.permission.READ_CONTACTS) { result ->
 *     when (result) {
 *         PermissionResult.Granted -> showContacts()
 *         is PermissionResult.Denied -> showPermissionNeeded(canAskAgain = result.canAskAgain)
 *     }
 * }
 *
 * override fun onStart() {
 *     super.onStart()
 *     contactsPermission.request()
 * }
 * ```
 */
public class PermissionRequester internal constructor(
    permissions: Array<out String>,
    private val isPermissionGranted: (String) -> Boolean,
    private val shouldShowRationale: (String) -> Boolean,
    private val launch: (Array<String>) -> Unit,
    private val callback: PermissionCallback
) {
    /** The permissions this requester asks for. */
    public val permissions: List<String> = permissions.toList().also {
        require(it.isNotEmpty()) { "At least one permission is needed" }
    }

    /** Whether every permission is granted. Does not ask the user. */
    public fun isGranted(): Boolean = permissions.all(isPermissionGranted)

    /**
     * Whether Android suggests explaining why the app needs a permission that is not granted,
     * because the user denied it before but can still be asked.
     */
    public fun shouldShowRationale(): Boolean = permissions.any {
        !isPermissionGranted(it) &&
            shouldShowRationale(it)
    }

    /**
     * Reports [PermissionResult.Granted] at once if every permission is granted; otherwise asks
     * the user for the missing ones and reports the result.
     *
     * @param onRationale called instead of asking when [shouldShowRationale] is true. Explain why
     *   the app needs the permission, then call the function it receives to ask, or do nothing to
     *   cancel. When null, the system dialog is shown straight away.
     */
    @JvmOverloads
    public fun request(onRationale: RationaleCallback? = null) {
        val missing = permissions.filterNot(isPermissionGranted)
        when {
            missing.isEmpty() -> callback.onResult(PermissionResult.Granted)

            onRationale != null && shouldShowRationale() -> onRationale.onRationale {
                launch(missing.toTypedArray())
            }

            else -> launch(missing.toTypedArray())
        }
    }

    /** Turns the launcher's answer into a [PermissionResult]. */
    internal fun onLauncherResult(grants: Map<String, Boolean>) {
        // Permissions granted before the request are not in the map
        val denied = permissions.filter {
            grants[it] == false ||
                (it !in grants && !isPermissionGranted(it))
        }
        if (denied.isEmpty()) {
            callback.onResult(PermissionResult.Granted)
            return
        }
        // Right after a denial, Android only suggests a rationale if it will ask again
        val permanentlyDenied = denied.filterNot(shouldShowRationale)
        callback.onResult(PermissionResult.Denied(denied, permanentlyDenied))
    }
}

/** Shows the user why a permission is needed; call [proceed] to go on and ask. */
public fun interface RationaleCallback {
    public fun onRationale(proceed: Runnable)
}
