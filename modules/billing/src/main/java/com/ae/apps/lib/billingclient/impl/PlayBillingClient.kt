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

import android.app.Activity
import android.content.Context
import android.util.Log
import com.ae.apps.lib.billingclient.AeBillingClient
import com.ae.apps.lib.billingclient.BillingError
import com.ae.apps.lib.billingclient.Product
import com.ae.apps.lib.billingclient.ProductsResult
import com.ae.apps.lib.billingclient.PurchaseResult
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClient.ProductType
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** [AeBillingClient] on the Play Billing library, for one-time consumable products. */
internal class PlayBillingClient(context: Context) :
    AeBillingClient,
    PurchasesUpdatedListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val results = Channel<PurchaseResult>(Channel.UNLIMITED)
    override val purchaseResults: Flow<PurchaseResult> = results.receiveAsFlow()

    private val client: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        // Reconnects when a call is made after the service disconnected
        .enableAutoServiceReconnection()
        .build()

    private val connectionMutex = Mutex()
    private val productDetails = ConcurrentHashMap<String, ProductDetails>()
    private val processor = PurchaseProcessor(consume = ::consume, emit = { results.trySend(it) })

    override suspend fun queryProducts(productIds: List<String>): ProductsResult {
        if (productIds.isEmpty()) return ProductsResult.Success(emptyList())
        val connection = connect()
        if (!connection.isOk) return connection.toProductsFailure()

        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                productIds.distinct().map { id ->
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(id)
                        .setProductType(ProductType.INAPP)
                        .build()
                }
            )
            .build()
        val (response, details) = suspendCancellableCoroutine { continuation ->
            client.queryProductDetailsAsync(params) { billingResult, result ->
                continuation.resume(billingResult.toResponse() to result.productDetailsList)
            }
        }
        if (!response.isOk) return response.toProductsFailure()

        details.forEach { productDetails[it.productId] = it }
        val found = productIds.mapNotNull { id ->
            details.firstOrNull { it.productId == id }?.toProduct()
        }
        val foundIds = found.map { it.id }.toSet()
        return ProductsResult.Success(found, productIds.filterNot { it in foundIds })
    }

    override suspend fun launchPurchase(activity: Activity, productId: String) {
        val details =
            productDetails[productId] ?: when (val query = queryProducts(listOf(productId))) {
                is ProductsResult.Failed -> {
                    results.send(
                        PurchaseResult.Failed(
                            query.error,
                            query.responseCode,
                            query.debugMessage,
                            listOf(productId)
                        )
                    )
                    return
                }

                is ProductsResult.Success -> productDetails[productId]
            }
        if (details?.oneTimePurchaseOfferDetails == null) {
            results.send(
                PurchaseResult.Failed(
                    BillingError.ITEM_UNAVAILABLE,
                    BillingResponseCode.ITEM_UNAVAILABLE,
                    "No one-time product $productId",
                    listOf(productId)
                )
            )
            return
        }

        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .apply { details.oneTimePurchaseOfferDetails?.offerToken?.let(::setOfferToken) }
            .build()
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .build()
        // Must be called on the main thread
        val response = withContext(Dispatchers.Main) {
            client.launchBillingFlow(activity, flowParams).toResponse()
        }
        when (response.code) {
            // The purchase result arrives in onPurchasesUpdated
            BillingResponseCode.OK -> Unit

            BillingResponseCode.USER_CANCELED -> results.send(PurchaseResult.Cancelled)

            // An earlier purchase of it was never consumed
            BillingResponseCode.ITEM_ALREADY_OWNED -> completePendingPurchases()

            else -> results.send(response.toFailure(listOf(productId)))
        }
    }

    override suspend fun completePendingPurchases() {
        val connection = connect()
        if (!connection.isOk) {
            Log.w(
                TAG,
                "Pending purchases not checked: ${connection.code} ${connection.debugMessage}"
            )
            return
        }
        val params = QueryPurchasesParams.newBuilder().setProductType(ProductType.INAPP).build()
        val (response, purchases) = suspendCancellableCoroutine { continuation ->
            client.queryPurchasesAsync(params) { billingResult, list ->
                continuation.resume(billingResult.toResponse() to list)
            }
        }
        if (!response.isOk) {
            Log.w(TAG, "Pending purchases not checked: ${response.code} ${response.debugMessage}")
            return
        }
        processor.process(purchases.map { it.toRecord() })
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: List<Purchase>?) {
        val response = billingResult.toResponse()
        when (response.code) {
            BillingResponseCode.OK -> scope.launch {
                processor.process(purchases.orEmpty().map { it.toRecord() })
            }

            BillingResponseCode.USER_CANCELED -> results.trySend(PurchaseResult.Cancelled)

            BillingResponseCode.ITEM_ALREADY_OWNED -> scope.launch { completePendingPurchases() }

            else -> results.trySend(
                response.toFailure(purchases.orEmpty().flatMap { it.products })
            )
        }
    }

    override fun endConnection() {
        scope.cancel()
        results.close()
        client.endConnection()
    }

    private suspend fun connect(): Response = connectionMutex.withLock {
        if (client.isReady) return@withLock Response(BillingResponseCode.OK)
        suspendCancellableCoroutine { continuation ->
            val resumed = AtomicBoolean(false)
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    if (resumed.compareAndSet(
                            false,
                            true
                        )
                    ) {
                        continuation.resume(billingResult.toResponse())
                    }
                }

                override fun onBillingServiceDisconnected() {
                    // Automatic service reconnection restores the connection on the next call
                }
            })
        }
    }

    private suspend fun consume(purchaseToken: String): Response =
        suspendCancellableCoroutine { continuation ->
            val params = ConsumeParams.newBuilder().setPurchaseToken(purchaseToken).build()
            client.consumeAsync(params) { billingResult, _ ->
                continuation.resume(billingResult.toResponse())
            }
        }

    private companion object {
        const val TAG = "AeBillingClient"
    }
}

private fun BillingResult.toResponse() = Response(responseCode, debugMessage)

private fun Response.toProductsFailure() =
    ProductsResult.Failed(billingErrorFor(code), code, debugMessage)

private fun Purchase.toRecord() = PurchaseRecord(
    productIds = products,
    state = when (purchaseState) {
        Purchase.PurchaseState.PURCHASED -> PurchaseRecord.State.PURCHASED
        Purchase.PurchaseState.PENDING -> PurchaseRecord.State.PENDING
        else -> PurchaseRecord.State.UNSPECIFIED
    },
    purchaseToken = purchaseToken,
    orderId = orderId,
    quantity = quantity
)

/** `null` for products that are not one-time products. */
private fun ProductDetails.toProduct(): Product? {
    val offer = oneTimePurchaseOfferDetails ?: return null
    return Product(
        id = productId,
        title = title,
        name = name,
        description = description,
        formattedPrice = offer.formattedPrice,
        priceAmountMicros = offer.priceAmountMicros,
        priceCurrencyCode = offer.priceCurrencyCode
    )
}
