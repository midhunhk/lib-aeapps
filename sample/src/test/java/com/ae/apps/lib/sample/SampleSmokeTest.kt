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

package com.ae.apps.lib.sample

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/**
 * Starts the sample's screens under Robolectric, so CI exercises the library modules through the
 * app: each screen creates its library objects (repositories, requesters, billing and update
 * clients, the preference store) and must reach the resumed state without crashing.
 */
@RunWith(RobolectricTestRunner::class)
class SampleSmokeTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val demos = Demos.sections.flatMap { it.demos }

    @Test
    fun `home lists every section and demo`() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val list = activity.findViewById<RecyclerView>(R.id.content)
                assertEquals(Demos.sections.size + demos.size, list.adapter?.itemCount)
            }
        }
    }

    @Test
    fun `every demo screen starts with its title`() {
        demos.forEach { demo ->
            val intent = Intent().setClassName(context, demo.screen)
            ActivityScenario.launch<Activity>(intent).use { scenario ->
                assertEquals(demo.screen, Lifecycle.State.RESUMED, scenario.state)
                scenario.onActivity { activity ->
                    val title = (activity as AppCompatActivity).supportActionBar?.title
                    assertEquals(context.getString(demo.title), title)
                }
            }
        }
    }

    @Test
    fun `contacts demos ask for the permission first`() {
        // Robolectric starts with no runtime permissions granted
        demos.filter { "contacts" in it.artifacts || "contacts-picker" in it.artifacts }.forEach { demo ->
            ActivityScenario.launch<Activity>(Intent().setClassName(context, demo.screen)).use { scenario ->
                scenario.onActivity { activity ->
                    assertEquals(demo.screen, View.VISIBLE, activity.findViewById<View>(R.id.permission_card).visibility)
                }
            }
        }
    }

    @Test
    fun `every library module has a demo`() {
        // Unit tests run in the module's directory; the library modules are in ../modules
        val modules = File("../modules").listFiles { file -> file.isDirectory }?.map { it.name }.orEmpty()
        assertTrue("No modules found in ${File("../modules").absolutePath}", modules.isNotEmpty())

        val shown = demos.flatMap { it.artifacts }.toSet()
        // testing is for tests only, and aeapps only bundles the other modules
        val missing = modules.filter { it !in setOf("testing", "aeapps") && it !in shown }
        assertEquals("Modules without a demo screen", emptyList<String>(), missing)
    }
}
