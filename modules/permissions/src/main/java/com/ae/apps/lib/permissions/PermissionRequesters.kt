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
@file:JvmName("PermissionRequesters")

package com.ae.apps.lib.permissions

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment

/**
 * Creates a [PermissionRequester] for this activity. Call it as a property initializer or in
 * `onCreate`, before the activity is started.
 *
 * From Java: `PermissionRequesters.permissionRequester(this, new String[]{...}, result -> {...})`.
 */
public fun ComponentActivity.permissionRequester(
    vararg permissions: String,
    callback: PermissionCallback
): PermissionRequester {
    lateinit var requester: PermissionRequester
    val launcher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        requester.onLauncherResult(it)
    }
    requester = PermissionRequester(
        permissions = permissions,
        isPermissionGranted = { isGranted(this, it) },
        shouldShowRationale = { ActivityCompat.shouldShowRequestPermissionRationale(this, it) },
        launch = { launcher.launch(it) },
        callback = callback
    )
    return requester
}

/**
 * Creates a [PermissionRequester] for this fragment. Call it as a property initializer or in
 * `onCreate`, before the fragment is started. [PermissionRequester.request] needs the fragment
 * to be attached.
 */
public fun Fragment.permissionRequester(
    vararg permissions: String,
    callback: PermissionCallback
): PermissionRequester {
    lateinit var requester: PermissionRequester
    val launcher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        requester.onLauncherResult(it)
    }
    requester = PermissionRequester(
        permissions = permissions,
        isPermissionGranted = { isGranted(requireContext(), it) },
        shouldShowRationale = { shouldShowRequestPermissionRationale(it) },
        launch = { launcher.launch(it) },
        callback = callback
    )
    return requester
}

/**
 * Opens this app's page in the system settings, where the user can grant a permission that was
 * permanently denied. Returns false if no settings screen could be opened.
 */
public fun Context.openAppSettings(): Boolean {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", packageName, null)
    )
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return try {
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}

private fun isGranted(context: Context, permission: String) =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
