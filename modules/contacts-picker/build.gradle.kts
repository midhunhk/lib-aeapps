plugins {
    alias(libs.plugins.aeapps.android.library)
}

android {
    namespace = "com.ae.apps.lib.contacts_picker"
}

dependencies {
    api(project(":models"))
    // PickContacts is an ActivityResultContract
    api(libs.androidx.activity)

    // The picker reads contacts itself
    implementation(project(":contacts"))
    // EmptyRecyclerView, the inset helper, and the dimensions used by the layouts
    implementation(project(":ui"))
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    testImplementation(project(":testing"))
}
