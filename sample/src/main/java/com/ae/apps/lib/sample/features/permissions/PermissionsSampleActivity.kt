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

package com.ae.apps.lib.sample.features.permissions

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import com.ae.apps.lib.permissions.PermissionRequester
import com.ae.apps.lib.permissions.PermissionResult
import com.ae.apps.lib.permissions.openAppSettings
import com.ae.apps.lib.permissions.permissionRequester
import com.ae.apps.lib.sample.R
import com.ae.apps.lib.sample.common.setUpDemoScreen
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/**
 * `PermissionRequester` from the `permissions` module, for two permissions: the result of each
 * request, the rationale before asking again, and the system settings once the user has said
 * "Don't allow" for good. No base class is needed.
 */
class PermissionsSampleActivity : AppCompatActivity() {

    // Created before onCreate, as they register for activity results
    private val contacts = PermissionDemo(R.string.permissions_contacts_rationale)
    private val contactsRequester = permissionRequester(Manifest.permission.READ_CONTACTS, callback = contacts::onResult)

    private val notifications = PermissionDemo(R.string.permissions_notifications_rationale)
    private val notificationsRequester: PermissionRequester? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionRequester(Manifest.permission.POST_NOTIFICATIONS, callback = notifications::onResult)
        } else {
            null
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setUpDemoScreen(R.layout.activity_permissions_sample)
        contacts.bind(contactsRequester, findViewById(R.id.contacts_status), findViewById(R.id.contacts_request))

        val notificationsStatus = findViewById<TextView>(R.id.notifications_status)
        val notificationsButton = findViewById<Button>(R.id.notifications_request)
        if (notificationsRequester != null) {
            notifications.bind(notificationsRequester, notificationsStatus, notificationsButton)
        } else {
            // Before Android 13 apps may post notifications without asking
            notificationsStatus.setText(R.string.permissions_notifications_not_needed)
            notificationsButton.isEnabled = false
        }
    }

    override fun onStart() {
        super.onStart()
        // Also picks up changes made in the system settings while the app was away
        contacts.refresh()
        if (notificationsRequester != null) notifications.refresh()
    }

    /** One permission's card: its status and a button that asks, explains or opens the settings. */
    private inner class PermissionDemo(
        @param:StringRes private val rationale: Int
    ) {
        private lateinit var requester: PermissionRequester
        private lateinit var status: TextView
        private lateinit var button: Button
        private var openSettings = false

        fun bind(
            requester: PermissionRequester,
            status: TextView,
            button: Button
        ) {
            this.requester = requester
            this.status = status
            this.button = button
            button.setOnClickListener {
                if (openSettings) {
                    openAppSettings()
                } else {
                    requester.request(onRationale = { proceed ->
                        MaterialAlertDialogBuilder(this@PermissionsSampleActivity)
                            .setMessage(rationale)
                            .setPositiveButton(R.string.permission_continue) { _, _ -> proceed.run() }
                            .setNegativeButton(android.R.string.cancel) { _, _ -> show(R.string.permissions_status_not_now) }
                            .show()
                    })
                }
            }
        }

        fun onResult(result: PermissionResult) {
            when (result) {
                PermissionResult.Granted -> show(R.string.permissions_status_granted, granted = true)
                is PermissionResult.Denied -> {
                    // After "Don't allow" twice, Android no longer shows the dialog
                    openSettings = !result.canAskAgain
                    show(if (openSettings) R.string.permissions_status_denied_for_good else R.string.permissions_status_denied)
                }
            }
        }

        fun refresh() {
            if (requester.isGranted()) {
                show(R.string.permissions_status_granted, granted = true)
            } else if (!openSettings) {
                show(R.string.permissions_status_not_granted)
            }
        }

        private fun show(
            @StringRes message: Int,
            granted: Boolean = false
        ) {
            if (granted) openSettings = false
            status.setText(message)
            button.isEnabled = !granted
            button.setText(if (openSettings) R.string.permission_open_settings else R.string.permission_allow)
        }
    }
}
