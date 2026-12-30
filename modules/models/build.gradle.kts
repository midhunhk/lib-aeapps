plugins {
    alias(libs.plugins.aeapps.android.library)
}

android {
    namespace = "com.ae.apps.lib.models"
}

// The data classes shared by the other modules. No AndroidX UI or Google Play dependencies.
dependencies {
    implementation(libs.androidx.annotation)
}
