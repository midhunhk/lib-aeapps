plugins {
    alias(libs.plugins.aeapps.android.library)
}

android {
    namespace = "com.ae.apps.lib.support"
}

// No Google Play dependency: for builds distributed outside Google Play
dependencies {
    // openWebPage, which opens only web addresses
    implementation(project(":utilities"))
    implementation(libs.androidx.appcompat)
}
