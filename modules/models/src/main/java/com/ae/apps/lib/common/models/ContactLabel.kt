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
package com.ae.apps.lib.common.models

/**
 * A label the user made in their address book, such as "Friends" or "Book club". Google Contacts
 * labels are contact groups (`ContactsContract.Groups`) on the device.
 *
 * Each label belongs to one account: a label with the same title in two accounts is two labels,
 * with different ids. Use [accountName] to tell them apart.
 *
 * @property id the group's row id in `ContactsContract.Groups`
 * @property title the label's name
 * @property accountName the account the label belongs to, for example a Google account's email
 *   address, or `null` for labels stored only on the device
 * @property accountType the account type, for example `com.google`, or `null` for device labels
 * @property memberCount how many contacts have this label
 * @since 6.0
 */
public data class ContactLabel
@JvmOverloads
constructor(
    val id: String,
    val title: String,
    val accountName: String? = null,
    val accountType: String? = null,
    val memberCount: Int = 0
)
