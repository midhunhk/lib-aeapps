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
@file:JvmName("Dialogs")

package com.ae.apps.lib.common.utils

import android.content.Context
import android.view.LayoutInflater
import androidx.annotation.LayoutRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog

/**
 * Shows a dialog with a title, a message and one button that closes it. Pass an Activity, not the
 * application context, and use an AppCompat theme.
 *
 * From Java: `Dialogs.showInfoDialog(activity, title, message)`.
 */
@JvmOverloads
public fun Context.showInfoDialog(
    @StringRes title: Int,
    @StringRes message: Int,
    @StringRes button: Int = android.R.string.ok
) {
    AlertDialog
        .Builder(this)
        .setCancelable(true)
        .setTitle(title)
        .setMessage(message)
        .setPositiveButton(button) { dialog, _ -> dialog.dismiss() }
        .show()
}

/**
 * Shows a dialog with a title, the layout [view] and an OK button that closes it. Pass an
 * Activity, not the application context, and use an AppCompat theme.
 *
 * From Java: `Dialogs.showCustomViewDialog(activity, view, title)`.
 */
public fun Context.showCustomViewDialog(@LayoutRes view: Int, @StringRes title: Int) {
    AlertDialog
        .Builder(this)
        .setView(LayoutInflater.from(this).inflate(view, null))
        .setTitle(title)
        .setCancelable(true)
        .setPositiveButton(android.R.string.ok) { dialog, _ -> dialog.dismiss() }
        .show()
}
