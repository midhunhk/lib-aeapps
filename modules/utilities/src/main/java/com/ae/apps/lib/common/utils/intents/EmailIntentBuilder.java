/*
 * Copyright 2018 Midhun Harikumar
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
 */

package com.ae.apps.lib.common.utils.intents;

import android.content.Intent;
import android.net.Uri;

/**
 * Builds an intent that opens a new email in a mail app.
 * <p>
 * The intent is {@code ACTION_SENDTO} with a {@code mailto:} address, so only mail apps offer to
 * handle it, and the recipients go in {@code EXTRA_EMAIL} as an array, which is what mail apps
 * read. Start it with {@code startActivity}; it throws {@code ActivityNotFoundException} when no
 * mail app is installed.
 */
public class EmailIntentBuilder {
    private String[] mTo;
    private String mSubject;
    private String mBody;

    /**
     * Create a new instance of the builder
     */
    public EmailIntentBuilder() {
    }

    /**
     * Sets the recipients
     *
     * @param to one or more email addresses
     * @return this instance
     */
    public EmailIntentBuilder to(String... to) {
        mTo = to;
        return this;
    }

    /**
     * set the subject
     *
     * @param subject the email subject
     * @return this instance
     */
    public EmailIntentBuilder subject(String subject) {
        mSubject = subject;
        return this;
    }

    /**
     * set the body
     *
     * @param body the email body
     * @return this instance
     */
    public EmailIntentBuilder body(String body) {
        mBody = body;
        return this;
    }

    /**
     * get the intent for an email
     *
     * @return the intent
     */
    public Intent get() {
        // No type: setting one with setData would clear the mailto: data, and the other way round
        Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"));
        if (null != mTo && mTo.length > 0) {
            intent.putExtra(Intent.EXTRA_EMAIL, mTo.clone());
        }
        if (mSubject != null) intent.putExtra(Intent.EXTRA_SUBJECT, mSubject);
        if (null != mBody) intent.putExtra(Intent.EXTRA_TEXT, mBody);

        return intent;
    }
}
