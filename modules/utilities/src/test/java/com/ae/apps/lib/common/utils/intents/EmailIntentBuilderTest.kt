package com.ae.apps.lib.common.utils.intents

import android.content.Intent
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.anyString
import org.mockito.ArgumentMatchers.eq
import org.mockito.Mockito.mockConstruction
import org.mockito.Mockito.never
import org.mockito.Mockito.verify

class EmailIntentBuilderTest {

    @Test
    fun recipientsGoInAnArray_andNoTypeIsSet() {
        mockConstruction(Intent::class.java).use { intents ->
            EmailIntentBuilder()
                .to("one@example.com", "two@example.com")
                .subject("Hello")
                .body("Message")
                .get()

            val intent = intents.constructed().single()
            verify(intent).putExtra(
                eq(Intent.EXTRA_EMAIL),
                eq(arrayOf("one@example.com", "two@example.com"))
            )
            verify(intent).putExtra(Intent.EXTRA_SUBJECT, "Hello")
            verify(intent).putExtra(Intent.EXTRA_TEXT, "Message")
            // A type would clear the mailto: data
            verify(intent, never()).setType(anyString())
            verify(intent, never()).setDataAndType(org.mockito.ArgumentMatchers.any(), anyString())
        }
    }

    @Test
    fun withoutRecipients_noEmailExtraIsAdded() {
        mockConstruction(Intent::class.java).use { intents ->
            EmailIntentBuilder().subject("Hello").get()

            verify(intents.constructed().single(), never())
                .putExtra(eq(Intent.EXTRA_EMAIL), org.mockito.ArgumentMatchers.any<Array<String>>())
        }
    }
}
