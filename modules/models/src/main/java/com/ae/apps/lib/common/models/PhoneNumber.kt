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
 * A phone number of a [ContactInfo].
 *
 * @property number the number as stored in the address book, with its formatting
 * @property type the number's label for display, such as "Mobile" or a custom label, or `null` if
 *   it was not read
 * @property unformattedNumber [number] with every character except digits removed; use it to
 *   compare numbers
 * @since 6.0 (replaces `PhoneNumberInfo`)
 */
public data class PhoneNumber
@JvmOverloads
constructor(
    val number: String,
    val type: String? = null,
    val unformattedNumber: String = number.filter { it.isDigit() }
)
