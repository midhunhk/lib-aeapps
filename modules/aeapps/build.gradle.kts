plugins {
    alias(libs.plugins.aeapps.android.library)
}

android {
    namespace = "com.ae.apps.lib.aeapps"
}

dependencies {
    // The umbrella artifact: every production module. testing is left out on purpose: it is
    // for testImplementation only.
    api(project(":models"))
    api(project(":ui"))
    api(project(":utilities"))
    api(project(":contacts"))
    api(project(":contacts-picker"))
    api(project(":permissions"))
    api(project(":billing"))
    api(project(":support"))
    api(project(":tipjar"))
    api(project(":preferences"))
    api(project(":app-update"))
    api(project(":review"))
}
