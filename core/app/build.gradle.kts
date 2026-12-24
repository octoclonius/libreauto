plugins {
    id("libreauto.android.application")
    id("libreauto.aboutlibraries")
}

android {
    namespace = "io.github.octoclonius.libreauto"
    defaultConfig.applicationId = "io.github.octoclonius.libreauto"
}

dependencies {
    compileOnly(libs.android.all)
    implementation(project(":core:phone-ui"))
    implementation(project(":core:privileged"))
    implementation(project(":core:projection"))
    implementation(libs.kotlinx.coroutines.android)
}
