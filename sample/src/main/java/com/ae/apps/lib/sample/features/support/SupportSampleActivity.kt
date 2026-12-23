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
package com.ae.apps.lib.sample.features.support

import android.app.Application
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ae.apps.lib.billingclient.AeBillingClient
import com.ae.apps.lib.sample.R
import com.ae.apps.lib.tipjar.TipJar
import com.ae.apps.lib.tipjar.TipJarView
import com.ae.apps.lib.ui.applySystemBarInsets

/**
 * Shows the tip jar (`tipjar`, for Play builds) and the donation link card (`support`, for builds
 * outside Play). An app shows only one of them.
 *
 * The tip products exist only for builds uploaded to Google Play with these ids set up as
 * consumable in-app products; elsewhere the tip jar says that tips are not available.
 */
class SupportSampleActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_support_sample)
        findViewById<android.view.View>(R.id.supportSampleRoot).applySystemBarInsets(top = true, bottom = true)

        val viewModel = ViewModelProvider(this)[SupportViewModel::class.java]
        findViewById<TipJarView>(R.id.tipJar).bind(viewModel.tipJar, this)
    }
}

/** Keeps the billing client and tip jar across rotation. */
class SupportViewModel(app: Application) : AndroidViewModel(app) {
    private val billing = AeBillingClient(app)
    val tipJar = TipJar(billing, listOf("tip_small", "tip_medium", "tip_large"), viewModelScope)

    override fun onCleared() = billing.endConnection()
}
