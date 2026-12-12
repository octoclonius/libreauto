plugins {
    id("libreauto.android.library")
}

android {
    namespace = "io.github.octoclonius.libreauto.privileged"
}

dependencies {
    api(project(":core:privileged-api"))
    implementation(project(":api:car-api"))
    compileOnly(project(":core:hidden-api"))
    implementation(libs.porter.protocol)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}
