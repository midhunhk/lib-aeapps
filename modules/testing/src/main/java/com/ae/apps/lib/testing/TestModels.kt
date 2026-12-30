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
@file:JvmName("TestModels")

package com.ae.apps.lib.testing

import com.ae.apps.lib.common.models.ContactInfo
import com.ae.apps.lib.common.models.ContactLabel
import com.ae.apps.lib.common.models.PhoneNumber

/**
 * Builds a [ContactInfo] for tests. Every value has a plain default, so a test sets only what it
 * checks. The result is always the same for the same arguments.
 *
 * From Java: `TestModels.testContact()` or `TestModels.testContact("7", "Ann")`.
 */
@JvmOverloads
public fun testContact(
    id: String = "1",
    name: String = "Test Contact",
    phoneNumbers: List<String> = listOf("+1 555 0100"),
    labelIds: List<String> = emptyList(),
    lookupKey: String? = null
): ContactInfo = ContactInfo(
    id = id,
    name = name,
    hasPhoneNumber = phoneNumbers.isNotEmpty(),
    phoneNumbers = phoneNumbers.map { testPhoneNumber(it) },
    labelIds = labelIds,
    lookupKey = lookupKey
)

/**
 * Builds a [ContactLabel] for tests, in a Google account by default.
 */
@JvmOverloads
public fun testLabel(
    id: String = "1",
    title: String = "Friends",
    accountName: String? = "test@example.com",
    memberCount: Int = 0
): ContactLabel = ContactLabel(
    id = id,
    title = title,
    accountName = accountName,
    accountType = accountName?.let { "com.google" },
    memberCount = memberCount
)

/**
 * Builds a [PhoneNumber] for tests; the unformatted number keeps only the digits.
 */
@JvmOverloads
public fun testPhoneNumber(number: String = "+1 555 0100", type: String = "mobile"): PhoneNumber =
    PhoneNumber(number = number, type = type)
