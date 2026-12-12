plugins {
    id("libreauto.android.application")
    id("libreauto.android.compose")
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "io.github.octoclonius.libreauto.systemui"
    defaultConfig.applicationId = "io.github.octoclonius.libreauto.systemui"
}

dependencies {
    implementation(project(":api:car-component"))
    implementation(project(":shared:car-designsystem"))
    implementation(project(":shared:datastore"))
    implementation(project(":shared:phone-designsystem"))
    implementation(project(":shared:telecom"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.libphonenumber.geocoder)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}
