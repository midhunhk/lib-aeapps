plugins {
    alias(libs.plugins.aeapps.android.library)
}

android {
    namespace = "com.ae.apps.lib.preferences"
}

dependencies {
    // Reads are Flows and writes are suspend functions
    api(libs.kotlinx.coroutines.core)
    // DataStore stays an implementation detail: the API has its own key and store types
    implementation(libs.androidx.datastore.preferences)

    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.mockito.kotlin)
}
