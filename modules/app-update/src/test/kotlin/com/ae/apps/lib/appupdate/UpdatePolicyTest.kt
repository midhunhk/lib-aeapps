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
package com.ae.apps.lib.appupdate

import com.ae.apps.lib.appupdate.UpdateType.FLEXIBLE
import com.ae.apps.lib.appupdate.UpdateType.IMMEDIATE
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class UpdatePolicyTest {
    private val both = setOf(FLEXIBLE, IMMEDIATE)

    @Test
    fun `a normal update is flexible`() {
        assertEquals(FLEXIBLE, UpdatePolicy().recommend(0, 10, both, null))
    }

    @Test
    fun `a high priority update is immediate when Play allows it`() {
        val policy = UpdatePolicy(immediatePriority = 4)
        assertEquals(IMMEDIATE, policy.recommend(4, null, both, null))
        assertEquals(FLEXIBLE, policy.recommend(4, null, setOf(FLEXIBLE), null))
        assertEquals(FLEXIBLE, policy.recommend(3, null, both, null))
    }

    @Test
    fun `an old update becomes immediate after immediateAfterDays`() {
        val policy = UpdatePolicy(immediatePriority = null, immediateAfterDays = 30)
        assertEquals(FLEXIBLE, policy.recommend(5, 29, both, null))
        assertEquals(IMMEDIATE, policy.recommend(0, 30, both, null))
        assertEquals(FLEXIBLE, policy.recommend(0, null, both, null))
    }

    @Test
    fun `a postponed update waits remindAfterDays, unless it is urgent`() {
        val policy = UpdatePolicy(remindAfterDays = 3)
        assertNull(policy.recommend(0, 1, both, daysSincePostponed = 2))
        assertEquals(FLEXIBLE, policy.recommend(0, 1, both, daysSincePostponed = 3))
        assertEquals(IMMEDIATE, policy.recommend(5, 1, both, daysSincePostponed = 0))
    }

    @Test
    fun `nothing is suggested when no allowed type fits`() {
        assertNull(UpdatePolicy().recommend(0, 1, setOf(IMMEDIATE), null))
        assertNull(UpdatePolicy().recommend(0, 1, emptySet(), null))
    }

    @Test
    fun `out of range settings are rejected`() {
        assertThrows<IllegalArgumentException> { UpdatePolicy(immediatePriority = 6) }
        assertThrows<IllegalArgumentException> { UpdatePolicy(immediateAfterDays = -1) }
        assertThrows<IllegalArgumentException> { UpdatePolicy(remindAfterDays = -1) }
    }
}
