plugins {
    alias(libs.plugins.aeapps.android.library)
}

android {
    namespace = "com.ae.apps.lib.permissions"
}

dependencies {
    // ComponentActivity and Fragment are in the public API of this module
    api(libs.androidx.activity)
    api(libs.androidx.fragment)
}
