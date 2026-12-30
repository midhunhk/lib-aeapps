package com.ae.apps.lib.common.utils.intents

import android.content.Intent
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.anyString
import org.mockito.ArgumentMatchers.eq
import org.mockito.Mockito.mockConstruction
import org.mockito.Mockito.never
import org.mockito.Mockito.verify

class IntentsTest {
    @Test
    fun emailRecipientsGoInAnArray_andNoTypeIsSet() {
        mockConstruction(Intent::class.java).use { intents ->
            emailIntent(listOf("one@example.com", "two@example.com"), "Hello", "Message")

            val intent = intents.constructed().single()
            verify(
                intent
            ).putExtra(eq(Intent.EXTRA_EMAIL), eq(arrayOf("one@example.com", "two@example.com")))
            verify(intent).putExtra(Intent.EXTRA_SUBJECT, "Hello")
            verify(intent).putExtra(Intent.EXTRA_TEXT, "Message")
            // A type would clear the mailto: data
            verify(intent, never()).setType(anyString())
            verify(intent, never()).setDataAndType(any(), anyString())
        }
    }

    @Test
    fun emailWithoutRecipientsOrBody_addsNeither() {
        mockConstruction(Intent::class.java).use { intents ->
            emailIntent(subject = "Hello")

            val intent = intents.constructed().single()
            verify(intent, never()).putExtra(eq(Intent.EXTRA_EMAIL), any<Array<String>>())
            verify(intent, never()).putExtra(eq(Intent.EXTRA_TEXT), anyString())
        }
    }

    @Test
    fun sharedTextIsPlainText() {
        mockConstruction(Intent::class.java).use { intents ->
            shareTextIntent("Try this app", subject = "An app")

            val intent = intents.constructed().single()
            verify(intent).setType("text/plain")
            verify(intent).putExtra(Intent.EXTRA_TEXT, "Try this app")
            verify(intent).putExtra(Intent.EXTRA_SUBJECT, "An app")
            verify(intent, never()).putExtra(eq(Intent.EXTRA_TITLE), anyString())
        }
    }
}
