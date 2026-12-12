plugins {
    id("libreauto.android.library")
    id("libreauto.android.profiling")
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "io.github.octoclonius.libreauto.projection"
}

dependencies {
    implementation(project(":core:privileged-api"))
    implementation(project(":core:protocol"))
    api(libs.androidx.datastore)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.porter.sdk)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}
