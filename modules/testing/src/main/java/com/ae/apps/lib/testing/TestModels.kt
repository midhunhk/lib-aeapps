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
import com.ae.apps.lib.common.models.MessageInfo
import com.ae.apps.lib.common.models.PhoneNumberInfo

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
    phoneNumbers: List<String> = listOf("+1 555 0100")
): ContactInfo = ContactInfo().apply {
    this.id = id
    this.name = name
    setHasPhoneNumber(phoneNumbers.isNotEmpty())
    phoneNumbersList = phoneNumbers.map { testPhoneNumber(it) }.toMutableList()
}

/**
 * Builds a [PhoneNumberInfo] for tests; the unformatted number keeps only the digits.
 */
@JvmOverloads
public fun testPhoneNumber(
    number: String = "+1 555 0100",
    type: String = "mobile"
): PhoneNumberInfo = PhoneNumberInfo().apply {
    phoneNumber = number
    unformattedPhoneNumber = number.filter { it.isDigit() }
    phoneType = type
}

/**
 * Builds a [MessageInfo] for tests. The result is always the same for the same arguments.
 */
@JvmOverloads
public fun testMessage(
    id: String = "1",
    address: String = "+15550100",
    body: String = "Test message",
    type: String = "sent",
    date: Long = 1_700_000_000_000
): MessageInfo = MessageInfo().apply {
    this.id = id
    this.address = address
    this.body = body
    this.type = type
    this.date = date
}

/**
 * Builds [count] messages with ids `"1"` to `"count"`, one second apart.
 */
public fun testMessages(count: Int): List<MessageInfo> {
    require(count >= 0) { "count must not be negative, was $count" }
    return (1..count).map { testMessage(id = it.toString(), date = 1_700_000_000_000 + it * 1000L) }
}
