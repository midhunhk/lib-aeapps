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
import com.ae.apps.lib.billingclient.BillingError
import com.ae.apps.lib.billingclient.PurchaseResult
import com.ae.apps.lib.testing.FakeBillingClient
import com.ae.apps.lib.testing.testProduct
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock

@OptIn(ExperimentalCoroutinesApi::class)
class TipJarTest {

    private val activity = mock<Activity>()
    private val small = testProduct("tip_small", "Small tip")
    private val large = testProduct("tip_large", "Large tip", formattedPrice = "$4.99")
    private val billing = FakeBillingClient(listOf(large, small))

    private fun TestScope.tipJar(): TipJar =
        TipJar(billing, listOf("tip_small", "tip_large"), backgroundScope).also {
            runCurrent()
        }

    @Test
    fun `loads the tips in the order of the ids`() = runTest {
        val state = tipJar().state.value

        assertEquals(false, state.loading)
        assertEquals(listOf(small, large), state.tips)
        assertNull(state.unavailable)
    }

    @Test
    fun `reports when tips cannot be loaded and loads them on retry`() = runTest {
        billing.error = BillingError.BILLING_UNAVAILABLE
        val tipJar = tipJar()
        assertEquals(BillingError.BILLING_UNAVAILABLE, tipJar.state.value.unavailable)

        billing.error = null
        tipJar.loadTips()
        runCurrent()
        assertEquals(listOf(small, large), tipJar.state.value.tips)
        assertNull(tipJar.state.value.unavailable)
    }

    @Test
    fun `reports when Google Play has none of the tips and loads them on retry`() = runTest {
        billing.products = emptyList()
        val tipJar = tipJar()
        assertEquals(false, tipJar.state.value.loading)
        assertEquals(BillingError.ITEM_UNAVAILABLE, tipJar.state.value.unavailable)

        billing.products = listOf(small)
        tipJar.loadTips()
        runCurrent()
        assertEquals(listOf(small), tipJar.state.value.tips)
        assertNull(tipJar.state.value.unavailable)
    }

    @Test
    fun `a completed tip thanks the user`() = runTest {
        val tipJar = tipJar()
        tipJar.tip(activity, "tip_small")
        runCurrent()

        assertEquals(listOf("tip_small"), billing.launchedProductIds)
        assertEquals(TipJarMessage.Thanks(listOf("tip_small")), tipJar.state.value.message)
    }

    @Test
    fun `pending, cancelled and failed tips each show differently`() = runTest {
        val tipJar = tipJar()

        billing.purchaseOutcome = { PurchaseResult.Pending(listOf(it), "t1") }
        tipJar.tip(activity, "tip_small")
        runCurrent()
        assertEquals(TipJarMessage.Pending, tipJar.state.value.message)

        billing.purchaseOutcome = { PurchaseResult.Cancelled }
        tipJar.tip(activity, "tip_small")
        runCurrent()
        assertNull(tipJar.state.value.message)

        billing.purchaseOutcome = { PurchaseResult.Failed(BillingError.NETWORK_ERROR, 12) }
        tipJar.tip(activity, "tip_small")
        runCurrent()
        assertEquals(TipJarMessage.Failed(BillingError.NETWORK_ERROR), tipJar.state.value.message)
    }

    @Test
    fun `a pending tip that settled is thanked when pending tips complete`() = runTest {
        val tipJar = tipJar()
        billing.pendingCompletions += PurchaseResult.Completed(listOf("tip_large"), 1, null, "t1")
        tipJar.completePendingTips()
        runCurrent()

        assertEquals(TipJarMessage.Thanks(listOf("tip_large")), tipJar.state.value.message)

        tipJar.clearMessage()
        assertNull(tipJar.state.value.message)
    }
}
