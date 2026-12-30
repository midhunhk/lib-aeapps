plugins {
    alias(libs.plugins.aeapps.android.library)
}

android {
    namespace = "com.ae.apps.lib.appupdate"
}

dependencies {
    // The update state is a StateFlow and checks are suspend functions
    api(libs.kotlinx.coroutines.core)
    // AppUpdater is created on a ComponentActivity and follows its lifecycle
    api(libs.androidx.activity)
    // Remembers when the user postponed an update
    implementation(project(":preferences"))
    // Google Play In-App Updates is proprietary; it stays out of this module's API
    implementation(libs.play.app.update)
    // Play services bring in Fragment 1.0, which predates the Activity Result API; apps get a
    // current version instead
    implementation(libs.androidx.fragment)

    testImplementation(project(":testing"))
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.mockito.kotlin)
}
