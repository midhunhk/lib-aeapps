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
package com.ae.apps.lib.testing

import android.app.Activity
import com.ae.apps.lib.billingclient.AeBillingClient
import com.ae.apps.lib.billingclient.BillingError
import com.ae.apps.lib.billingclient.Product
import com.ae.apps.lib.billingclient.ProductsResult
import com.ae.apps.lib.billingclient.PurchaseResult
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * An in-memory [AeBillingClient] for unit tests. Purchases complete at once with the result
 * [purchaseOutcome] gives, which by default is [PurchaseResult.Completed].
 *
 * ```
 * val billing = FakeBillingClient(listOf(testProduct("tip_small")))
 * billing.purchaseOutcome = { PurchaseResult.Cancelled }
 * ```
 */
public class FakeBillingClient(public var products: List<Product> = emptyList()) : AeBillingClient {

    private val results = Channel<PurchaseResult>(Channel.UNLIMITED)
    override val purchaseResults: Flow<PurchaseResult> = results.receiveAsFlow()

    /** When set, [queryProducts] and [launchPurchase] fail with this error. */
    public var error: BillingError? = null

    /** The result of buying a product; by default it completes. */
    public var purchaseOutcome: (productId: String) -> PurchaseResult = { productId ->
        PurchaseResult.Completed(listOf(productId), 1, "GPA.test-$productId", "token-$productId")
    }

    /** Results that [completePendingPurchases] delivers and then forgets. */
    public val pendingCompletions: MutableList<PurchaseResult> = mutableListOf()

    private val launched = mutableListOf<String>()

    /** The products [launchPurchase] was called with, in order. */
    public val launchedProductIds: List<String> get() = launched.toList()

    /** True after [endConnection]. */
    public var connectionEnded: Boolean = false
        private set

    override suspend fun queryProducts(productIds: List<String>): ProductsResult {
        error?.let { return ProductsResult.Failed(it, responseCode = -1) }
        val found = productIds.mapNotNull { id -> products.firstOrNull { it.id == id } }
        return ProductsResult.Success(found, productIds - found.map { it.id }.toSet())
    }

    override suspend fun launchPurchase(activity: Activity, productId: String) {
        launched += productId
        val failure = error
        val result = when {
            failure != null -> PurchaseResult.Failed(
                failure,
                responseCode = -1,
                productIds = listOf(productId)
            )

            products.none { it.id == productId } ->
                PurchaseResult.Failed(
                    BillingError.ITEM_UNAVAILABLE,
                    responseCode = 4,
                    productIds = listOf(productId)
                )

            else -> purchaseOutcome(productId)
        }
        results.send(result)
    }

    override suspend fun completePendingPurchases() {
        pendingCompletions.forEach { results.send(it) }
        pendingCompletions.clear()
    }

    override fun endConnection() {
        connectionEnded = true
        results.close()
    }

    /** Delivers [result] on [purchaseResults], as Google Play would for a purchase made elsewhere. */
    public suspend fun deliver(result: PurchaseResult) {
        results.send(result)
    }
}

/** Builds a [Product] for tests; the price defaults to US$0.99. */
public fun testProduct(
    id: String,
    name: String = id,
    formattedPrice: String = "$0.99",
    priceAmountMicros: Long = 990_000,
    priceCurrencyCode: String = "USD"
): Product = Product(
    id = id,
    title = "$name (Test app)",
    name = name,
    description = "",
    formattedPrice = formattedPrice,
    priceAmountMicros = priceAmountMicros,
    priceCurrencyCode = priceCurrencyCode
)
