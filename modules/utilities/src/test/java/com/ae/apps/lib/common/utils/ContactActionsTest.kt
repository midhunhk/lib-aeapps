package com.ae.apps.lib.common.utils

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.provider.ContactsContract
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.anyInt
import org.mockito.ArgumentMatchers.anyLong
import org.mockito.ArgumentMatchers.anyString
import org.mockito.ArgumentMatchers.eq
import org.mockito.Mockito.doThrow
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockConstruction
import org.mockito.Mockito.mockStatic
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.`when`

class ContactActionsTest {

    private val activity = mock(Activity::class.java)

    @ParameterizedTest
    @ValueSource(strings = ["", "   "])
    fun blankNumbersStartNothing(number: String) {
        val context = mock(Context::class.java)

        assertEquals(ContactActionResult.INVALID, context.dialNumber(number))
        assertEquals(ContactActionResult.INVALID, context.callNumber(number))
        assertEquals(ContactActionResult.INVALID, context.textNumber(number))
        verifyNoInteractions(context)
    }

    @Test
    fun negativeIdsStartNothing() {
        val context = mock(Context::class.java)

        assertEquals(ContactActionResult.INVALID, context.showContact(-1))
        assertEquals(ContactActionResult.INVALID, context.openContactData(-1))
        verifyNoInteractions(context)
    }

    @Test
    fun dialling_usesTheDialerAndNeedsNoPermission() {
        mockConstruction(Intent::class.java).use { intents ->
            assertEquals(ContactActionResult.STARTED, activity.dialNumber("+1 555 0100"))

            verify(activity).startActivity(intents.constructed().single())
            verify(activity, never()).checkSelfPermission(anyString())
        }
    }

    @Test
    fun calling_withoutThePermission_startsNothing() {
        `when`(activity.checkSelfPermission(Manifest.permission.CALL_PHONE))
            .thenReturn(PackageManager.PERMISSION_DENIED)

        assertEquals(ContactActionResult.NOT_PERMITTED, activity.callNumber("5550100"))
        verify(activity, never()).startActivity(any(Intent::class.java))
    }

    @Test
    fun calling_withThePermission_startsTheCall() {
        `when`(activity.checkSelfPermission(Manifest.permission.CALL_PHONE))
            .thenReturn(PackageManager.PERMISSION_GRANTED)

        assertEquals(ContactActionResult.STARTED, activity.callNumber("5550100"))
        verify(activity).startActivity(any(Intent::class.java))
    }

    @Test
    fun calling_whenThePermissionIsRevokedMeanwhile_isReported() {
        `when`(activity.checkSelfPermission(Manifest.permission.CALL_PHONE))
            .thenReturn(PackageManager.PERMISSION_GRANTED)
        doThrow(SecurityException()).`when`(activity).startActivity(any(Intent::class.java))

        assertEquals(ContactActionResult.NOT_PERMITTED, activity.callNumber("5550100"))
    }

    @Test
    fun texting_startsTheMessagingApp() {
        assertEquals(ContactActionResult.STARTED, activity.textNumber("5550100"))
        verify(activity).startActivity(any(Intent::class.java))
    }

    @Test
    fun contacts_areOpenedById() {
        mockStatic(ContentUris::class.java).use { contentUris ->
            contentUris.`when`<Uri> { ContentUris.withAppendedId(any(), anyLong()) }
                .thenReturn(mock(Uri::class.java))

            assertEquals(ContactActionResult.STARTED, activity.showContact(42))
            assertEquals(ContactActionResult.STARTED, activity.openContactData(7))

            // The id is appended as a number, never as text
            contentUris.verify {
                ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, 42)
            }
            contentUris.verify { ContentUris.withAppendedId(ContactsContract.Data.CONTENT_URI, 7) }
        }
    }

    @Test
    fun noAppIsReportedInsteadOfThrown() {
        doThrow(ActivityNotFoundException()).`when`(activity).startActivity(any(Intent::class.java))

        assertEquals(ContactActionResult.NO_APP, activity.dialNumber("5550100"))
        assertEquals(ContactActionResult.NO_APP, activity.textNumber("5550100"))
        mockStatic(ContentUris::class.java).use { contentUris ->
            contentUris.`when`<Uri> { ContentUris.withAppendedId(any(), anyLong()) }
                .thenReturn(mock(Uri::class.java))
            assertEquals(ContactActionResult.NO_APP, activity.showContact(42))
        }
    }

    @Test
    fun fromOutsideAnActivity_startsInANewTask() {
        val context = mock(Context::class.java)
        mockConstruction(Intent::class.java).use { intents ->
            context.dialNumber("5550100")

            verify(intents.constructed().single()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    @Test
    fun fromAnActivity_staysInItsTask() {
        mockConstruction(Intent::class.java).use { intents ->
            activity.dialNumber("5550100")

            verify(intents.constructed().single(), never()).addFlags(anyInt())
        }
    }

    private fun withWhatsAppContact(dataId: Long?): ContentResolver {
        `when`(activity.checkSelfPermission(Manifest.permission.READ_CONTACTS))
            .thenReturn(PackageManager.PERMISSION_GRANTED)
        val cursor = mock(Cursor::class.java)
        `when`(cursor.moveToFirst()).thenReturn(dataId != null)
        `when`(cursor.getLong(0)).thenReturn(dataId ?: 0)
        val resolver = mock(ContentResolver::class.java)
        `when`(resolver.query(any(), any(), anyString(), any(), any())).thenReturn(cursor)
        `when`(activity.contentResolver).thenReturn(resolver)
        return resolver
    }

    @Test
    fun whatsApp_withoutContactsPermission_startsNothing() {
        `when`(activity.checkSelfPermission(Manifest.permission.READ_CONTACTS))
            .thenReturn(PackageManager.PERMISSION_DENIED)

        assertEquals(ContactActionResult.NOT_PERMITTED, activity.openWhatsAppChat("+1 555 0100"))
        verify(activity, never()).startActivity(any(Intent::class.java))
    }

    @Test
    fun whatsApp_looksUpTheNormalizedNumberAndOpensItsChat() {
        val resolver = withWhatsAppContact(dataId = 9)
        mockStatic(ContentUris::class.java).use { contentUris ->
            contentUris.`when`<Uri> { ContentUris.withAppendedId(any(), anyLong()) }
                .thenReturn(mock(Uri::class.java))

            assertEquals(ContactActionResult.STARTED, activity.openWhatsAppChat("+1 (555) 0100"))

            verify(
                resolver
            ).query(any(), any(), anyString(), eq(arrayOf("15550100@s.whatsapp.net")), any())
            contentUris.verify { ContentUris.withAppendedId(ContactsContract.Data.CONTENT_URI, 9) }
        }
    }

    @Test
    fun whatsApp_withoutAMatchingContact_isInvalid() {
        withWhatsAppContact(dataId = null)

        assertEquals(ContactActionResult.INVALID, activity.openWhatsAppChat("+1 555 0100"))
        assertEquals(ContactActionResult.INVALID, activity.openWhatsAppChat("  "))
        verify(activity, never()).startActivity(any(Intent::class.java))
    }
}
