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

/**
 * A one-time product from Google Play.
 *
 * @property id the product id set in the Play Console
 * @property title the title shown by Play, which may include the app name
 * @property name the product name without the app name
 * @property formattedPrice the price in the user's currency, ready to show, for example "€1.99"
 * @property priceAmountMicros the price in millionths of the currency unit
 * @property priceCurrencyCode the ISO 4217 currency code, for example "EUR"
 */
public data class Product(
    val id: String,
    val title: String,
    val name: String,
    val description: String,
    val formattedPrice: String,
    val priceAmountMicros: Long,
    val priceCurrencyCode: String
)

/** The result of [AeBillingClient.queryProducts]. */
public sealed interface ProductsResult {
    /**
     * @property products the products found, in the order they were asked for
     * @property unavailableProductIds the ids Google Play returned no one-time product for
     */
    public data class Success(
        val products: List<Product>,
        val unavailableProductIds: List<String> = emptyList()
    ) : ProductsResult

    /** Google Play could not be reached or refused the query. */
    public data class Failed(
        val error: BillingError,
        val responseCode: Int,
        val debugMessage: String? = null
    ) : ProductsResult
}

/** How a purchase ended. */
public sealed interface PurchaseResult {
    /**
     * The purchase succeeded and has been consumed, so the product can be bought again.
     *
     * @property orderId Google Play's order id, shown in the user's receipt; `null` for test
     *   purchases made with a license tester's test card in some cases
     */
    public data class Completed(
        val productIds: List<String>,
        val quantity: Int,
        val orderId: String?,
        val purchaseToken: String
    ) : PurchaseResult

    /**
     * The user chose a payment method that completes later, such as cash at a store. Nothing has
     * been charged yet. When the payment settles the purchase completes with [Completed]; if it
     * is never paid, Google Play cancels it.
     */
    public data class Pending(val productIds: List<String>, val purchaseToken: String) :
        PurchaseResult

    /** The user closed the purchase screen. */
    public data object Cancelled : PurchaseResult

    /**
     * The purchase could not be made or completed.
     *
     * @property productIds the products concerned, when known; empty when the purchase screen
     *   could not be opened
     * @property responseCode Google Play's `BillingResponseCode`, for logs
     */
    public data class Failed(
        val error: BillingError,
        val responseCode: Int,
        val debugMessage: String? = null,
        val productIds: List<String> = emptyList()
    ) : PurchaseResult
}

/** Why a billing call failed, grouped by what the app can tell the user. */
public enum class BillingError {
    /** Google Play's billing service is not responding or was disconnected; try again later. */
    SERVICE_UNAVAILABLE,

    /** Billing is not available on this device or account, for example no Play Store. */
    BILLING_UNAVAILABLE,

    /** No network connection. */
    NETWORK_ERROR,

    /** The product is not available for purchase. */
    ITEM_UNAVAILABLE,

    /** The app called billing incorrectly, for example with a product id not in the Play Console. */
    DEVELOPER_ERROR,

    /** Any other error reported by Google Play. */
    ERROR
}
