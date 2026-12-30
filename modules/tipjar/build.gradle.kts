plugins {
    alias(libs.plugins.aeapps.android.library)
}

android {
    namespace = "com.ae.apps.lib.tipjar"
}

dependencies {
    // TipJarState exposes Product and BillingError; TipJar takes an AeBillingClient
    api(project(":billing"))
    // TipJarView.bind takes a LifecycleOwner
    api(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.appcompat)

    testImplementation(project(":testing"))
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.mockito.kotlin)
}
