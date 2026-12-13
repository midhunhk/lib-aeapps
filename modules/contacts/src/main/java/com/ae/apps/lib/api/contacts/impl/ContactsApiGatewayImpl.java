/*
 * Copyright (c) 2018 Midhun Harikumar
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

package com.ae.apps.lib.api.contacts.impl;

import static com.ae.apps.lib.api.contacts.utils.ContactsApiConstants.PROJECTION_ID_RAW_CONTACT_ID;
import static com.ae.apps.lib.api.contacts.utils.ContactsApiConstants.SELECT_WITH_RAW_CONTACT_ID;

import android.annotation.SuppressLint;
import android.content.ContentResolver;
import android.content.Context;
import android.content.res.Resources;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.provider.ContactsContract;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.ae.apps.lib.api.contacts.ContactsApiGateway;
import com.ae.apps.lib.api.contacts.types.ContactInfoFilterOptions;
import com.ae.apps.lib.api.contacts.types.ContactInfoOptions;
import com.ae.apps.lib.api.contacts.utils.ContactsApiConstants;
import com.ae.apps.lib.api.contacts.utils.ContactsApiUtils;
import com.ae.apps.lib.api.contacts.utils.DefaultPictureCache;
import com.ae.apps.lib.api.contacts.utils.PictureCache;
import com.ae.apps.lib.common.models.ContactInfo;
import com.ae.apps.lib.common.models.PhoneNumber;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * An implementation of ContactsApiGateway
 */
public class ContactsApiGatewayImpl extends AbstractContactsApiGateway {

    private final PictureCache bitmapCache;

    private ContactsApiGatewayImpl(Builder builder) {
        this.resources = builder.resources;
        this.contentResolver = builder.contentResolver;
        this.bitmapCache = DefaultPictureCache.newInstance();
    }

    @Override
    protected void readContacts(ContactInfoFilterOptions options) {
        Cursor cursor = contentResolver.query(ContactsContract.Contacts.CONTENT_URI,
                ContactsApiConstants.PROJECTION_CONTACTS, null, null, null);
        try {
            contacts = ContactsApiUtils.createContactsList(cursor, options.isIncludeContactsWithPhoneNumbers());
        } finally {
            if (null != cursor) {
                cursor.close();
            }
        }
    }

    @Override
    public ContactInfo getContactInfo(String contactId) {
        if (null == contactId) {
            throw new IllegalArgumentException("contactId cannot be null");
        }
        for (ContactInfo contactInfo : contacts) {
            if (contactId.equals(contactInfo.getId())) {
                return contactInfo;
            }
        }
        return null;
    }

    @Override
    public ContactInfo getRandomContact() {
        throwExceptionIfNotInitialized();

        ContactInfo contactInfo = null;
        if (getReadContactsCount() > 0) {
            Random random = new Random();
            int contactIndex = random.nextInt(Integer.parseInt(getReadContactsCount() + ""));
            final ContactInfoOptions options = new ContactInfoOptions.Builder()
                    .includePhoneDetails(true)
                    .includeContactPicture(true)
            //        .defaultContactPicture(com.ae.apps.lib.R.drawable.profile_icon_1)
                    .build();
            // Also replaces the cached contact with the one that has the details
            contactInfo = getContactInfo(contacts.get(contactIndex).getId(), options);
        }
        return contactInfo;
    }

    @Override
    public String getContactIdFromRawContact(String rawContactId) {
        String contactId = String.valueOf(0);
        Cursor cursor = contentResolver.query(ContactsContract.RawContacts.CONTENT_URI,
                PROJECTION_ID_RAW_CONTACT_ID,
                SELECT_WITH_RAW_CONTACT_ID,
                new String[]{rawContactId}, null);

        if (null != cursor) {
            try {
                if (cursor.moveToFirst()) {
                    int contactIdIndex = cursor.getColumnIndex(ContactsContract.RawContacts.CONTACT_ID);
                    contactId = cursor.getString(contactIdIndex);
                }
            } finally {
                cursor.close();
            }
        }

        return contactId;
    }

