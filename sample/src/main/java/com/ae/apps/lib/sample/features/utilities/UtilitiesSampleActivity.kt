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

package com.ae.apps.lib.sample.features.utilities

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.ae.apps.lib.common.utils.ContactActionResult
import com.ae.apps.lib.common.utils.OpenWebPageResult
import com.ae.apps.lib.common.utils.dialNumber
import com.ae.apps.lib.common.utils.formatTimestamp
import com.ae.apps.lib.common.utils.intents.emailIntent
import com.ae.apps.lib.common.utils.intents.shareTextIntent
import com.ae.apps.lib.common.utils.isFirstInstall
import com.ae.apps.lib.common.utils.isPackageInstalled
import com.ae.apps.lib.common.utils.normalizePhoneNumber
import com.ae.apps.lib.common.utils.openWebPage
import com.ae.apps.lib.common.utils.showInfoDialog
import com.ae.apps.lib.common.utils.textNumber
import com.ae.apps.lib.common.utils.truncate
import com.ae.apps.lib.sample.R
import com.ae.apps.lib.sample.common.setUpDemoScreen
import com.ae.apps.lib.sample.common.showMessage
import com.google.android.material.materialswitch.MaterialSwitch

/**
 * Helpers from the `utilities` module: web pages that open only `http` and `https` addresses,
 * dialling and texting, share and email intents, package checks, text formatting and dialogs.
 * Each helper reports what happened instead of throwing or failing silently.
 */
class UtilitiesSampleActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setUpDemoScreen(R.layout.activity_utilities_sample)
        setUpWebPages()
        setUpPhoneNumbers()
        setUpSharing()
        showInformation()
        findViewById<TextView>(R.id.show_dialog).setOnClickListener {
            showInfoDialog(R.string.utilities_dialog_title, R.string.utilities_dialog_message)
        }
    }

    private fun setUpWebPages() {
        val address = findViewById<EditText>(R.id.web_address)
        val customTab = findViewById<MaterialSwitch>(R.id.custom_tab)
        findViewById<TextView>(R.id.open_web_page).setOnClickListener {
            // Try "javascript:alert(1)" or "file:///sdcard": only web addresses are opened
            when (openWebPage(address.text.toString(), useCustomTabs = customTab.isChecked)) {
                OpenWebPageResult.OPENED -> Unit
                OpenWebPageResult.NOT_A_WEB_ADDRESS -> showMessage(R.string.utilities_web_not_web_address)
                OpenWebPageResult.NO_BROWSER -> showMessage(R.string.utilities_web_no_browser)
            }
        }
    }

    private fun setUpPhoneNumbers() {
        val number = findViewById<EditText>(R.id.phone_number)
        val normalized = findViewById<TextView>(R.id.normalized_number)
        fun showNormalized() {
            normalized.text = getString(R.string.utilities_phone_normalized, number.text.toString().normalizePhoneNumber())
        }
        showNormalized()
        number.doAfterTextChanged { showNormalized() }

        // dialNumber needs no permission: the user presses call in the dialler
        findViewById<TextView>(R.id.dial_number).setOnClickListener { report(dialNumber(number.text.toString())) }
        findViewById<TextView>(R.id.text_number).setOnClickListener { report(textNumber(number.text.toString())) }
    }

    private fun report(result: ContactActionResult) {
        when (result) {
            ContactActionResult.STARTED -> Unit
            ContactActionResult.INVALID -> showMessage(R.string.utilities_phone_invalid)
            ContactActionResult.NO_APP -> showMessage(R.string.utilities_no_app)
            ContactActionResult.NOT_PERMITTED -> showMessage(R.string.utilities_not_permitted)
        }
    }

    private fun setUpSharing() {
        findViewById<TextView>(R.id.share_text).setOnClickListener {
            start(
                shareTextIntent(
                    text = getString(R.string.utilities_share_message, getString(R.string.url_github_source)),
                    subject = getString(R.string.app_name),
                    title = getString(R.string.utilities_share_button)
                )
            )
        }
        findViewById<TextView>(R.id.send_email).setOnClickListener {
            // ACTION_SENDTO with mailto:, so only email apps offer to handle it
            start(
                emailIntent(
                    to = listOf(getString(R.string.utilities_email_address)),
                    subject = getString(R.string.utilities_email_subject),
                    body = getString(R.string.utilities_email_body)
                )
            )
        }
    }

    private fun start(intent: Intent) {
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            showMessage(R.string.utilities_no_app)
        }
    }

    private fun showInformation() {
        val yes = getString(R.string.utilities_yes)
        val no = getString(R.string.utilities_no)
        findViewById<TextView>(R.id.first_install).text =
            getString(R.string.utilities_first_install, if (isFirstInstall()) yes else no)
        // Needs the package in <queries> in the manifest from Android 11
        findViewById<TextView>(R.id.play_store_installed).text =
            getString(R.string.utilities_play_store_installed, if (isPackageInstalled(PLAY_STORE)) yes else no)
        findViewById<TextView>(R.id.formatted_time).text =
            getString(R.string.utilities_now, formatTimestamp(System.currentTimeMillis(), "d MMM yyyy, HH:mm"))
        findViewById<TextView>(R.id.truncated_text).text =
            getString(R.string.utilities_truncated, getString(R.string.app_description).truncate(32))
    }

    private companion object {
        const val PLAY_STORE = "com.android.vending"
    }
}
