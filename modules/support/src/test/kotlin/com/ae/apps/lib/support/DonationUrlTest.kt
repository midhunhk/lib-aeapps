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
package com.ae.apps.lib.support

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DonationUrlTest {

    @Test
    fun `https addresses with a host are accepted`() {
        assertTrue(isDonationUrl("https://liberapay.com/example"))
        assertTrue(isDonationUrl(" HTTPS://ko-fi.com/example "))
    }

    @Test
    fun `other addresses are refused`() {
        assertFalse(isDonationUrl(null))
        assertFalse(isDonationUrl(""))
        assertFalse(isDonationUrl("http://liberapay.com/example"))
        assertFalse(isDonationUrl("intent://pay#Intent;end"))
        assertFalse(isDonationUrl("javascript:alert(1)"))
        assertFalse(isDonationUrl("https:///no-host"))
        assertFalse(isDonationUrl("not a url"))
    }
}
