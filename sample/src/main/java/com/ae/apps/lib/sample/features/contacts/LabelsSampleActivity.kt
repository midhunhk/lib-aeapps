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
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ae.apps.lib.api.contacts.ContactsRepository
import com.ae.apps.lib.common.models.ContactLabel
import com.ae.apps.lib.custom.views.EmptyRecyclerView
import com.ae.apps.lib.sample.R
import com.ae.apps.lib.sample.common.ContactsAccess
import com.ae.apps.lib.sample.common.setUpDemoScreen
import com.ae.apps.lib.sample.common.showMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Google Contacts labels with `ContactsRepository`: the list follows the address book, and tapping
 * a label picks a random contact in it. The list is an `EmptyRecyclerView` from the `ui` module.
 */
class LabelsSampleActivity : AppCompatActivity() {

    private val contacts by lazy { ContactsRepository(this) }
    private val access = ContactsAccess(this, ::onGranted)
    private val adapter = LabelsAdapter(::pickFromLabel)
    private var observeJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setUpDemoScreen(R.layout.activity_labels_sample)
        access.bind(findViewById(R.id.labels_demo))

        findViewById<EmptyRecyclerView>(R.id.labels_list).apply {
            layoutManager = LinearLayoutManager(this@LabelsSampleActivity)
            adapter = this@LabelsSampleActivity.adapter
            setEmptyView(findViewById(R.id.labels_empty))
        }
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
        if (observeJob != null) return
        // Emits again when labels or their members change
        observeJob = lifecycleScope.launch { contacts.observeLabels().collect(adapter::submitList) }
    }

    private fun pickFromLabel(label: ContactLabel) {
        lifecycleScope.launch {
            val contact = contacts.getRandomContact(labelId = label.id)
            if (contact == null) {
                showMessage(getString(R.string.labels_no_contact, label.title))
            } else {
                showMessage(getString(R.string.labels_random_contact, label.title, contact.name))
            }
        }
    }
}

private class LabelsAdapter(
    private val onClick: (ContactLabel) -> Unit
) : ListAdapter<ContactLabel, RecyclerView.ViewHolder>(LabelDiff) {

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): RecyclerView.ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.row_label, parent, false)
        return object : RecyclerView.ViewHolder(view) {}
    }

    override fun onBindViewHolder(
        holder: RecyclerView.ViewHolder,
        position: Int
    ) {
        val label = getItem(position)
        val view = holder.itemView
        val resources = view.resources
        val members = resources.getQuantityString(R.plurals.contacts_found, label.memberCount, label.memberCount)
        view.findViewById<TextView>(R.id.label_title).text = label.title
        // The same title in two accounts is two labels; the account tells them apart
        view.findViewById<TextView>(R.id.label_details).text =
            label.accountName?.let { resources.getString(R.string.labels_details, members, it) } ?: members
        view.setOnClickListener { onClick(label) }
    }

    private object LabelDiff : DiffUtil.ItemCallback<ContactLabel>() {
        override fun areItemsTheSame(
            oldItem: ContactLabel,
            newItem: ContactLabel
        ) = oldItem.id == newItem.id

        override fun areContentsTheSame(
            oldItem: ContactLabel,
            newItem: ContactLabel
        ) = oldItem == newItem
    }
}
