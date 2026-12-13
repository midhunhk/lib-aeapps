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
@file:JvmName("Intents")

package com.ae.apps.lib.common.utils.intents

import android.content.Intent
import android.net.Uri

/**
 * An intent that opens a new email in a mail app.
 *
 * It is `ACTION_SENDTO` with a `mailto:` address, so only mail apps offer to handle it, and the
 * recipients go in `EXTRA_EMAIL` as an array, which is what mail apps read. Start it with
 * `startActivity`, which throws `ActivityNotFoundException` when no mail app is installed.
 *
 * From Java: `Intents.emailIntent(List.of("a@example.com"), "Subject", "Body")`.
 */
@JvmOverloads
public fun emailIntent(
    to: List<String> = emptyList(),
    subject: String? = null,
    body: String? = null
): Intent {
    // No type: setting one would clear the mailto: data, and the other way round
    val intent = Intent(Intent.ACTION_SENDTO, Uri.fromParts("mailto", "", null))
    if (to.isNotEmpty()) intent.putExtra(Intent.EXTRA_EMAIL, to.toTypedArray())
    if (subject != null) intent.putExtra(Intent.EXTRA_SUBJECT, subject)
    if (body != null) intent.putExtra(Intent.EXTRA_TEXT, body)
    return intent
}

/**
 * An intent that shares [text] as plain text. Wrap it in `Intent.createChooser` to let the user
 * pick the app every time.
 *
 * From Java: `Intents.shareTextIntent("Text", "Subject", "Title")`.
 */
@JvmOverloads
public fun shareTextIntent(text: String, subject: String? = null, title: String? = null): Intent {
    val intent = Intent(Intent.ACTION_SEND)
    intent.type = "text/plain"
    intent.putExtra(Intent.EXTRA_TEXT, text)
    if (subject != null) intent.putExtra(Intent.EXTRA_SUBJECT, subject)
    if (title != null) intent.putExtra(Intent.EXTRA_TITLE, title)
    return intent
}
