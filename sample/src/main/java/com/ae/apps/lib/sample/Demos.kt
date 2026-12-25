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

import android.os.Build
import androidx.annotation.StringRes
import com.ae.apps.lib.sample.features.contacts.ContactPickerSampleActivity
import com.ae.apps.lib.sample.features.contacts.ContactsSampleActivity
import com.ae.apps.lib.sample.features.contacts.LabelsSampleActivity
import com.ae.apps.lib.sample.features.permissions.PermissionsSampleActivity
import com.ae.apps.lib.sample.features.preferences.PreferencesSampleActivity
import com.ae.apps.lib.sample.features.review.ReviewSampleActivity
import com.ae.apps.lib.sample.features.support.SupportSampleActivity
import com.ae.apps.lib.sample.features.updates.UpdatesSampleActivity
import com.ae.apps.lib.sample.features.utilities.UtilitiesSampleActivity

/** One demo screen on the home screen, with the artifacts it shows. */
internal data class Demo(
    @param:StringRes val title: Int,
    @param:StringRes val description: Int,
    val artifacts: List<String>,
    /** The activity's class name; the developer tool lives in the debug source set. */
    val screen: String
)

internal data class DemoSection(
    @param:StringRes val title: Int,
    val demos: List<Demo>
)

internal object Demos {

    /** The developer tool that fills an emulator with test contacts, in the debug source set. */
    const val CONTACT_GENERATOR = "com.ae.apps.lib.sample.features.dev.ContactGeneratorActivity"

    /** Every demo screen, grouped as on the home screen; each library module appears at least once. */
    val sections: List<DemoSection> =
        listOf(
            DemoSection(
                R.string.section_contacts,
                listOf(
                    Demo(
                        R.string.title_contacts,
                        R.string.description_contacts,
                        listOf("contacts", "models", "ui"),
                        ContactsSampleActivity::class.java.name
                    ),
                    Demo(
                        R.string.title_labels,
                        R.string.description_labels,
                        listOf("contacts", "ui"),
                        LabelsSampleActivity::class.java.name
                    ),
                    Demo(
                        R.string.title_contact_picker,
                        R.string.description_contact_picker,
                        listOf("contacts-picker"),
                        ContactPickerSampleActivity::class.java.name
                    )
                )
            ),
            DemoSection(
                R.string.section_app,
                listOf(
                    Demo(
                        R.string.title_permissions,
                        R.string.description_permissions,
                        listOf("permissions"),
                        PermissionsSampleActivity::class.java.name
                    ),
                    Demo(
                        R.string.title_preferences,
                        R.string.description_preferences,
                        listOf("preferences"),
                        PreferencesSampleActivity::class.java.name
                    ),
                    Demo(
                        R.string.title_utilities,
                        R.string.description_utilities,
                        listOf("utilities"),
                        UtilitiesSampleActivity::class.java.name
                    )
                )
            ),
            DemoSection(
                R.string.section_play,
                listOf(
                    Demo(
                        R.string.title_support,
                        R.string.description_support,
                        listOf("tipjar", "billing", "support"),
                        SupportSampleActivity::class.java.name
                    ),
                    Demo(
                        R.string.title_updates,
                        R.string.description_updates,
                        listOf("app-update"),
                        UpdatesSampleActivity::class.java.name
                    ),
                    Demo(
                        R.string.title_review,
                        R.string.description_review,
                        listOf("review"),
                        ReviewSampleActivity::class.java.name
                    )
                )
            )
        )

    /** The developer tools section: debug builds on an emulator only (see sample/build.gradle.kts). */
    val developerSection: DemoSection? =
        if (BuildConfig.FEATURE_CONTACT_GENERATOR && isEmulator()) {
            DemoSection(
                R.string.section_developer,
                listOf(
                    Demo(
                        R.string.title_contact_generator,
                        R.string.description_contact_generator,
                        emptyList(),
                        CONTACT_GENERATOR
                    )
                )
            )
        } else {
            null
        }

    /**
     * Best-effort check for the Android Emulator and other SDK images, so that developer tools that
     * change device data never run on a real phone.
     */
    fun isEmulator(): Boolean =
        Build.FINGERPRINT.startsWith("generic") ||
            Build.FINGERPRINT.startsWith("unknown") ||
            Build.FINGERPRINT.contains("emulator") ||
            Build.HARDWARE.contains("goldfish") ||
            Build.HARDWARE.contains("ranchu") ||
            Build.MODEL.contains("google_sdk") ||
            Build.MODEL.contains("Emulator") ||
            Build.MODEL.contains("Android SDK built for") ||
            Build.MANUFACTURER.contains("Genymotion") ||
            Build.PRODUCT.contains("sdk_gphone") ||
            Build.PRODUCT.contains("emulator") ||
            Build.PRODUCT.contains("simulator") ||
            (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic"))
}
