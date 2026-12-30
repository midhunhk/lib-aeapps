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

package com.ae.apps.lib.sample.features.review

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.ae.apps.lib.review.AppReview
import com.ae.apps.lib.review.AppReviewImpl
import com.ae.apps.lib.sample.R
import com.ae.apps.lib.sample.common.setUpDemoScreen
import com.ae.apps.lib.sample.common.showMessage

/**
 * Google Play in-app review with `AppReviewImpl` from the `review` module. The app records
 * interactions that show the user gets value from it; at a natural pause it asks for a review,
 * which goes to Google Play only on every third interaction here.
 *
 * Google Play decides whether the dialog appears, and shows it only to apps it installed.
 */
class ReviewSampleActivity : AppCompatActivity() {

    // An app would create one instance, for example in its Application
    private val review: AppReview = AppReviewImpl(reviewThreshold = 3)
    private var interactions = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setUpDemoScreen(R.layout.activity_review_sample)
        interactions = savedInstanceState?.getInt(KEY_INTERACTIONS) ?: 0
        showInteractions()

        findViewById<TextView>(R.id.record_interaction).setOnClickListener {
            review.userInteractionEvent(this)
            interactions++
            showInteractions()
        }
        findViewById<TextView>(R.id.ask_review).setOnClickListener {
            review.launchAppReviewFlow(this)
            showMessage(R.string.review_asked)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_INTERACTIONS, interactions)
    }

    private fun showInteractions() {
        findViewById<TextView>(R.id.interactions).text = getString(R.string.review_interactions, interactions)
    }

    private companion object {
        const val KEY_INTERACTIONS = "interactions"
    }
}
