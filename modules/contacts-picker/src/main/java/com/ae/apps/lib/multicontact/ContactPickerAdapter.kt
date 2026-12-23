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

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ae.apps.lib.common.models.ContactInfo
import com.ae.apps.lib.contacts_picker.R

/** Lists contacts with a checkbox each; the checked state lives in [selection]. */
internal class ContactPickerAdapter(private val selection: ContactSelection) :
    ListAdapter<ContactInfo, ContactPickerAdapter.ViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(
            parent.context
        ).inflate(R.layout.multi_contact_picker_item, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val contact = getItem(position)
        holder.checkBox.apply {
            // Clear the listener of the recycled view before setting the state
            setOnCheckedChangeListener(null)
            text = contact.name
            isChecked = selection.isSelected(contact.id)
            setOnCheckedChangeListener { _, checked -> selection.setSelected(contact.id, checked) }
        }
    }

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val checkBox: CheckBox = view.findViewById(R.id.multiContactPickerCheckBox)
    }

    private companion object {
        val DIFF = object : DiffUtil.ItemCallback<ContactInfo>() {
            override fun areItemsTheSame(oldItem: ContactInfo, newItem: ContactInfo) =
                oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: ContactInfo, newItem: ContactInfo) =
                oldItem == newItem
        }
    }
}
