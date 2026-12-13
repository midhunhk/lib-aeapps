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
@file:JvmName("PhoneNumbers")

package com.ae.apps.lib.common.utils

private val PHONE_FORMATTING = Regex("[\\s+()-]")

/**
 * This number without the spaces, `+`, `-`, `(` and `)` used to format it, for comparing
 * numbers: `"+1 (981) 123-7896"` becomes `"19811237896"`.
 *
 * From Java: `PhoneNumbers.normalizePhoneNumber(number)`.
 */
public fun String.normalizePhoneNumber(): String = replace(PHONE_FORMATTING, "")

/**
 * Whether this collection of normalized numbers (see [normalizePhoneNumber]) contains [number],
 * which may be formatted.
 *
 * From Java: `PhoneNumbers.containsPhoneNumber(numbers, number)`.
 */
public fun Collection<String>.containsPhoneNumber(number: String): Boolean =
    contains(number.normalizePhoneNumber())
