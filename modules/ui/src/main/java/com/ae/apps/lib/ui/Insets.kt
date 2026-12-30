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
@file:JvmName("Insets")

package com.ae.apps.lib.ui

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/**
 * Pads this view so its content stays clear of the system bars and display cutout on screens
 * drawn edge-to-edge (the default for apps targeting Android 15 and later). The view's own
 * padding is kept and the insets are added to it.
 *
 * Typically a toolbar takes the top inset and the bottom-most view, or the root, the bottom one.
 *
 * @param top add the status bar and cutout height at the top
 * @param bottom add the navigation bar height, or the keyboard height while it is shown, at the
 *   bottom
 * @param sides add the left and right insets, for landscape with side navigation or cutouts
 */
@JvmOverloads
public fun View.applySystemBarInsets(
    top: Boolean = false,
    bottom: Boolean = false,
    sides: Boolean = true
) {
    val initialLeft = paddingLeft
    val initialTop = paddingTop
    val initialRight = paddingRight
    val initialBottom = paddingBottom
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, windowInsets ->
        val bars = windowInsets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        )
        val keyboard = windowInsets.getInsets(WindowInsetsCompat.Type.ime())
        view.setPadding(
            initialLeft + if (sides) bars.left else 0,
            initialTop + if (top) bars.top else 0,
            initialRight + if (sides) bars.right else 0,
            initialBottom + if (bottom) maxOf(bars.bottom, keyboard.bottom) else 0
        )
        windowInsets
    }
    ViewCompat.requestApplyInsets(this)
}
