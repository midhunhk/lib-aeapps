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
package com.ae.apps.lib.permissions

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PermissionRequesterTest {

    private val contacts = "android.permission.READ_CONTACTS"
    private val sms = "android.permission.READ_SMS"

    /** Stands in for the device: which permissions are granted, and where Android suggests a rationale. */
    private val granted = mutableSetOf<String>()
    private val rationale = mutableSetOf<String>()
    private val launched = mutableListOf<List<String>>()
    private val results = mutableListOf<PermissionResult>()

    private fun requester(vararg permissions: String) = PermissionRequester(
        permissions = permissions,
        isPermissionGranted = { it in granted },
        shouldShowRationale = { it in rationale },
        launch = { launched += it.toList() },
        callback = { results += it }
    )

    @Test
    fun `needs at least one permission`() {
        assertThrows(IllegalArgumentException::class.java) { requester() }
    }

    @Test
    fun `granted permissions are reported without asking`() {
        granted += contacts
        val requester = requester(contacts)

        requester.request()

        assertTrue(requester.isGranted())
        assertEquals(listOf(PermissionResult.Granted), results)
        assertTrue(launched.isEmpty())
    }

    @Test
    fun `asks only for the missing permissions`() {
        granted += contacts

        requester(contacts, sms).request()

        assertEquals(listOf(listOf(sms)), launched)
        assertTrue(results.isEmpty())
    }

    @Test
    fun `the user granting everything gives Granted`() {
        val requester = requester(contacts, sms)
        requester.request()

        granted += listOf(contacts, sms)
        requester.onLauncherResult(mapOf(contacts to true, sms to true))

        assertEquals(listOf(PermissionResult.Granted), results)
    }

    @Test
    fun `a denial that can be asked again`() {
        val requester = requester(contacts)
        // After a first denial Android suggests a rationale, so it will ask again
        rationale += contacts

        requester.onLauncherResult(mapOf(contacts to false))

        val denied = results.single() as PermissionResult.Denied
        assertEquals(listOf(contacts), denied.denied)
        assertTrue(denied.permanentlyDenied.isEmpty())
        assertTrue(denied.canAskAgain)
    }

    @Test
    fun `a denial without a rationale is permanent`() {
        val requester = requester(contacts, sms)
        granted += sms
        rationale += contacts

        requester.onLauncherResult(mapOf(contacts to false))

        assertEquals(PermissionResult.Denied(listOf(contacts), emptyList()), results.single())

        results.clear()
        rationale.clear()
        requester.onLauncherResult(mapOf(contacts to false))

        val denied = results.single() as PermissionResult.Denied
        assertEquals(listOf(contacts), denied.permanentlyDenied)
        assertFalse(denied.canAskAgain)
    }

    @Test
    fun `a cancelled dialog counts as denied`() {
        val requester = requester(contacts)
        rationale += contacts

        // The launcher returns an empty map when the request is cancelled
        requester.onLauncherResult(emptyMap())

        assertEquals(listOf(contacts), (results.single() as PermissionResult.Denied).denied)
    }

    @Test
    fun `the rationale is shown before asking, and asking waits for it`() {
        rationale += contacts
        val requester = requester(contacts)
        var proceed: Runnable? = null

        assertTrue(requester.shouldShowRationale())
        requester.request { proceed = it }

        assertTrue(launched.isEmpty())
        proceed!!.run()
        assertEquals(listOf(listOf(contacts)), launched)
    }

    @Test
    fun `without a rationale hook the dialog is shown straight away`() {
        rationale += contacts

        requester(contacts).request()

        assertEquals(listOf(listOf(contacts)), launched)
    }

    @Test
    fun `no rationale is needed for granted permissions`() {
        granted += contacts
        rationale += contacts

        assertFalse(requester(contacts).shouldShowRationale())
    }
}
