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
@file:JvmName("Views")

package com.ae.apps.lib.common.utils

import android.content.Context
import android.view.Gravity
import android.view.ViewGroup
import android.view.animation.Animation
import android.view.animation.AnimationUtils
import android.widget.FrameLayout
import androidx.annotation.AnimRes

/**
 * Loads the animation [animation] and sets it to start [startOffset] milliseconds after it is
 * started.
 *
 * From Java: `Views.loadAnimation(context, animation, startOffset)`.
 */
@JvmOverloads
public fun Context.loadAnimation(@AnimRes animation: Int, startOffset: Long = 0): Animation =
    AnimationUtils.loadAnimation(this, animation).apply {
        this.startOffset = startOffset
    }

/**
 * Creates a [FrameLayout] that fills its parent and centres its children, for use as a container.
 *
 * From Java: `Views.createCenteredFrameLayout(context)`.
 */
public fun Context.createCenteredFrameLayout(): FrameLayout = FrameLayout(this).apply {
    layoutParams =
        FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
            Gravity.CENTER
        )
}
