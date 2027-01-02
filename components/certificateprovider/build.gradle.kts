plugins {
    id("libreauto.android.application")
    id("libreauto.android.compose")
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "io.github.octoclonius.libreauto.certificateprovider"
    defaultConfig.applicationId = "io.github.octoclonius.libreauto.certificateprovider"
}

dependencies {
    implementation(project(":api:car-component"))
    implementation(project(":shared:certificate"))
    implementation(project(":shared:datastore"))
    implementation(project(":shared:phone-designsystem"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.core)
}
