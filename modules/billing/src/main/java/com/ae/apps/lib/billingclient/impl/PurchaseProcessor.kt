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
package com.ae.apps.lib.billingclient.impl

import com.ae.apps.lib.billingclient.BillingError
import com.ae.apps.lib.billingclient.PurchaseResult
import com.android.billingclient.api.BillingClient.BillingResponseCode
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** The parts of a Play `Purchase` that decide what happens to it. */
internal data class PurchaseRecord(
    val productIds: List<String>,
    val state: State,
    val purchaseToken: String,
    val orderId: String? = null,
    val quantity: Int = 1
) {
    enum class State { PURCHASED, PENDING, UNSPECIFIED }
}

/** A Play `BillingResult`, without the Play type. */
internal data class Response(val code: Int, val debugMessage: String? = null) {
    val isOk: Boolean get() = code == BillingResponseCode.OK
}

/**
 * Consumes purchased products and reports each purchase once.
 *
 * Purchases can reach it twice, from the purchase listener and from a query on start, so it
 * remembers the tokens it has consumed and the pending purchases it has reported.
 */
internal class PurchaseProcessor(
    private val consume: suspend (purchaseToken: String) -> Response,
    private val emit: (PurchaseResult) -> Unit
) {
    private val mutex = Mutex()
    private val consumedTokens = mutableSetOf<String>()
    private val reportedPendingTokens = mutableSetOf<String>()

    suspend fun process(purchases: List<PurchaseRecord>): Unit = mutex.withLock {
        for (purchase in purchases) {
            when (purchase.state) {
                PurchaseRecord.State.PURCHASED -> complete(purchase)

                PurchaseRecord.State.PENDING -> {
                    if (reportedPendingTokens.add(purchase.purchaseToken)) {
                        emit(PurchaseResult.Pending(purchase.productIds, purchase.purchaseToken))
                    }
                }

                // Not a purchase the app should act on
                PurchaseRecord.State.UNSPECIFIED -> Unit
            }
        }
    }

    private suspend fun complete(purchase: PurchaseRecord) {
        if (purchase.purchaseToken in consumedTokens) return
        val response = consume(purchase.purchaseToken)
        when {
            response.isOk -> {
                consumedTokens += purchase.purchaseToken
                emit(
                    PurchaseResult.Completed(
                        productIds = purchase.productIds,
                        quantity = purchase.quantity,
                        orderId = purchase.orderId,
                        purchaseToken = purchase.purchaseToken
                    )
                )
            }

            // Consumed already, for example by another client instance
            response.code == BillingResponseCode.ITEM_NOT_OWNED ->
                consumedTokens +=
                    purchase.purchaseToken

            // Left unconsumed; completePendingPurchases tries again
            else -> emit(response.toFailure(purchase.productIds))
        }
    }
}

internal fun Response.toFailure(productIds: List<String> = emptyList()): PurchaseResult.Failed =
    PurchaseResult.Failed(billingErrorFor(code), code, debugMessage, productIds)

internal fun billingErrorFor(responseCode: Int): BillingError = when (responseCode) {
    BillingResponseCode.SERVICE_TIMEOUT,
    BillingResponseCode.SERVICE_DISCONNECTED,
    BillingResponseCode.SERVICE_UNAVAILABLE -> BillingError.SERVICE_UNAVAILABLE

    BillingResponseCode.BILLING_UNAVAILABLE,
    BillingResponseCode.FEATURE_NOT_SUPPORTED -> BillingError.BILLING_UNAVAILABLE

    BillingResponseCode.NETWORK_ERROR -> BillingError.NETWORK_ERROR

    BillingResponseCode.ITEM_UNAVAILABLE -> BillingError.ITEM_UNAVAILABLE

    BillingResponseCode.DEVELOPER_ERROR -> BillingError.DEVELOPER_ERROR

    else -> BillingError.ERROR
}
