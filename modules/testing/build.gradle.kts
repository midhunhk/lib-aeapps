plugins {
    alias(libs.plugins.aeapps.android.library)
}

android {
    namespace = "com.ae.apps.lib.testing"
}

// Test helpers for apps and library modules. Add it with testImplementation (or
// androidTestImplementation) only, never implementation, so none of it reaches a release build.
// It is not part of the aeapps umbrella.
dependencies {
    api(project(":models"))
    api(project(":contacts"))
    api(project(":billing"))
    api(project(":preferences"))
    api(project(":app-update"))

    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.mockito.kotlin)
}
