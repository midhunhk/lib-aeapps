package com.ae.apps.lib.sample.features.contacts

import android.Manifest
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.ae.apps.lib.api.contacts.ContactsRepository
import com.ae.apps.lib.common.models.ContactInfo
import com.ae.apps.lib.permissions.PermissionResult
import com.ae.apps.lib.permissions.openAppSettings
import com.ae.apps.lib.permissions.permissionRequester
import com.ae.apps.lib.sample.R
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Shows a random contact and the number of contacts, using [ContactsRepository]. The count
 * follows the address book: add or delete a contact in the Contacts app and come back.
 */
class ContactsSampleActivity : AppCompatActivity() {

    private lateinit var requestLayout: View
    private lateinit var contactsLayout: View
    private lateinit var requestButton: Button

    private val contactsRepository by lazy { ContactsRepository(this) }
    private var observeJob: Job? = null

    /** Set when the user denied the permission for good; the button then opens the app's settings. */
    private var openSettingsInstead = false

    // Created before onCreate, as Activity Result launchers must be
    private val contactsPermission = permissionRequester(Manifest.permission.READ_CONTACTS) { result ->
        when (result) {
            PermissionResult.Granted -> onPermissionGranted()
            is PermissionResult.Denied -> showPermissionRequired(openSettings = !result.canAskAgain)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_contacts_sample)

        requestLayout = findViewById(R.id.layout_need_permissions)
        contactsLayout = findViewById(R.id.text_permissions_granted)
        requestButton = findViewById(R.id.btn_request_permissions)

        requestButton.setOnClickListener {
            if (openSettingsInstead) {
                openAppSettings()
            } else {
                contactsPermission.request(onRationale = { proceed -> showRationale(proceed) })
            }
        }
        findViewById<View>(R.id.btn_refresh).setOnClickListener { showRandomContact() }
    }

    override fun onStart() {
        super.onStart()
        // Also picks up a permission granted in the system settings while the app was away
        if (contactsPermission.isGranted()) onPermissionGranted() else showPermissionRequired(openSettingsInstead)
    }

    private fun showRationale(proceed: Runnable) {
        AlertDialog.Builder(this)
            .setMessage(R.string.contacts_permission_rationale)
            .setPositiveButton(android.R.string.ok) { _, _ -> proceed.run() }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showPermissionRequired(openSettings: Boolean) {
        openSettingsInstead = openSettings
        requestButton.setText(if (openSettings) R.string.open_app_settings else R.string.str_btn_request_permissions)
        contactsLayout.visibility = View.GONE
        requestLayout.visibility = View.VISIBLE
    }

    private fun onPermissionGranted() {
        openSettingsInstead = false
        contactsLayout.visibility = View.VISIBLE
        requestLayout.visibility = View.GONE

        observeContactCount()
        showRandomContact()
    }

    /** Follows the address book while the screen is started; stopped in [onStop]. */
    private fun observeContactCount() {
        if (observeJob != null) return
        val totalContacts = findViewById<TextView>(R.id.text_total_contacts)
        observeJob = lifecycleScope.launch {
            contactsRepository.observeContacts().collect { contacts ->
                totalContacts.text = resources.getQuantityString(R.plurals.contacts_found, contacts.size, contacts.size)
            }
        }
    }

    override fun onStop() {
        observeJob?.cancel()
        observeJob = null
        super.onStop()
    }

    private fun showRandomContact() {
        lifecycleScope.launch {
            // Picks from contacts with a phone number and loads the numbers
            contactsRepository.getRandomContact()?.let(::displayContact)
        }
    }

    private fun displayContact(contact: ContactInfo) {
        findViewById<TextView>(R.id.text_contact_name).text = contact.name

        val profile = findViewById<ImageView>(R.id.img_contact_profile)
        // The contact holds a link to its photo; show a placeholder when it has none
        val photoUri = contact.photoUri
        if (photoUri != null) {
            profile.setImageURI(photoUri)
        } else {
            profile.setImageResource(com.ae.apps.lib.ui.R.drawable.profile_icon_3)
        }

        contact.phoneNumbers?.firstOrNull()?.let {
            findViewById<TextView>(R.id.text_phone_num1).text = it.number
        }
    }
}
