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

package com.ae.apps.lib.sample.common

import android.Manifest
import android.view.View
import android.widget.Button
import androidx.activity.ComponentActivity
import androidx.core.view.isVisible
import com.ae.apps.lib.permissions.PermissionResult
import com.ae.apps.lib.permissions.openAppSettings
import com.ae.apps.lib.permissions.permissionRequester
import com.ae.apps.lib.sample.R
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/**
 * `READ_CONTACTS` for the contacts demos, with `PermissionRequester` from the `permissions` module.
 * Shows the permission card (`@layout/contacts_permission_card`) until the permission is granted,
 * then shows the demo's content and calls [onGranted].
 *
 * Create it as a property of the activity, because it registers for an activity result, and call
 * [refresh] from `onStart`, which also picks up a permission granted in the system settings.
 */
internal class ContactsAccess(
    private val activity: ComponentActivity,
    private val onGranted: () -> Unit
) {
    private lateinit var card: View
    private lateinit var content: View
    private lateinit var button: Button

    /** Set when the user denied the permission for good; the button then opens the app's settings. */
    private var openSettings = false

    private val requester = activity.permissionRequester(Manifest.permission.READ_CONTACTS) { result ->
        when (result) {
            PermissionResult.Granted -> show(granted = true)
            is PermissionResult.Denied -> {
                openSettings = !result.canAskAgain
                show(granted = false)
            }
        }
    }

    val isGranted: Boolean get() = requester.isGranted()

    fun bind(content: View) {
        this.content = content
        card = activity.findViewById(R.id.permission_card)
        button = activity.findViewById(R.id.grant_permission)
        button.setOnClickListener {
            if (openSettings) {
                activity.openAppSettings()
            } else {
                requester.request(onRationale = { proceed ->
                    MaterialAlertDialogBuilder(activity)
                        .setMessage(R.string.contacts_permission_rationale)
                        .setPositiveButton(R.string.permission_continue) { _, _ -> proceed.run() }
                        .setNegativeButton(android.R.string.cancel, null)
                        .show()
                })
            }
        }
    }

    fun refresh() = show(requester.isGranted())

    private fun show(granted: Boolean) {
        if (granted) openSettings = false
        button.setText(if (openSettings) R.string.permission_open_settings else R.string.permission_allow)
        card.isVisible = !granted
        content.isVisible = granted
        if (granted) onGranted()
    }
}
