plugins {
    alias(libs.plugins.aeapps.android.library)
}

android {
    namespace = "com.ae.apps.lib.contacts"
    testOptions {
        // Let android.util.Log and similar framework calls be no-ops in JVM unit tests
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    api(project(":models"))

    implementation(libs.androidx.annotation)
    implementation(libs.androidx.collection)
}
