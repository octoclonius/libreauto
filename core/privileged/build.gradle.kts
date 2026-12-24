plugins {
    id("libreauto.android.library")
    id("libreauto.android.framework")
}

android {
    namespace = "io.github.octoclonius.libreauto.privileged"
    lint.disable += "MissingPermission"
}

dependencies {
    api(project(":core:privileged-api"))
    framework(libs.android.all)
    implementation(project(":api:car-api"))
    implementation(libs.porter.protocol)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}
