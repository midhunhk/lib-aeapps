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

package com.ae.apps.lib.sample.features.dev

import android.Manifest
import android.content.ContentProviderOperation
import android.os.Bundle
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Email
import android.provider.ContactsContract.CommonDataKinds.Note
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.StructuredName
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.ae.apps.lib.permissions.PermissionResult
import com.ae.apps.lib.permissions.permissionRequester
import com.ae.apps.lib.sample.BuildConfig
import com.ae.apps.lib.sample.Demos
import com.ae.apps.lib.sample.R
import com.ae.apps.lib.sample.common.setUpDemoScreen
import com.google.android.material.progressindicator.LinearProgressIndicator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.random.Random

/**
 * Developer tool that fills the address book with random contacts, so the contacts demos have
 * data to work with.
 *
 * It lives in the debug source set and is listed only when `BuildConfig.FEATURE_CONTACT_GENERATOR`
 * is on and the app runs on an emulator. Every contact it creates carries a marker note, so they
 * can be removed again without touching real contacts.
 */
class ContactGeneratorActivity : AppCompatActivity() {

    private val contactsPermission =
        permissionRequester(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS) { result ->
            showPermissionsCard(result !is PermissionResult.Granted)
        }

    private lateinit var permissionsCard: View
    private lateinit var generatorCard: View
    private lateinit var generateButton: Button
    private lateinit var removeButton: Button
    private lateinit var progress: LinearProgressIndicator
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Guard against the screen being started directly, for example with adb, where it should not run
        if (!BuildConfig.FEATURE_CONTACT_GENERATOR || !Demos.isEmulator()) {
            finish()
            return
        }
        setUpDemoScreen(R.layout.activity_contact_generator)

        permissionsCard = findViewById(R.id.layout_need_permissions)
        generatorCard = findViewById(R.id.layout_generator)
        generateButton = findViewById(R.id.btn_generate_contacts)
        removeButton = findViewById(R.id.btn_remove_contacts)
        progress = findViewById(R.id.progress_generate)
        status = findViewById(R.id.text_generator_status)

        generateButton.text = getString(R.string.str_btn_generate_contacts, CONTACTS_TO_CREATE)
        progress.max = CONTACTS_TO_CREATE

        findViewById<View>(R.id.btn_request_permissions).setOnClickListener { contactsPermission.request() }
        generateButton.setOnClickListener { generateContacts() }
        removeButton.setOnClickListener { removeGeneratedContacts() }

