plugins {
    id("libreauto.android.library")
    id("libreauto.android.framework")
}

android {
    namespace = "io.github.octoclonius.libreauto.privileged"
}

dependencies {
    api(project(":core:privileged-api"))
    implementation(project(":api:car-api"))
    implementation(project(":shared:bluetooth"))
    implementation(project(":shared:teardown"))
    implementation(libs.porter.protocol)
}