    @SuppressLint("Range")
    @Nullable
    @Override
    public String getContactIdFromAddress(@Nullable String address) {
        String contactId = null;
        Cursor cursor = null;
        try {
            if (address != null) {
                String[] projection = new String[]{ContactsApiConstants.COLUMN_ID};
                Uri personUri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, address);
                if (null != personUri) {
                    cursor = contentResolver.query(personUri, projection, null, null, null);
                    if (null != cursor && cursor.moveToFirst()) {
                        contactId = cursor.getString(cursor.getColumnIndex(ContactsApiConstants.COLUMN_ID));
                    }
                }
            }
        } catch (IllegalArgumentException i) {
            // Maybe a device specific implementation difference
        } finally {
            if (null != cursor) {
                cursor.close();
            }
        }

        return contactId;
    }

    @Override
    public ContactInfo getContactInfo(String contactId, ContactInfoOptions options) {
        ContactInfo contactInfo = getContactInfo(contactId);
        if (null == contactInfo) {
            // No contact with this id was read by the gateway
            return null;
        }
        if (options.isIncludePhoneDetails()) {
            contactInfo = withPhoneDetails(contactInfo);
        }
        List<PhoneNumber> phoneNumbers = contactInfo.getPhoneNumbers();
        Bitmap picture = contactInfo.getPicture();
        if (options.isIncludeContactPicture()) {
            Bitmap contactPicture = getContactPicture(contactId);
            if (null != contactPicture) {
                picture = contactPicture;
            } else if (null != resources && options.getDefaultContactPicture() > 0) {
                picture = getDefaultContactPicture(options);
            }
        }
        // Only run the below logic if the user has more than one phone numbers
        if (options.isFilterDuplicatePhoneNumbers()
                && options.isIncludePhoneDetails()
                && hasMultiplePhoneNumbers(contactInfo)) {
            // Put the phone numbers into a map with the unformatted phone number as the key
            // A LinkedHashMap keeps the numbers in the order the address book returned them
            Map<String, PhoneNumber> phoneNumbersMap = new LinkedHashMap<>();
            for (PhoneNumber phoneNumber : contactInfo.getPhoneNumbers()) {
                if (!phoneNumbersMap.containsKey(phoneNumber.getUnformattedNumber())) {
                    phoneNumbersMap.put(phoneNumber.getUnformattedNumber(), phoneNumber);
                }
            }
            phoneNumbers = new ArrayList<>(phoneNumbersMap.values());
        }
        ContactInfo detailed = contactInfo.copy(contactInfo.getId(), contactInfo.getName(),
                contactInfo.hasPhoneNumber(), phoneNumbers, picture);
        replaceCachedContact(detailed);
        return detailed;
    }

    private Bitmap getDefaultContactPicture(ContactInfoOptions options) {
        String key = String.valueOf(options.getDefaultContactPicture());
        // This should improve performance if there are a lot of contacts without a profile picture
        // Using a cache should allow to reuse already decoded default pictures as Bitmap objects
        // are big and expensive to create
        Bitmap decodedBitmap = bitmapCache.retrieve(key);
        if(null == decodedBitmap){
            decodedBitmap = BitmapFactory.decodeResource(resources, options.getDefaultContactPicture());
            bitmapCache.insert(key, decodedBitmap);
        }
        return decodedBitmap;
    }

    /**
     * Builds an instance of {@link ContactsApiGateway}
     */
    public static class Builder {
        private final ContentResolver contentResolver;
        private final Resources resources;

        public Builder(Context context) {
            this.contentResolver = context.getContentResolver();
            this.resources = context.getResources();
        }

        @NonNull
        public ContactsApiGateway build() {
            return new ContactsApiGatewayImpl(this);
        }
    }
}
