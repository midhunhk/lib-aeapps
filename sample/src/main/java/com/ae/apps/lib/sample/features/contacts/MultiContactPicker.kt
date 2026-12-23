package com.ae.apps.lib.sample.features.contacts

import android.os.Bundle
import com.ae.apps.lib.api.contacts.ContactsRepository
import com.ae.apps.lib.common.models.ContactInfo
import com.ae.apps.lib.multicontact.MultiContactBaseActivity
import com.ae.apps.lib.sample.R
import kotlinx.coroutines.runBlocking

class MultiContactPicker : MultiContactBaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        customize()
    }

    override fun getLayoutResourceId(): Int = R.layout.content_multi_contact

    /**
     * The picker's base class asks for the list synchronously, so this blocks while the
     * contacts are read. The picker contract in #64 replaces this with a suspend-friendly API.
     * Assumes the calling screen already holds the contacts permission.
     */
    override fun contactsList(): List<ContactInfo> = runBlocking {
        ContactsRepository(this@MultiContactPicker).getContacts(withPhoneNumbersOnly = true)
    }.sortedWith(compareBy(nullsFirst(String.CASE_INSENSITIVE_ORDER)) { it.name })

    private fun customize() {
        searchView.setBackgroundColor(getColor(com.ae.apps.lib.ui.R.color.color_slate_blue_dark))
        continueButton.backgroundTintList = getColorStateList(R.color.multi_contact_continue_button_tint)
    }
}
