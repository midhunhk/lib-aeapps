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

package com.ae.apps.lib.api.contacts.utils;

import android.annotation.SuppressLint;
import android.content.res.Resources;
import android.database.Cursor;
import android.net.Uri;
import android.provider.BaseColumns;
import android.provider.ContactsContract;
import android.provider.ContactsContract.CommonDataKinds;

import androidx.annotation.Nullable;

import com.ae.apps.lib.common.models.ContactInfo;
import com.ae.apps.lib.common.models.PhoneNumber;

import java.util.ArrayList;
import java.util.List;

/**
 * Internal utility methods used by ContactsApiGateway
 */
public class ContactsApiUtils {

    public static final String NON_DIGITS_REGEX = "[^\\d.]";

    /**
     * Reads the contact at the cursor's position, or returns {@code null} if the row has no id.
     */
    @SuppressLint("Range")
    @Nullable
    public static ContactInfo createContactInfo(final Cursor cursor) {
        @SuppressLint("Range") String id = cursor.getString(cursor.getColumnIndex(BaseColumns._ID));
        String hasPhoneNumberText;
        boolean hasPhoneNumber;

        @SuppressLint("Range") String name = cursor.getString(cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME));
        hasPhoneNumberText = cursor.getString(cursor.getColumnIndex(ContactsContract.Contacts.HAS_PHONE_NUMBER));
        hasPhoneNumber = Integer.parseInt(hasPhoneNumberText) > 0;

        if (null == id) {
            return null;
        }
        return new ContactInfo(id, name, hasPhoneNumber, null,
                readUri(cursor, ContactsContract.Contacts.PHOTO_URI),
                readUri(cursor, ContactsContract.Contacts.PHOTO_THUMBNAIL_URI));
    }

    /**
     * Reads the column as a link, or returns {@code null} if the cursor has no such column or the
     * value is empty.
     */
    @Nullable
    private static Uri readUri(final Cursor cursor, final String column) {
        int index = cursor.getColumnIndex(column);
        if (index < 0) {
            return null;
        }
        String value = cursor.getString(index);
        return null == value || value.isEmpty() ? null : Uri.parse(value);
    }

    public static List<ContactInfo> createContactsList(Cursor cursor,
                                                       boolean includeContactsWithPhoneNumbers) {
        List<ContactInfo> contactsList = new ArrayList<>();
        if (null != cursor && cursor.getCount() > 0) {
            ContactInfo contactInfo;
            while (cursor.moveToNext()) {
                contactInfo = createContactInfo(cursor);
                boolean addContact = null != contactInfo
                        && (!includeContactsWithPhoneNumbers || contactInfo.hasPhoneNumber());
                if (addContact) {
                    contactsList.add(contactInfo);
                }
            }
        }
        return contactsList;
    }

    /**
     * Reads every phone number from the cursor and closes it. Rows without a number are skipped.
     */
    public static List<PhoneNumber> createPhoneNumberList(final Cursor phoneCursor, final Resources resources) {
        List<PhoneNumber> phoneNumbers = new ArrayList<>();

        // Prefetch some column indexes from the cursor
        if (null != phoneCursor) {
            PhoneNumber phoneNumber;
            while (phoneCursor.moveToNext()) {
                phoneNumber = createPhoneNumber(phoneCursor, resources);
                if (null != phoneNumber) {
                    phoneNumbers.add(phoneNumber);
                }
            }
            phoneCursor.close();
        }
        return phoneNumbers;
    }

    @Nullable
    private static PhoneNumber createPhoneNumber(Cursor phoneCursor, Resources resources) {
        String phoneLabel = null;
        String customLabel;
        int phoneNumberIndex = phoneCursor.getColumnIndex(CommonDataKinds.Phone.NUMBER);
        int phoneTypeIndex = phoneCursor.getColumnIndex(CommonDataKinds.Phone.TYPE);
        int phoneLabelIndex = phoneCursor.getColumnIndex(CommonDataKinds.Phone.LABEL);
        String phoneNumber = phoneCursor.getString(phoneNumberIndex);
        int phoneType = phoneCursor.getInt(phoneTypeIndex);

        // Getting the label for this number
        if (null != resources) {
            customLabel = phoneCursor.getString(phoneLabelIndex);
            phoneLabel = (String) CommonDataKinds.Phone.getTypeLabel(resources, phoneType, customLabel);
        }

        if (null == phoneNumber) {
            return null;
        }
        // PhoneNumber works out the unformatted number, keeping only the digits
        return new PhoneNumber(phoneNumber, phoneLabel);
    }
}
