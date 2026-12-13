plugins {
    alias(libs.plugins.aeapps.android.library)
}

android {
    namespace = "com.ae.apps.lib.ui"
}

// Shared views (EmptyRecyclerView, RoundedImageView), ToolBarBaseActivity, and the shared
// colours, dimensions, drawables and animators
dependencies {
    // Exposed in the public API of this module
    api(libs.androidx.appcompat)
    api(libs.androidx.recyclerview)
}
