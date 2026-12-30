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
@file:JvmName("WebPages")

package com.ae.apps.lib.common.utils

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.net.toUri
import java.net.URI
import java.net.URISyntaxException

/** What happened when [openWebPage] was asked to open a link. */
public enum class OpenWebPageResult {
    /** A browser was started with the link. */
    OPENED,

    /** The link was not opened because it is not an `http` or `https` address with a host. */
    NOT_A_WEB_ADDRESS,

    /** The link is a web address, but no installed app can open it. */
    NO_BROWSER
}

/**
 * Opens [url] in a browser. Only `http` and `https` addresses with a host are opened; anything
 * else, such as `intent:`, `file:`, `content:` or `javascript:` links, is refused. Never throws
 * when no browser is installed: check the result and tell the user if it matters.
 *
 * From Java: `WebPages.openWebPage(context, url)`.
 *
 * @param url the address to open
 * @param useCustomTabs open the page in a Custom Tab inside the app instead of switching to the
 *   browser. Browsers without Custom Tabs support open it as a normal page.
 */
@JvmOverloads
public fun Context.openWebPage(url: String, useCustomTabs: Boolean = false): OpenWebPageResult {
    if (!isWebAddress(url)) return OpenWebPageResult.NOT_A_WEB_ADDRESS
    val uri = url.trim().toUri()
    return try {
        if (useCustomTabs) {
            val customTab = CustomTabsIntent.Builder().build()
            prepare(customTab.intent)
            customTab.launchUrl(this, uri)
        } else {
            startActivity(prepare(Intent(Intent.ACTION_VIEW, uri)))
        }
        OpenWebPageResult.OPENED
    } catch (e: ActivityNotFoundException) {
        OpenWebPageResult.NO_BROWSER
    }
}

/**
 * Whether [url] is an absolute `http` or `https` address with a host, the only links
 * [openWebPage] opens.
 */
public fun isWebAddress(url: String?): Boolean {
    if (url.isNullOrBlank()) return false
    val parsed =
        try {
            URI(url.trim())
        } catch (e: URISyntaxException) {
            return false
        }
    val scheme = parsed.scheme?.lowercase() ?: return false
    return (scheme == "http" || scheme == "https") && !parsed.host.isNullOrEmpty()
}

private fun Context.prepare(intent: Intent): Intent {
    // Only apps that declare they can open web links from other apps may handle it
    intent.addCategory(Intent.CATEGORY_BROWSABLE)
    // Starting an activity from outside an activity needs a new task
    if (this !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return intent
}
