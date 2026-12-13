/*
 * Copyright (c) 2020 Midhun Harikumar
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

package com.ae.apps.lib.multicontact;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.Filter;
import android.widget.Filterable;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.ae.apps.lib.common.models.ContactInfo;
import com.ae.apps.lib.contacts_picker.R;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Adapter that displays contacts list with a checkbox
 */
class MultiContactRecyclerViewAdapter extends RecyclerView.Adapter<MultiContactRecyclerViewAdapter.ViewHolder>
        implements Filterable {

    private final Set<String> checkedStatus;
    private final MultiContactInteractionListener interactionListener;
    private final List<ContactInfo> contactInfoList;

    private List<ContactInfo> filteredContacts;

    MultiContactRecyclerViewAdapter(final List<ContactInfo> values, MultiContactInteractionListener listener) {
        filteredContacts = new ArrayList<>(values);
        contactInfoList = values;
        interactionListener = listener;
        checkedStatus = new HashSet<>();
    }

    void setSelectedContacts(final List<String> selectedContacts) {
        checkedStatus.addAll(selectedContacts);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.multi_contact_picker_item, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull final ViewHolder holder, int position) {
        holder.item = filteredContacts.get(position);
        holder.checkBox.setText(filteredContacts.get(position).getName());

        final String contactId = holder.item.getId();

        // Clear out the previous listener attached to this Recycled ViewHolder
        holder.checkBox.setOnCheckedChangeListener(null);

        // Set the checked status of this checkbox from our data list
        holder.checkBox.setChecked(checkedStatus.contains(contactId));

        holder.checkBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(@NonNull CompoundButton buttonView, boolean isChecked) {
                if (isChecked) {
                    checkedStatus.add(contactId);
                    interactionListener.onContactSelected(contactId);
                } else {
                    checkedStatus.remove(contactId);
                    interactionListener.onContactUnselected(contactId);
                }
            }
        });

    }

    @Override
    public int getItemCount() {
        return filteredContacts.size();
    }

    @Override
    public Filter getFilter() {
        return new Filter() {
            @Override
            protected FilterResults performFiltering(CharSequence charSequence) {
                // Runs on a worker thread: build a new list and hand it over, never touch adapter state here
                final List<ContactInfo> results;
                if (null == charSequence || charSequence.length() == 0) {
                    results = new ArrayList<>(contactInfoList);
                } else {
                    results = filterContactsByName(charSequence.toString().toLowerCase(Locale.getDefault()));
                }
                FilterResults filterResults = new FilterResults();
                filterResults.values = results;
                filterResults.count = results.size();
                return filterResults;
            }

            @SuppressLint("NotifyDataSetChanged")
            @SuppressWarnings("unchecked")
            @Override
            protected void publishResults(CharSequence charSequence, FilterResults filterResults) {
                // Runs on the main thread
                filteredContacts = (List<ContactInfo>) filterResults.values;
                notifyDataSetChanged();
            }
        };
    }

    private List<ContactInfo> filterContactsByName(String queryString) {
        List<ContactInfo> results = new ArrayList<>();
        for (ContactInfo contactInfo : contactInfoList) {
            if (null != contactInfo.getName() && contactInfo.getName().toLowerCase(Locale.getDefault()).contains(queryString)) {
                results.add(contactInfo);
            }
        }
        return results;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final View view;
        final CheckBox checkBox;
        ContactInfo item;
        boolean itemSelected;

        ViewHolder(View view) {
            super(view);
            this.view = view;
            itemSelected = false;
            checkBox = view.findViewById(R.id.multiContactPickerCheckBox);
        }
    }
}
