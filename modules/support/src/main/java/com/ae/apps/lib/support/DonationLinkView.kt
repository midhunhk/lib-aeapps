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
package com.ae.apps.lib.support

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.ae.apps.lib.common.utils.OpenWebPageResult
import com.ae.apps.lib.common.utils.openWebPage
import java.net.URI
import java.net.URISyntaxException

/**
 * A card that asks for support through a donation page, such as Ko-fi, Liberapay or GitHub
 * Sponsors, for builds distributed outside Google Play. It has no Google Play dependency. Inside
 * a Play build, use `TipJarView` from `tipjar` instead: links to outside payment pages may
 * conflict with Play's Payments policy.
 *
 * Set the page with [url] or `app:donationUrl`; only `https` addresses are opened, and the button
 * is disabled until one is set. The title, text and button label have defaults and can be set
 * with `app:donationTitle`, `app:donationDescription` and `app:donationButtonText`.
 *
 * ```xml
 * <com.ae.apps.lib.support.DonationLinkView
 *     android:layout_width="match_parent"
 *     android:layout_height="wrap_content"
 *     app:donationUrl="https://liberapay.com/example" />
 * ```
 */
public class DonationLinkView
@JvmOverloads
constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {

    private val titleView: TextView
    private val descriptionView: TextView
    private val button: Button

    /** The donation page; only `https` addresses with a host are accepted. */
    public var url: String? = null
        set(value) {
            field = value
            button.isEnabled = isDonationUrl(value)
        }

    public var title: CharSequence
        get() = titleView.text
        set(value) {
            titleView.text = value
        }

    public var description: CharSequence
        get() = descriptionView.text
        set(value) {
            descriptionView.text = value
        }

    public var buttonText: CharSequence
        get() = button.text
        set(value) {
            button.text = value
        }

    init {
        orientation = VERTICAL
        LayoutInflater.from(context).inflate(R.layout.support_donation_link, this, true)
        titleView = findViewById(R.id.supportDonationTitle)
        descriptionView = findViewById(R.id.supportDonationDescription)
        button = findViewById(R.id.supportDonationButton)
        button.setOnClickListener { openDonationPage() }

        val styled = context.obtainStyledAttributes(
            attrs,
            R.styleable.DonationLinkView,
            defStyleAttr,
            0
        )
        try {
            styled.getText(R.styleable.DonationLinkView_donationTitle)?.let { title = it }
            styled.getText(R.styleable.DonationLinkView_donationDescription)?.let {
                description = it
            }
            styled.getText(R.styleable.DonationLinkView_donationButtonText)?.let { buttonText = it }
            url = styled.getString(R.styleable.DonationLinkView_donationUrl)
        } finally {
            styled.recycle()
        }
    }

    private fun openDonationPage() {
        val page = url?.takeIf(::isDonationUrl) ?: return
        if (context.openWebPage(page) == OpenWebPageResult.NO_BROWSER) {
            Toast.makeText(context, R.string.support_no_browser, Toast.LENGTH_SHORT).show()
        }
    }
}

/** Whether [url] is an absolute `https` address with a host. */
internal fun isDonationUrl(url: String?): Boolean {
    if (url.isNullOrBlank()) return false
    val parsed = try {
        URI(url.trim())
    } catch (_: URISyntaxException) {
        return false
    }
    return parsed.scheme.equals("https", ignoreCase = true) && !parsed.host.isNullOrEmpty()
}
