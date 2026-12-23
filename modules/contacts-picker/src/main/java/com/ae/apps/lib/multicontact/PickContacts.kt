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
package com.ae.apps.lib.multicontact

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.activity.result.contract.ActivityResultContract

/**
 * What to show in the contact picker.
 *
 * @property preselectedContactIds contacts that start out selected, for example the members of a
 *   group being edited
 * @property withPhoneNumbersOnly when true (the default), lists only contacts with a phone number
 * @property title the screen title; the library's "Select Contacts" when null
 */
public data class PickContactsRequest
@JvmOverloads
constructor(
    val preselectedContactIds: List<String> = emptyList(),
    val withPhoneNumbersOnly: Boolean = true,
    val title: String? = null
)

/**
 * Lets the user pick several contacts from the address book and returns their ids
 * ([com.ae.apps.lib.common.models.ContactInfo.id]), in the order they were selected. The result
 * is empty when the user goes back without confirming.
 *
 * The caller must hold the `READ_CONTACTS` permission; without it the picker closes at once with
 * an empty result. The screen uses the `Theme.AeApps.ContactPicker` style, which an app can
 * redefine in its own resources to match its theme (it must have no action bar).
 *
 * ```
 * private val pickContacts = registerForActivityResult(PickContacts()) { ids ->
 *     if (ids.isNotEmpty()) saveGroup(ids)
 * }
 *
 * pickContacts.launch(PickContactsRequest(preselectedContactIds = group.memberIds))
 * ```
 */
public class PickContacts :
    ActivityResultContract<PickContactsRequest, @JvmSuppressWildcards List<String>>() {
    override fun createIntent(context: Context, input: PickContactsRequest): Intent =
        Intent(context, ContactPickerActivity::class.java)
            .putStringArrayListExtra(
                PickerExtras.PRESELECTED_IDS,
                ArrayList(input.preselectedContactIds)
            )
            .putExtra(PickerExtras.WITH_PHONE_NUMBERS_ONLY, input.withPhoneNumbersOnly)
            .putExtra(PickerExtras.TITLE, input.title)

    override fun parseResult(resultCode: Int, intent: Intent?): List<String> {
        if (resultCode != Activity.RESULT_OK) return emptyList()
        return intent?.getStringArrayListExtra(PickerExtras.SELECTED_IDS).orEmpty()
    }
}

/** Intent extras shared by [PickContacts] and [ContactPickerActivity]. */
internal object PickerExtras {
    const val PRESELECTED_IDS: String = "com.ae.apps.lib.multicontact.PRESELECTED_IDS"
    const val WITH_PHONE_NUMBERS_ONLY: String = "com.ae.apps.lib.multicontact.PHONES_ONLY"
    const val TITLE: String = "com.ae.apps.lib.multicontact.TITLE"
    const val SELECTED_IDS: String = "com.ae.apps.lib.multicontact.SELECTED_IDS"
}
