plugins {
    alias(libs.plugins.aeapps.android.library)
}

android {
    namespace = "com.ae.apps.lib.contacts_picker"
}

dependencies {
    api(project(":models"))
    // EmptyRecyclerView and the dimensions and colours used by the layouts
    api(project(":ui"))

    // Exposed in the public API of this module
    api(libs.androidx.appcompat)
    api(libs.androidx.recyclerview)
}
