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
@file:JvmName("TextFormatting")

package com.ae.apps.lib.common.utils

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** The length [truncate] keeps by default. */
public const val DEFAULT_TRUNCATE_LENGTH: Int = 26

/**
 * Formats [timestamp], in milliseconds since the epoch, with the [SimpleDateFormat] [pattern] in
 * the device's time zone. Returns `null` for a timestamp of zero or less, which the platform uses
 * for "never".
 *
 * From Java: `TextFormatting.formatTimestamp(timestamp, pattern)`.
 */
@JvmOverloads
public fun formatTimestamp(
    timestamp: Long,
    pattern: String,
    locale: Locale = Locale.getDefault()
): String? {
    if (timestamp <= 0) return null
    return SimpleDateFormat(pattern, locale).format(Date(timestamp))
}

/**
 * This text cut to [maxLength] characters followed by `...` when it is longer, or an empty string
 * when it is `null`.
 *
 * From Java: `TextFormatting.truncate(text)`.
 */
@JvmOverloads
public fun String?.truncate(maxLength: Int = DEFAULT_TRUNCATE_LENGTH): String {
    require(maxLength >= 0) { "maxLength must not be negative, was $maxLength" }
    if (this == null) return ""
    return if (length > maxLength) take(maxLength) + "..." else this
}
