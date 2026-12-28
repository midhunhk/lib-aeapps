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
import com.ae.apps.lib.billingclient.AeBillingClient
import com.ae.apps.lib.billingclient.BillingError
import com.ae.apps.lib.billingclient.Product
import com.ae.apps.lib.billingclient.ProductsResult
import com.ae.apps.lib.billingclient.PurchaseResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * What the tip jar shows.
 *
 * @property loading true while the tips are read from Google Play
 * @property tips the tips that can be given, in the order of the product ids, with Play prices
 * @property unavailable why there are no tips; `null` when there are. It is
 *   [BillingError.ITEM_UNAVAILABLE] when Google Play has none of the products, for example because
 *   they are not active yet or not sold in the user's country
 * @property message the outcome of the latest tip, or `null` when there is nothing to say
 */
public data class TipJarState(
    val loading: Boolean = true,
    val tips: List<Product> = emptyList(),
    val unavailable: BillingError? = null,
    val message: TipJarMessage? = null
)

/** The outcome of a tip, for the tip jar to show. */
public sealed interface TipJarMessage {
    /** The tip went through. */
    public data class Thanks(val productIds: List<String>) : TipJarMessage

    /** The tip is waiting for payment; [Thanks] follows when it completes. */
    public data object Pending : TipJarMessage

    /** The tip could not be given. */
    public data class Failed(val error: BillingError) : TipJarMessage
}

/**
 * A tip jar: consumable tip products from Google Play, bought as often as the user likes,
 * unlocking nothing. Holds the [state] to show and handles the purchases; [TipJarView] draws it.
 *
 * Create it in a `ViewModel` with `viewModelScope`, and end the client's connection in
 * `onCleared`. The tip jar collects [AeBillingClient.purchaseResults], so nothing else should.
 *
 * ```
 * class SupportViewModel(app: Application) : AndroidViewModel(app) {
 *     private val billing = AeBillingClient(app)
 *     val tipJar = TipJar(billing, listOf("tip_small", "tip_medium", "tip_large"), viewModelScope)
 *     override fun onCleared() = billing.endConnection()
 * }
 * ```
 *
 * @param tipProductIds the ids of the consumable tip products in the Play Console
 */
public class TipJar(
    private val billing: AeBillingClient,
    private val tipProductIds: List<String>,
    private val scope: CoroutineScope
) {
    private val mutableState = MutableStateFlow(TipJarState())

    /** What to show; updated as tips load and purchases end. */
    public val state: StateFlow<TipJarState> = mutableState.asStateFlow()

    init {
        scope.launch { billing.purchaseResults.collect(::onPurchaseResult) }
        loadTips()
    }

    /** Reads the tips from Google Play again, for example after [TipJarState.unavailable]. */
    public fun loadTips(): Job = scope.launch {
        mutableState.update { it.copy(loading = true) }
        when (val result = billing.queryProducts(tipProductIds)) {
            is ProductsResult.Success -> mutableState.update {
                it.copy(
                    loading = false,
                    tips = result.products,
                    unavailable = BillingError.ITEM_UNAVAILABLE.takeIf { result.products.isEmpty() }
                )
            }

            is ProductsResult.Failed -> mutableState.update {
                it.copy(loading = false, tips = emptyList(), unavailable = result.error)
            }
        }
    }

    /** Opens Google Play's purchase screen for the tip. */
    public fun tip(activity: Activity, productId: String): Job {
        mutableState.update { it.copy(message = null) }
        return scope.launch { billing.launchPurchase(activity, productId) }
    }

    /**
     * Completes tips that were pending and have been paid since, and thanks the user for them.
     * [TipJarView] calls it whenever the screen starts.
     */
    public fun completePendingTips(): Job = scope.launch { billing.completePendingPurchases() }

    /** Clears [TipJarState.message], for example once the user has seen it. */
    public fun clearMessage() {
        mutableState.update { it.copy(message = null) }
    }

    private fun onPurchaseResult(result: PurchaseResult) {
        val message = when (result) {
            is PurchaseResult.Completed -> TipJarMessage.Thanks(result.productIds)
            is PurchaseResult.Pending -> TipJarMessage.Pending
            PurchaseResult.Cancelled -> null
            is PurchaseResult.Failed -> TipJarMessage.Failed(result.error)
        }
        mutableState.update { it.copy(message = message) }
    }
}
