
/*
 * Copyright (c) 2019 Midhun Harikumar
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

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.ae.apps.lib.sample"

    compileSdk = libs.versions.compileSdk.get().toInt()
    buildToolsVersion = libs.versions.buildTools.get()

    defaultConfig {
        applicationId = "com.ae.apps.lib.sample"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = 15
        versionName = "2.0.0"
        resValue("string", "app_version", "Version $versionName")

        // Feature flag for the developer-only "Generate Contacts" screen. It is off by default and
        // only switched on for debug builds below, so builds published to the Play Store never show
        // it. The screen, its manifest entry and the WRITE_CONTACTS permission live in src/debug,
        // so release builds do not contain them at all.
        buildConfigField("boolean", "FEATURE_CONTACT_GENERATOR", "false")
    }

    compileOptions {
        val javaLevel = JavaVersion.toVersion(libs.versions.jvmTarget.get().toInt())
        sourceCompatibility = javaLevel
        targetCompatibility = javaLevel
    }

    buildFeatures {
        buildConfig = true
        resValues = true
    }

    // The smoke test starts every demo screen under Robolectric, with the app's resources
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all { it.useJUnitPlatform() }
        }
    }

    // Same lint rules as the library modules (build-logic/.../LintConvention.kt)
    lint {
        warningsAsErrors = true
        abortOnError = true
        baseline = file("lint-baseline.xml")
        disable += setOf(
            "GradleDependency",
            "NewerVersionAvailable",
            "AndroidGradlePluginVersion",
            "ObsoleteLintCustomCheck",
        )
    }

    buildTypes {
        debug {
            buildConfigField("boolean", "FEATURE_CONTACT_GENERATOR", "true")
        }
        release {
            isMinifyEnabled = false
            proguardFiles (
                    getDefaultProguardFile("proguard-android-optimize.txt"), 
                    "proguard-rules.pro")
        }
    }
}
dependencies {
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.recyclerview)
    implementation(libs.material)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    // The library modules, built from this repository. An app uses the published artifacts instead,
    // for example implementation("com.github.midhunhk.lib-aeapps:contacts:<version>")
    implementation(project(":models"))
    implementation(project(":ui"))
    implementation(project(":utilities"))
    implementation(project(":contacts"))
    implementation(project(":contacts-picker"))
    implementation(project(":permissions"))
    implementation(project(":preferences"))
    implementation(project(":billing"))
    implementation(project(":tipjar"))
    implementation(project(":support"))
    implementation(project(":app-update"))
    implementation(project(":review"))

    testImplementation(libs.junit4)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(platform(libs.junit.bom))
    testRuntimeOnly(libs.junit.vintage.engine)
    testRuntimeOnly(libs.junit.platform.launcher)
}

kotlin {
    jvmToolchain(libs.versions.jvmTarget.get().toInt())
}
