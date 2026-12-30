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
    // ContactsRepository exposes suspend functions and Flow
    api(libs.kotlinx.coroutines.core)

    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.mockito.kotlin)
}
