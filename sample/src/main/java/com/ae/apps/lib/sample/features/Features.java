/*
 * Copyright 2019 Midhun Harikumar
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
 */

package com.ae.apps.lib.sample.features;

import com.ae.apps.lib.sample.BuildConfig;
import com.ae.apps.lib.sample.features.contacts.ContactsSampleActivity;
import com.ae.apps.lib.sample.features.contacts.MultiContactSampleActivity;
import com.ae.apps.lib.sample.features.preferences.PreferencesSampleActivity;
import com.ae.apps.lib.sample.features.support.SupportSampleActivity;
import com.ae.apps.lib.sample.features.updates.UpdatesSampleActivity;
import com.ae.apps.lib.sample.models.FeatureInfo;
import com.ae.apps.lib.sample.utils.DeviceUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Provides a static list of features
 */
public class Features {

    public enum SpecialFeature {
        ABOUT, BUILD_STATUS, NOT_IMPLEMENTED, CONTACT_GENERATOR
    }

    /**
     * Developer-only screen that fills an emulator with test contacts. Its class is in the debug
     * source set, so it is started by name rather than referenced directly.
     */
    public static final String CONTACT_GENERATOR_CLASS =
            "com.ae.apps.lib.sample.features.dev.ContactGeneratorActivity";

    public static List<FeatureInfo> getFeatures() {
        List<FeatureInfo> features = new ArrayList<>();
        features.add(FeatureInfo.of(1, "Contacts API", "An Abstraction over Android Contacts", ContactsSampleActivity.class));
        features.add(FeatureInfo.of(3, "Multi Contact Picker", "Select multiple contacts", MultiContactSampleActivity.class));
        features.add(FeatureInfo.of(6, "Support", "Tip jar and donation link", SupportSampleActivity.class));
        features.add(FeatureInfo.of(7, "Preferences", "Typed preferences on DataStore", PreferencesSampleActivity.class));
        features.add(FeatureInfo.of(8, "App updates", "Google Play in-app updates", UpdatesSampleActivity.class));

        // Feature flag: on for debug builds only (see sample/build.gradle.kts), and only on an emulator
        if (BuildConfig.FEATURE_CONTACT_GENERATOR && DeviceUtils.isEmulator()) {
            features.add(FeatureInfo.of(5, "Generate Contacts", "Developer tool: add 100 random contacts to this emulator",
                    SpecialFeature.CONTACT_GENERATOR));
        }

        features.add(FeatureInfo.of(4, "About", "More Information", SpecialFeature.ABOUT));
        return features;
    }
}
