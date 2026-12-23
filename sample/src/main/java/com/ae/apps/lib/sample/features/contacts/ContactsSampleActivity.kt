package com.ae.apps.lib.sample.features.contacts

import android.Manifest
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.ae.apps.lib.api.contacts.ContactsRepository
import com.ae.apps.lib.common.models.ContactInfo
import com.ae.apps.lib.permissions.PermissionsAwareComponent
import com.ae.apps.lib.permissions.RuntimePermissionChecker
import com.ae.apps.lib.sample.R
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Shows a random contact and the number of contacts, using [ContactsRepository]. The count
 * follows the address book: add or delete a contact in the Contacts app and come back.
 */
class ContactsSampleActivity :
    AppCompatActivity(),
    PermissionsAwareComponent {

    private lateinit var permissionChecker: RuntimePermissionChecker
    private lateinit var requestLayout: View
    private lateinit var contactsLayout: View

    private val contactsRepository by lazy { ContactsRepository(this) }
    private var observeJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_contacts_sample)

        requestLayout = findViewById(R.id.layout_need_permissions)
        contactsLayout = findViewById(R.id.text_permissions_granted)

        findViewById<View>(R.id.btn_request_permissions).setOnClickListener { requestForPermissions() }
        findViewById<View>(R.id.btn_refresh).setOnClickListener { showRandomContact() }

        permissionChecker = RuntimePermissionChecker.newInstance(this)
        permissionChecker.checkPermissions()
    }

    override fun requiredPermissions(): Array<String> = arrayOf(Manifest.permission.READ_CONTACTS)

    override fun requestForPermissions() {
        requestPermissions(requiredPermissions(), PERMISSION_CODE)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        if (requestCode == PERMISSION_CODE) {
            permissionChecker.handlePermissionsResult(permissions, grantResults)
        } else {
            super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        }
    }

    override fun onPermissionsRequired() {
        showPermissionsRequiredView()
    }

    override fun onPermissionsDenied() {
        showPermissionsRequiredView()
    }

    private fun showPermissionsRequiredView() {
        contactsLayout.visibility = View.GONE
        requestLayout.visibility = View.VISIBLE
    }

    override fun onPermissionsGranted() {
        contactsLayout.visibility = View.VISIBLE
        requestLayout.visibility = View.GONE

        observeContactCount()
        showRandomContact()
    }

    private fun observeContactCount() {
        if (observeJob != null) return
        val totalContacts = findViewById<TextView>(R.id.text_total_contacts)
        observeJob = lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                contactsRepository.observeContacts().collect { contacts ->
                    totalContacts.text = resources.getQuantityString(R.plurals.contacts_found, contacts.size, contacts.size)
                }
            }
        }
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

    private companion object {
        const val PERMISSION_CODE = 2000
    }
}
