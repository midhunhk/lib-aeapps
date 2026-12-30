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
import com.ae.apps.lib.billingclient.BillingError
import com.ae.apps.lib.billingclient.ProductsResult
import com.ae.apps.lib.billingclient.PurchaseResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock

class FakeBillingClientTest {

    private val activity = mock<Activity>()
    private val small = testProduct("tip_small")
    private val billing = FakeBillingClient(listOf(small))

    @Test
    fun `queryProducts returns known products and lists the rest as unavailable`() = runTest {
        assertEquals(
            ProductsResult.Success(listOf(small), listOf("tip_huge")),
            billing.queryProducts(listOf("tip_small", "tip_huge"))
        )
    }

    @Test
    fun `a purchase completes by default and is recorded`() = runTest {
        billing.launchPurchase(activity, "tip_small")

        val result = billing.purchaseResults.first()
        assertTrue(result is PurchaseResult.Completed)
        assertEquals(listOf("tip_small"), (result as PurchaseResult.Completed).productIds)
        assertEquals(listOf("tip_small"), billing.launchedProductIds)
    }

    @Test
    fun `the purchase outcome can be set`() = runTest {
        billing.purchaseOutcome = { PurchaseResult.Cancelled }
        billing.launchPurchase(activity, "tip_small")

        assertEquals(PurchaseResult.Cancelled, billing.purchaseResults.first())
    }

    @Test
    fun `an unknown product and a set error fail`() = runTest {
        billing.launchPurchase(activity, "tip_huge")
        billing.error = BillingError.NETWORK_ERROR
        billing.launchPurchase(activity, "tip_small")

        val results = billing.purchaseResults.take(2).toList().map {
            (it as PurchaseResult.Failed).error
        }
        assertEquals(listOf(BillingError.ITEM_UNAVAILABLE, BillingError.NETWORK_ERROR), results)
        assertTrue(billing.queryProducts(listOf("tip_small")) is ProductsResult.Failed)
    }

    @Test
    fun `completePendingPurchases delivers the queued results once`() = runTest {
        val settled = PurchaseResult.Completed(listOf("tip_small"), 1, null, "t1")
        billing.pendingCompletions += settled
        billing.completePendingPurchases()
        billing.completePendingPurchases()
        billing.endConnection()

        assertEquals(listOf(settled), billing.purchaseResults.toList())
        assertTrue(billing.connectionEnded)
    }
}
