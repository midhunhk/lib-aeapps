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

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.ae.apps.lib.common.utils.openWebPage
import com.ae.apps.lib.common.utils.showCustomViewDialog
import com.ae.apps.lib.sample.common.setUpDemoScreen
import com.google.android.material.color.DynamicColors

/** The list of demo screens, grouped by area, with the artifacts each one uses. */
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        // Before super.onCreate: switches from the splash theme to AppTheme. The wallpaper colours
        // were applied to the splash theme when the activity was created, so apply them again
        installSplashScreen()
        DynamicColors.applyToActivityIfAvailable(this)
        super.onCreate(savedInstanceState)
        setUpDemoScreen(R.layout.activity_main, showUp = false)
        supportActionBar?.subtitle = getString(R.string.home_subtitle, BuildConfig.VERSION_NAME)

        val sections = Demos.sections + listOfNotNull(Demos.developerSection)
        findViewById<RecyclerView>(R.id.content).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = HomeAdapter(sections) { demo -> startActivity(Intent().setClassName(this@MainActivity, demo.screen)) }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean =
        when (item.itemId) {
            R.id.action_about -> {
                showCustomViewDialog(R.layout.about_view, R.string.menu_about)
                true
            }
            R.id.action_source -> {
                openWebPage(getString(R.string.url_github_source))
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
}

/** Section headings and demo cards. */
private class HomeAdapter(
    sections: List<DemoSection>,
    private val onClick: (Demo) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val rows: List<Any> = sections.flatMap { listOf(it) + it.demos }

    override fun getItemCount() = rows.size

    override fun getItemViewType(position: Int) = if (rows[position] is DemoSection) TYPE_SECTION else TYPE_DEMO

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        val layout = if (viewType == TYPE_SECTION) R.layout.row_section else R.layout.row_demo
        return object : RecyclerView.ViewHolder(inflater.inflate(layout, parent, false)) {}
    }

    override fun onBindViewHolder(
        holder: RecyclerView.ViewHolder,
        position: Int
    ) {
        val view = holder.itemView
        when (val row = rows[position]) {
            is DemoSection -> (view as TextView).setText(row.title)
            is Demo -> {
                view.findViewById<TextView>(R.id.demo_title).setText(row.title)
                view.findViewById<TextView>(R.id.demo_description).setText(row.description)
                view.findViewById<TextView>(R.id.demo_artifacts).apply {
                    text = row.artifacts.joinToString("  ·  ")
                    visibility = if (row.artifacts.isEmpty()) View.GONE else View.VISIBLE
                }
                view.setOnClickListener { onClick(row) }
            }
        }
    }

    private companion object {
        const val TYPE_SECTION = 0
        const val TYPE_DEMO = 1
    }
}
