package com.ae.apps.lib.common.utils

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.anyString
import org.mockito.ArgumentMatchers.nullable
import org.mockito.MockedStatic
import org.mockito.Mockito.doThrow
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockStatic
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions

class WebPagesTest {

    // Framework stubs return null from Uri.parse in JVM tests, which toUri() rejects
    private lateinit var uris: MockedStatic<Uri>

    @BeforeEach
    fun stubUriParsing() {
        uris = mockStatic(Uri::class.java)
        uris.`when`<Uri> { Uri.parse(anyString()) }.thenReturn(mock(Uri::class.java))
    }

    @AfterEach
    fun releaseUriParsing() {
        uris.close()
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "https://github.com/midhunhk/lib-aeapps",
            "http://example.com",
            "HTTPS://EXAMPLE.COM/path?q=1#top",
            "  https://example.com  "
        ]
    )
    fun webAddressesAreAccepted(url: String) {
        assertTrue(isWebAddress(url), url)
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            "intent://scan/#Intent;scheme=zxing;package=com.example;end",
            "file:///data/data/com.example/shared_prefs/prefs.xml",
            "content://com.example.provider/secrets",
            "javascript:alert(1)",
            "market://details?id=com.example",
            "tel:5550100",
            "mailto:someone@example.com",
            "ftp://example.com/file",
            "example.com",
            "/relative/path",
            "https://",
            "https:///no-host",
            "http://exa mple.com",
            "",
            "   "
        ]
    )
    fun otherLinksAreRefused(url: String) {
        assertFalse(isWebAddress(url), url)
    }

    @Test
    fun nullIsNotAWebAddress() {
        assertFalse(isWebAddress(null))
    }

    @Test
    fun refusedLinksStartNothing() {
        val context = mock(Context::class.java)

        val result = context.openWebPage("intent://scan/#Intent;scheme=zxing;end")

        assertEquals(OpenWebPageResult.NOT_A_WEB_ADDRESS, result)
        verifyNoInteractions(context)
    }

    @Test
    fun webAddressesStartABrowser() {
        val activity = mock(Activity::class.java)

        val result = activity.openWebPage("https://example.com")

        assertEquals(OpenWebPageResult.OPENED, result)
        verify(activity).startActivity(any(Intent::class.java))
    }

    @Test
    fun noBrowserIsReportedInsteadOfThrown() {
        val activity = mock(Activity::class.java)
        doThrow(ActivityNotFoundException()).`when`(activity).startActivity(any(Intent::class.java))

        assertEquals(OpenWebPageResult.NO_BROWSER, activity.openWebPage("https://example.com"))
    }

    @Test
    fun customTabsStartABrowser() {
        val activity = mock(Activity::class.java)

        val result = activity.openWebPage("https://example.com", useCustomTabs = true)

        assertEquals(OpenWebPageResult.OPENED, result)
        verify(activity).startActivity(any(Intent::class.java), nullable(Bundle::class.java))
        verify(activity, never()).startActivity(any(Intent::class.java))
    }

    @Test
    fun customTabsWithNoBrowserIsReportedInsteadOfThrown() {
        val activity = mock(Activity::class.java)
        doThrow(ActivityNotFoundException())
            .`when`(activity)
            .startActivity(any(Intent::class.java), nullable(Bundle::class.java))

        val result = activity.openWebPage("https://example.com", useCustomTabs = true)

        assertEquals(OpenWebPageResult.NO_BROWSER, result)
    }
}
