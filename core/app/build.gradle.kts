plugins {
    id("libreauto.android.application")
    id("libreauto.aboutlibraries")
}

android {
    namespace = "io.github.octoclonius.libreauto"
    defaultConfig.applicationId = "io.github.octoclonius.libreauto"
}

dependencies {
    compileOnly(project(":core:hidden-api"))
    implementation(project(":core:phone-ui"))
    implementation(project(":core:privileged"))
    implementation(project(":core:projection"))
    implementation(libs.kotlinx.coroutines.android)
}
