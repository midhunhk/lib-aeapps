plugins {
    alias(libs.plugins.aeapps.android.library)
}

android {
    namespace = "com.ae.apps.lib.billing"
}

dependencies {
    // purchaseResults is a Flow and the calls are suspend functions
    api(libs.kotlinx.coroutines.core)
    // Dispatchers.Main, for launching the purchase screen
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.play.billing)

    testImplementation(libs.kotlinx.coroutines.test)
}
