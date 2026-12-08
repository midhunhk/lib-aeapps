plugins {
    alias(libs.plugins.aeapps.android.library)
}

android {
    namespace = "com.ae.apps.lib.review"
}

dependencies {
    // Google Play In-App Review is proprietary and brings in Play services. It lives in this
    // module, not core, so apps can use the other modules without any Play dependency.
    implementation(libs.play.review)
    implementation(libs.androidx.preference)
}
