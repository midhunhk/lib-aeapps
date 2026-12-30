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
package com.ae.apps.lib.tipjar

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.ae.apps.lib.billingclient.BillingError
import com.ae.apps.lib.billingclient.Product
import kotlinx.coroutines.launch

/**
 * Shows a [TipJar]: a title and text, one button per tip with its Google Play price, and a
 * thank-you, pending or error message. Call [bind] once, in `onCreate` (or with the
 * `viewLifecycleOwner` in a fragment's `onViewCreated`).
 *
 * The title and text have defaults and can be set with `app:tipJarTitle` and
 * `app:tipJarDescription`, or [title] and [description].
 */
public class TipJarView
@JvmOverloads
constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {

    private val titleView: TextView
    private val descriptionView: TextView
    private val progress: ProgressBar
    private val tipButtons: LinearLayout
    private val messageView: TextView
    private var shownTips: List<Product>? = null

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

    init {
        orientation = VERTICAL
        LayoutInflater.from(context).inflate(R.layout.tipjar_view, this, true)
        titleView = findViewById(R.id.tipJarTitle)
        descriptionView = findViewById(R.id.tipJarDescription)
        progress = findViewById(R.id.tipJarProgress)
        tipButtons = findViewById(R.id.tipJarButtons)
        messageView = findViewById(R.id.tipJarMessage)

        val styled = context.obtainStyledAttributes(attrs, R.styleable.TipJarView, defStyleAttr, 0)
        try {
            styled.getText(R.styleable.TipJarView_tipJarTitle)?.let { title = it }
            styled.getText(R.styleable.TipJarView_tipJarDescription)?.let { description = it }
        } finally {
            styled.recycle()
        }
    }

    /**
     * Shows [tipJar] while [lifecycleOwner] is started, and completes pending tips each time it
     * starts.
     */
    public fun bind(tipJar: TipJar, lifecycleOwner: LifecycleOwner) {
        lifecycleOwner.lifecycleScope.launch {
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                tipJar.completePendingTips()
                tipJar.state.collect { render(it, tipJar) }
            }
        }
    }

    private fun render(state: TipJarState, tipJar: TipJar) {
        progress.visibility = if (state.loading) View.VISIBLE else View.GONE
        if (state.tips != shownTips) {
            shownTips = state.tips
            tipButtons.removeAllViews()
            state.tips.forEach { tipButtons.addView(tipButton(it, tipJar)) }
        }
        val message = when {
            state.message != null -> messageText(state.message)
            state.unavailable != null -> context.getString(R.string.tipjar_unavailable)
            else -> null
        }
        messageView.text = message
        messageView.visibility = if (message == null) View.GONE else View.VISIBLE
    }

    private fun tipButton(tip: Product, tipJar: TipJar): Button {
        val button = LayoutInflater.from(
            context
        ).inflate(R.layout.tipjar_button, tipButtons, false) as Button
        button.text = context.getString(R.string.tipjar_tip_button, tip.name, tip.formattedPrice)
        button.setOnClickListener { findActivity()?.let { tipJar.tip(it, tip.id) } }
        return button
    }

    private fun messageText(message: TipJarMessage): String = context.getString(
        when (message) {
            is TipJarMessage.Thanks -> R.string.tipjar_thanks

            TipJarMessage.Pending -> R.string.tipjar_pending

            is TipJarMessage.Failed -> when (message.error) {
                BillingError.NETWORK_ERROR -> R.string.tipjar_network_error
                BillingError.BILLING_UNAVAILABLE -> R.string.tipjar_unavailable
                else -> R.string.tipjar_failed
            }
        }
    )

    private fun findActivity(): Activity? {
        var current: Context? = context
        while (current is ContextWrapper) {
            if (current is Activity) return current
            current = current.baseContext
        }
        return null
    }
}
