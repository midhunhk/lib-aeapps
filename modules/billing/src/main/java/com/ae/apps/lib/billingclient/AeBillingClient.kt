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
package com.ae.apps.lib.billingclient

import android.app.Activity
import android.content.Context
import com.ae.apps.lib.billingclient.impl.PlayBillingClient
import kotlinx.coroutines.flow.Flow

/**
 * Sells consumable products through Google Play Billing, such as tips that can be bought again
 * and unlock nothing.
 *
 * Every purchase ends in one [PurchaseResult] on [purchaseResults]: a successful purchase is
 * consumed at once and reported as [PurchaseResult.Completed]; a purchase waiting for payment is
 * [PurchaseResult.Pending] and completes later, when it settles; [PurchaseResult.Cancelled] and
 * [PurchaseResult.Failed] cover the rest. The client connects to Google Play when first used and
 * reconnects by itself after the service disconnects.
 *
 * Create one client for as long as purchases can complete, for example in a `ViewModel`, and
 * call [endConnection] when done (in `onCleared`). A client created by an Activity is recreated
 * on rotation and can miss a result that arrives in between.
 *
 * ```
 * val billing = AeBillingClient(context)
 *
 * // In the screen
 * billing.purchaseResults.collect { result ->
 *     when (result) {
 *         is PurchaseResult.Completed -> showThanks()
 *         is PurchaseResult.Pending -> showPendingNote()
 *         PurchaseResult.Cancelled -> Unit
 *         is PurchaseResult.Failed -> showError(result.error)
 *     }
 * }
 *
 * val products = billing.queryProducts(listOf("tip_small", "tip_medium", "tip_large"))
 * billing.launchPurchase(activity, "tip_small")
 * billing.completePendingPurchases() // on start, for purchases that settled meanwhile
 * ```
 *
 * In tests, use `FakeBillingClient` from the `testing` module.
 */
public interface AeBillingClient {

    /**
     * The result of each purchase, in order. Results are kept until collected, and each is
     * delivered once: collect from one place.
     */
    public val purchaseResults: Flow<PurchaseResult>

    /**
     * Reads the products with these ids from Google Play, with their localized prices. Products
     * that are unknown to Play, inactive or not one-time products are listed in
     * [ProductsResult.Success.unavailableProductIds].
     */
    public suspend fun queryProducts(productIds: List<String>): ProductsResult

    /**
     * Opens Google Play's purchase screen for the product. The outcome arrives on
     * [purchaseResults], including a failure to open the screen.
     */
    public suspend fun launchPurchase(activity: Activity, productId: String)

    /**
     * Completes purchases that are not consumed yet: those that settled after being pending, and
     * any left over when the app stopped before consuming them. Each completes with
     * [PurchaseResult.Completed]; a purchase that is still pending is reported once as
     * [PurchaseResult.Pending]. Call it when the screen starts. Does nothing when Google Play
     * cannot be reached.
     */
    public suspend fun completePendingPurchases()

    /** Disconnects from Google Play. The client cannot be used afterwards. */
    public fun endConnection()
}

/** Creates an [AeBillingClient] on Google Play Billing. Uses the application context. */
public fun AeBillingClient(context: Context): AeBillingClient = PlayBillingClient(context)