        showPermissionsCard(!contactsPermission.isGranted())
    }

    private fun showPermissionsCard(show: Boolean) {
        permissionsCard.isVisible = show
        generatorCard.isVisible = !show
    }

    private fun generateContacts() {
        setBusy(true)
        progress.progress = 0
        status.setText(R.string.str_generating_contacts)
        val startTime = System.currentTimeMillis()

        lifecycleScope.launch {
            var created = 0
            val failure =
                runCatching {
                    repeat(CONTACTS_TO_CREATE) {
                        withContext(Dispatchers.IO) {
                            contentResolver.applyBatch(ContactsContract.AUTHORITY, contactOperations())
                        }
                        created++
                        progress.progress = created
                    }
                }.exceptionOrNull()

            setBusy(false)
            status.text =
                if (failure == null) {
                    getString(R.string.str_generated_contacts, created, System.currentTimeMillis() - startTime)
                } else {
                    getString(R.string.str_generate_failed, created, failure.message)
                }
        }
    }

    /** Inserts one local (no account) contact with a name, a mobile number, an email address and the marker note. */
    private fun contactOperations(): ArrayList<ContentProviderOperation> {
        val firstName = FIRST_NAMES.random()
        val lastName = LAST_NAMES.random()
        // The 555 exchange is conventionally used for fictional numbers
        val phone = String.format(Locale.US, "+1 %03d 555 %04d", 200 + Random.nextInt(800), Random.nextInt(10000))
        val email =
            String.format(
                Locale.US,
                "%s.%s%d@%s",
                firstName.lowercase(Locale.US),
                lastName.lowercase(Locale.US),
                Random.nextInt(100),
                EMAIL_DOMAINS.random()
            )

        return arrayListOf(
            ContentProviderOperation
                .newInsert(ContactsContract.RawContacts.CONTENT_URI)
                .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                .build(),
            dataInsert(StructuredName.CONTENT_ITEM_TYPE)
                .withValue(StructuredName.GIVEN_NAME, firstName)
                .withValue(StructuredName.FAMILY_NAME, lastName)
                .build(),
            dataInsert(Phone.CONTENT_ITEM_TYPE)
                .withValue(Phone.NUMBER, phone)
                .withValue(Phone.TYPE, Phone.TYPE_MOBILE)
                .build(),
            dataInsert(Email.CONTENT_ITEM_TYPE)
                .withValue(Email.ADDRESS, email)
                .withValue(Email.TYPE, Email.TYPE_HOME)
                .build(),
            dataInsert(Note.CONTENT_ITEM_TYPE)
                .withValue(Note.NOTE, GENERATED_MARKER)
                .build()
        )
    }

    private fun dataInsert(mimeType: String): ContentProviderOperation.Builder =
        ContentProviderOperation
            .newInsert(ContactsContract.Data.CONTENT_URI)
            .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
            .withValue(ContactsContract.Data.MIMETYPE, mimeType)

    /** Deletes only the contacts that carry the marker note added by [generateContacts]. */
    private fun removeGeneratedContacts() {
        setBusy(true)
        status.setText(R.string.str_removing_contacts)

        lifecycleScope.launch {
            val result = runCatching { withContext(Dispatchers.IO) { deleteGeneratedContacts() } }
            setBusy(false)
            status.text =
                result.fold(
                    onSuccess = { getString(R.string.str_removed_contacts, it) },
                    onFailure = { getString(R.string.str_remove_failed, it.message) }
                )
        }
    }

    private fun deleteGeneratedContacts(): Int {
        val rawContactIds = mutableSetOf<Long>()
        contentResolver
            .query(
                ContactsContract.Data.CONTENT_URI,
                arrayOf(ContactsContract.Data.RAW_CONTACT_ID),
                "${ContactsContract.Data.MIMETYPE} = ? AND ${Note.NOTE} = ?",
                arrayOf(Note.CONTENT_ITEM_TYPE, GENERATED_MARKER),
                null
            )?.use { cursor ->
                while (cursor.moveToNext()) rawContactIds += cursor.getLong(0)
            }

        val operations =
            rawContactIds.mapTo(ArrayList()) { id ->
                ContentProviderOperation
                    .newDelete(ContactsContract.RawContacts.CONTENT_URI)
                    .withSelection("${ContactsContract.RawContacts._ID} = ?", arrayOf(id.toString()))
                    .build()
            }
        if (operations.isNotEmpty()) contentResolver.applyBatch(ContactsContract.AUTHORITY, operations)
        return rawContactIds.size
    }

    private fun setBusy(busy: Boolean) {
        generateButton.isEnabled = !busy
        removeButton.isEnabled = !busy
        progress.visibility = if (busy) View.VISIBLE else View.INVISIBLE
    }

    private companion object {
        const val CONTACTS_TO_CREATE = 100

        /** Stored in a note on each generated contact; used to find them for removal. */
        const val GENERATED_MARKER = "Generated by libAeApps sample"

        val FIRST_NAMES =
            listOf(
                "Aarav", "Aiden", "Amelia", "Ananya", "Ben", "Carlos", "Chloe", "Daisy", "Diana", "Diego",
                "Elena", "Ethan", "Fatima", "Grace", "Hana", "Isaac", "Isla", "James", "Jesse", "Kai",
                "Layla", "Leo", "Lucia", "Maya", "Martin", "Matt", "Mei", "Nina", "Noah", "Olivia",
                "Omar", "Priya", "Quinn", "Ravi", "Rosa", "Sam", "Sara", "Scott", "Tariq", "Uma",
                "Victor", "Wen", "Yara", "Zane"
            )

        val LAST_NAMES =
            listOf(
                "Adams", "Brown", "Burns", "Chen", "Costa", "Das", "Elliot", "Fernandez", "Forster", "Fox",
                "Garcia", "Gibson", "Haddad", "Ito", "Johnson", "Kim", "Kumar", "Lopez", "Martin", "Menon",
                "Nair", "Nguyen", "Okafor", "Patel", "Perry", "Rossi", "Sato", "Silva", "Smith", "Taylor",
                "Wang", "Whitehurst", "Williams", "Young"
            )

        val EMAIL_DOMAINS = listOf("example.com", "example.org", "example.net")
    }
}
