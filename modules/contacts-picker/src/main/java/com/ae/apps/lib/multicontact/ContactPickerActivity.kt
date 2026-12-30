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
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import com.ae.apps.lib.api.contacts.ContactsRepository
import com.ae.apps.lib.common.models.ContactInfo
import com.ae.apps.lib.contacts_picker.R
import com.ae.apps.lib.custom.views.EmptyRecyclerView
import com.ae.apps.lib.ui.applySystemBarInsets
import kotlinx.coroutines.launch

/**
 * The screen behind [PickContacts]. Started only through the contract; not exported.
 *
 * Selections are kept across configuration changes and process death in the saved instance
 * state. Back clears an active search first, then closes the picker without a result, through
 * the `OnBackPressedDispatcher` so that predictive back works.
 */
internal class ContactPickerActivity : AppCompatActivity() {

    private lateinit var selection: ContactSelection
    private lateinit var adapter: ContactPickerAdapter
    private lateinit var searchView: SearchView
    private var contacts: List<ContactInfo> = emptyList()

    private val clearSearchOnBack = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() {
            searchView.setQuery("", false)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.layout_multi_contact_picker)

        val initialIds = savedInstanceState?.getStringArrayList(STATE_SELECTED_IDS)
            ?: intent.getStringArrayListExtra(PickerExtras.PRESELECTED_IDS).orEmpty()
        selection = ContactSelection(initialIds)
        adapter = ContactPickerAdapter(selection)

        val toolbar = findViewById<Toolbar>(R.id.multiContactPickerToolbar)
        intent.getStringExtra(PickerExtras.TITLE)?.let { toolbar.title = it }
        toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }
        toolbar.applySystemBarInsets(top = true)
        findViewById<View>(R.id.contactPickerBottom).applySystemBarInsets(bottom = true)

        onBackPressedDispatcher.addCallback(this, clearSearchOnBack)
        searchView = findViewById(R.id.multiContactSearchView)
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?) = false

            override fun onQueryTextChange(newText: String?): Boolean {
                clearSearchOnBack.isEnabled = !newText.isNullOrEmpty()
                showContacts()
                return true
            }
        })

        findViewById<View>(R.id.btnContinueWithSelectedContacts).setOnClickListener {
            finishWithSelection()
        }

        loadContacts(intent.getBooleanExtra(PickerExtras.WITH_PHONE_NUMBERS_ONLY, true))
    }

    private fun loadContacts(withPhoneNumbersOnly: Boolean) {
        lifecycleScope.launch {
            contacts = try {
                ContactsRepository(
                    this@ContactPickerActivity
                ).getContacts(withPhoneNumbersOnly).sortedByName()
            } catch (_: SecurityException) {
                // The caller did not hold READ_CONTACTS: close with an empty result
                setResult(Activity.RESULT_CANCELED)
                finish()
                return@launch
            }
            val list = findViewById<EmptyRecyclerView>(R.id.list)
            list.adapter = adapter
            // Set only now, so "no contacts" is not shown while they load
            list.setEmptyView(findViewById(R.id.empty_view))
            showContacts()
        }
    }

    private fun showContacts() {
        adapter.submitList(contacts.matching(searchView.query?.toString()))
    }

    private fun finishWithSelection() {
        if (selection.isEmpty) {
            Toast.makeText(this, R.string.str_multi_contact_validation, Toast.LENGTH_SHORT).show()
            return
        }
        setResult(
            Activity.RESULT_OK,
            Intent().putStringArrayListExtra(
                PickerExtras.SELECTED_IDS,
                ArrayList(selection.selectedIds)
            )
        )
        finish()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putStringArrayList(STATE_SELECTED_IDS, ArrayList(selection.selectedIds))
    }

    private companion object {
        const val STATE_SELECTED_IDS = "selected_ids"
    }
}
