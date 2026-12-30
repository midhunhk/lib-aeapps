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
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.ae.apps.lib.api.contacts.ContactsRepository
import com.ae.apps.lib.common.models.ContactInfo
import com.ae.apps.lib.common.utils.ContactActionResult
import com.ae.apps.lib.common.utils.showContact
import com.ae.apps.lib.sample.R
import com.ae.apps.lib.sample.common.ContactsAccess
import com.ae.apps.lib.sample.common.setUpDemoScreen
import com.ae.apps.lib.sample.common.showMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * `ContactsRepository` from the `contacts` module: a random contact with its photo and number, a
 * count that follows the address book, and finding a contact again by its lookup key.
 *
 * The photo is shown in `RoundedImageView` from the `ui` module.
 */
class ContactsSampleActivity : AppCompatActivity() {

    // One repository can be shared; an app would keep it in its Application or DI graph
    private val contacts by lazy { ContactsRepository(this) }
    private val access = ContactsAccess(this, ::onGranted)
    private var observeJob: Job? = null

    /** The contact on screen, kept to find it again by lookup key. */
    private var shown: ContactInfo? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setUpDemoScreen(R.layout.activity_contacts_sample)
        access.bind(findViewById(R.id.contacts_demo))

        findViewById<TextView>(R.id.show_another).setOnClickListener { showRandomContact() }
        findViewById<TextView>(R.id.open_contact).setOnClickListener { openShownContact() }
        findViewById<TextView>(R.id.find_again).setOnClickListener { findAgain() }
    }

    override fun onStart() {
        super.onStart()
        access.refresh()
    }

    override fun onStop() {
        observeJob?.cancel()
        observeJob = null
        super.onStop()
    }

    private fun onGranted() {
        // The count follows the address book while the screen is started: add or delete a contact
        // in the Contacts app and come back
        if (observeJob == null) {
            val count = findViewById<TextView>(R.id.contact_count)
            observeJob =
                lifecycleScope.launch {
                    contacts.observeContacts().collect {
                        count.text = resources.getQuantityString(R.plurals.contacts_found, it.size, it.size)
                    }
                }
        }
        if (shown == null) showRandomContact()
    }

    private fun showRandomContact() {
        lifecycleScope.launch {
            // Picks from contacts with a phone number, and loads the numbers and labels
            val contact = contacts.getRandomContact()
            if (contact == null) {
                showMessage(R.string.contacts_none)
            } else {
                display(contact)
            }
        }
    }

    private fun display(contact: ContactInfo) {
        shown = contact
        findViewById<TextView>(R.id.contact_name).text = contact.name
        findViewById<TextView>(R.id.contact_number).text = contact.phoneNumbers?.firstOrNull()?.number
        val photo = findViewById<ImageView>(R.id.contact_photo)
        // The contact has a link to its photo; show a placeholder when it has none
        val photoUri = contact.photoUri
        if (photoUri != null) {
            photo.setImageURI(photoUri)
        } else {
            photo.setImageResource(com.ae.apps.lib.ui.R.drawable.profile_icon_3)
        }
        findViewById<TextView>(R.id.lookup_result).text = getString(R.string.contacts_lookup_saved, contact.name)
    }

    /** `showContact` from `utilities` opens the contact in the address book app. */
    private fun openShownContact() {
        val id = shown?.id?.toLongOrNull() ?: return
        if (showContact(id) == ContactActionResult.NO_APP) showMessage(R.string.utilities_no_app)
    }

    /**
     * A saved contact id can point at someone else after the provider merges or splits contacts;
     * the lookup key finds the same person, and reports the new id if it changed.
     */
    private fun findAgain() {
        val saved = shown ?: return
        val lookupKey = saved.lookupKey ?: return
        lifecycleScope.launch {
            val found = contacts.getContactByLookupKey(lookupKey, contactIdHint = saved.id)
            val result = findViewById<TextView>(R.id.lookup_result)
            result.text =
                when {
                    found == null -> getString(R.string.contacts_lookup_deleted)
                    found.id != saved.id -> getString(R.string.contacts_lookup_moved, found.name, found.id)
                    else -> getString(R.string.contacts_lookup_same, found.name)
                }
        }
    }
}
