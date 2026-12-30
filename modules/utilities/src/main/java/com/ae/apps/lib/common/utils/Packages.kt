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
@file:JvmName("Packages")

package com.ae.apps.lib.common.utils

import android.content.Context
import android.content.pm.PackageManager

/**
 * Whether this app is running for the first time since it was installed, that is, it has not been
 * updated since. Returns `false` if the package information cannot be read.
 *
 * From Java: `Packages.isFirstInstall(context)`.
 */
public fun Context.isFirstInstall(): Boolean = try {
    val info = packageManager.getPackageInfo(packageName, 0)
    info.firstInstallTime == info.lastUpdateTime
} catch (e: PackageManager.NameNotFoundException) {
    false
}

/**
 * Whether the app with [packageName] is installed. From Android 11, the calling app must list the
 * package in a `<queries>` element of its manifest, or this returns `false`.
 *
 * From Java: `Packages.isPackageInstalled(context, packageName)`.
 */
public fun Context.isPackageInstalled(packageName: String): Boolean = try {
    packageManager.getPackageInfo(packageName, 0)
    true
} catch (e: PackageManager.NameNotFoundException) {
    false
}
