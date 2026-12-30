package com.ae.apps.lib.common.utils

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

class PackagesTest {
    private val packageManager = mock(PackageManager::class.java)
    private val context =
        mock(Context::class.java).also {
            `when`(it.packageManager).thenReturn(packageManager)
            `when`(it.packageName).thenReturn("com.example.self")
        }

    private fun installed(firstInstall: Long, lastUpdate: Long) {
        val info =
            PackageInfo().apply {
                firstInstallTime = firstInstall
                lastUpdateTime = lastUpdate
            }
        `when`(packageManager.getPackageInfo("com.example.self", 0)).thenReturn(info)
    }

    @Test
    fun anAppThatWasNeverUpdatedIsAFirstInstall() {
        installed(firstInstall = 1000, lastUpdate = 1000)
        assertTrue(context.isFirstInstall())
    }

    @Test
    fun anUpdatedAppIsNotAFirstInstall() {
        installed(firstInstall = 1000, lastUpdate = 2000)
        assertFalse(context.isFirstInstall())
    }

    @Test
    fun unreadablePackageInformationIsNotAFirstInstall() {
        `when`(packageManager.getPackageInfo("com.example.self", 0))
            .thenThrow(PackageManager.NameNotFoundException())
        assertFalse(context.isFirstInstall())
    }

    @Test
    fun installedPackagesAreFound() {
        `when`(packageManager.getPackageInfo("com.example.installed", 0)).thenReturn(PackageInfo())
        `when`(packageManager.getPackageInfo("com.example.missing", 0))
            .thenThrow(PackageManager.NameNotFoundException())

        assertTrue(context.isPackageInstalled("com.example.installed"))
        assertFalse(context.isPackageInstalled("com.example.missing"))
    }
}
