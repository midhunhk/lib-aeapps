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
package com.ae.apps.lib.review

import android.app.Activity
import android.content.Context
import com.google.android.play.core.review.ReviewManagerFactory

/**
 * Asks for a Google Play review after the user has used the app for a while.
 *
 * Call [userInteractionEvent] whenever the user does something that shows they get value from the
 * app, for example each time it is opened. Call [launchAppReviewFlow] at a natural pause; it asks
 * Google Play for the review dialog only on every [reviewThreshold]th interaction, and stops asking
 * as often once the user has been asked [reviewThreshold] times. Google Play decides whether the
 * dialog actually appears.
 *
 * ```
 * AppReviewImpl.getInstance().userInteractionEvent(applicationContext)
 * AppReviewImpl.getInstance().launchAppReviewFlow(activity)
 * ```
 *
 * **Storage and backup.** The counters are kept in the library's own preferences file,
 * `com.ae.apps.lib.review.xml`, not in the app's default preferences. Auto Backup includes it, so
 * a reinstalled app does not ask a user who was already asked. To leave it out, exclude that file
 * in the app's backup rules (`<exclude domain="sharedpref" path="com.ae.apps.lib.review.xml"/>`).
 * Counters saved by versions before 6.0 in the app's default preferences are moved there once.
 *
 * @param reviewThreshold how many interactions between review requests; must be at least 1
 */
public class AppReviewImpl
@JvmOverloads
constructor(
    private val reviewThreshold: Int = DEFAULT_REVIEW_THRESHOLD
) : AppReview {

    init {
        require(reviewThreshold > 0) { "reviewThreshold must be at least 1, was $reviewThreshold" }
    }

    override fun userInteractionEvent(context: Context) {
        val counters = ReviewCounters.of(context)
        counters.interactions += 1
    }

    override fun launchAppReviewFlow(activity: Activity) {
        val counters = ReviewCounters.of(activity)
        if (!shouldRequestReview(counters.interactions, counters.timesPrompted, reviewThreshold)) {
            return
        }
        val reviewManager = ReviewManagerFactory.create(activity)
        reviewManager.requestReviewFlow().addOnCompleteListener { request ->
            if (request.isSuccessful) {
                counters.timesPrompted += 1
                // Play does not report whether the dialog was shown or what the user did
                reviewManager.launchReviewFlow(activity, request.result)
            }
        }
    }

    public companion object {
        /** The [reviewThreshold] used by [getInstance] and the no-argument constructor. */
        public const val DEFAULT_REVIEW_THRESHOLD: Int = 5

        private val defaultInstance by lazy { AppReviewImpl() }

        /** A shared instance with [DEFAULT_REVIEW_THRESHOLD]. */
        @JvmStatic
        public fun getInstance(): AppReview = defaultInstance
    }
}

/**
 * Whether to ask for a review now: on every [threshold]th interaction, at most [threshold] times,
 * and after that only when the number of times asked is again a multiple of [threshold].
 */
internal fun shouldRequestReview(interactions: Int, timesPrompted: Int, threshold: Int): Boolean {
    if (interactions <= 0 || interactions % threshold != 0) return false
    return timesPrompted < threshold || timesPrompted % threshold == 0
}
