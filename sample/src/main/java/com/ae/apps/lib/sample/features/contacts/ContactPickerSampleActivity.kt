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

package com.ae.apps.lib.sample.features.contacts

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.ae.apps.lib.api.contacts.ContactsRepository
import com.ae.apps.lib.multicontact.PickContacts
import com.ae.apps.lib.multicontact.PickContactsRequest
import com.ae.apps.lib.sample.R
import com.ae.apps.lib.sample.common.ContactsAccess
import com.ae.apps.lib.sample.common.setUpDemoScreen
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.materialswitch.MaterialSwitch
import kotlinx.coroutines.launch

/**
 * The contact picker from `contacts-picker`, launched with the `PickContacts` Activity Result
 * contract. Picking again starts with the previous selection; the selection survives rotation.
 */
class ContactPickerSampleActivity : AppCompatActivity() {

    private val contacts by lazy { ContactsRepository(this) }
    private val access = ContactsAccess(this) { showSelection() }
    private var selectedIds: List<String> = emptyList()

    // Created before onCreate, as Activity Result launchers must be
    private val pickContacts =
        registerForActivityResult(PickContacts()) { ids ->
            // Empty when the user went back without confirming
            if (ids.isNotEmpty()) {
                selectedIds = ids
                showSelection()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setUpDemoScreen(R.layout.activity_contact_picker_sample)
        access.bind(findViewById(R.id.picker_demo))
        selectedIds = savedInstanceState?.getStringArrayList(KEY_SELECTED).orEmpty()

        val phoneNumbersOnly = findViewById<MaterialSwitch>(R.id.phone_numbers_only)
        phoneNumbersOnly.isChecked = true
        findViewById<TextView>(R.id.pick_contacts).setOnClickListener {
            pickContacts.launch(
                PickContactsRequest(
                    preselectedContactIds = selectedIds,
                    withPhoneNumbersOnly = phoneNumbersOnly.isChecked
                )
            )
        }
    }

    override fun onStart() {
        super.onStart()
        access.refresh()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putStringArrayList(KEY_SELECTED, ArrayList(selectedIds))
    }

    /** The picker returns ids; the names come from `ContactsRepository`. */
    private fun showSelection() {
        val count = findViewById<TextView>(R.id.selected_count)
        count.text =
            if (selectedIds.isEmpty()) {
                getString(R.string.picker_none_selected)
            } else {
                resources.getQuantityString(R.plurals.picker_selected, selectedIds.size, selectedIds.size)
            }
        val chips = findViewById<ChipGroup>(R.id.selected_contacts)
        lifecycleScope.launch {
            val names = selectedIds.mapNotNull { contacts.getContact(it)?.name }
            chips.removeAllViews()
            names.forEach { name -> chips.addView(Chip(this@ContactPickerSampleActivity).apply { text = name }) }
        }
    }

    private companion object {
        const val KEY_SELECTED = "selected_contact_ids"
    }
}
