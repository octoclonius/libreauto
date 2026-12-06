plugins {
    id("libreauto.android.library")
    id("libreauto.android.testfixtures")
}

android {
    namespace = "io.github.octoclonius.libreauto.datastore"
}

dependencies {
    api(libs.androidx.datastore)
    api(libs.kotlinx.serialization.core)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}
