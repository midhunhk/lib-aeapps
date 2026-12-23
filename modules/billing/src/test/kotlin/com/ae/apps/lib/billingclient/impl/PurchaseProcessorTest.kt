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
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PurchaseProcessorTest {

    private val emitted = mutableListOf<PurchaseResult>()
    private val consumed = mutableListOf<String>()
    private var consumeResponse = Response(BillingResponseCode.OK)

    private val processor = PurchaseProcessor(
        consume = { token ->
            consumed += token
            consumeResponse
        },
        emit = { emitted += it }
    )

    private fun purchased(token: String) =
        PurchaseRecord(listOf("tip_small"), PurchaseRecord.State.PURCHASED, token, "GPA.1", 1)

    private fun pending(token: String) =
        PurchaseRecord(listOf("tip_small"), PurchaseRecord.State.PENDING, token)

    @Test
    fun `a purchased product is consumed and completed`() = runTest {
        processor.process(listOf(purchased("t1")))

        assertEquals(listOf("t1"), consumed)
        assertEquals(
            listOf(PurchaseResult.Completed(listOf("tip_small"), 1, "GPA.1", "t1")),
            emitted
        )
    }

    @Test
    fun `a purchase seen twice is consumed and reported once`() = runTest {
        processor.process(listOf(purchased("t1")))
        processor.process(listOf(purchased("t1")))

        assertEquals(listOf("t1"), consumed)
        assertEquals(1, emitted.size)
    }

    @Test
    fun `a pending purchase is reported once and not consumed`() = runTest {
        processor.process(listOf(pending("t1")))
        processor.process(listOf(pending("t1")))

        assertEquals(emptyList<String>(), consumed)
        assertEquals(listOf(PurchaseResult.Pending(listOf("tip_small"), "t1")), emitted)
    }

    @Test
    fun `a pending purchase completes when it settles`() = runTest {
        processor.process(listOf(pending("t1")))
        processor.process(listOf(purchased("t1")))

        assertEquals(listOf("t1"), consumed)
        assertEquals(
            PurchaseResult.Completed(listOf("tip_small"), 1, "GPA.1", "t1"),
            emitted.last()
        )
    }

    @Test
    fun `a failed consume is reported and retried on the next pass`() = runTest {
        consumeResponse = Response(BillingResponseCode.SERVICE_UNAVAILABLE, "down")
        processor.process(listOf(purchased("t1")))
        consumeResponse = Response(BillingResponseCode.OK)
        processor.process(listOf(purchased("t1")))

        assertEquals(listOf("t1", "t1"), consumed)
        assertEquals(
            PurchaseResult.Failed(
                BillingError.SERVICE_UNAVAILABLE,
                BillingResponseCode.SERVICE_UNAVAILABLE,
                "down",
                listOf("tip_small")
            ),
            emitted.first()
        )
        assertEquals(
            PurchaseResult.Completed(listOf("tip_small"), 1, "GPA.1", "t1"),
            emitted.last()
        )
    }

    @Test
    fun `a purchase consumed elsewhere is not reported`() = runTest {
        consumeResponse = Response(BillingResponseCode.ITEM_NOT_OWNED)
        processor.process(listOf(purchased("t1")))

        assertEquals(emptyList<PurchaseResult>(), emitted)
    }

    @Test
    fun `an unspecified purchase is ignored`() = runTest {
        processor.process(
            listOf(PurchaseRecord(listOf("tip_small"), PurchaseRecord.State.UNSPECIFIED, "t1"))
        )

        assertEquals(emptyList<String>(), consumed)
        assertEquals(emptyList<PurchaseResult>(), emitted)
    }

    @Test
    fun `response codes map to billing errors`() {
        assertEquals(
            BillingError.SERVICE_UNAVAILABLE,
            billingErrorFor(BillingResponseCode.SERVICE_DISCONNECTED)
        )
        assertEquals(
            BillingError.SERVICE_UNAVAILABLE,
            billingErrorFor(BillingResponseCode.SERVICE_TIMEOUT)
        )
        assertEquals(
            BillingError.BILLING_UNAVAILABLE,
            billingErrorFor(BillingResponseCode.BILLING_UNAVAILABLE)
        )
        assertEquals(
            BillingError.BILLING_UNAVAILABLE,
            billingErrorFor(BillingResponseCode.FEATURE_NOT_SUPPORTED)
        )
        assertEquals(BillingError.NETWORK_ERROR, billingErrorFor(BillingResponseCode.NETWORK_ERROR))
        assertEquals(
            BillingError.ITEM_UNAVAILABLE,
            billingErrorFor(BillingResponseCode.ITEM_UNAVAILABLE)
        )
        assertEquals(
            BillingError.DEVELOPER_ERROR,
            billingErrorFor(BillingResponseCode.DEVELOPER_ERROR)
        )
        assertEquals(BillingError.ERROR, billingErrorFor(BillingResponseCode.ERROR))
    }
}
