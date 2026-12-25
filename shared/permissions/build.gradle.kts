plugins {
    id("libreauto.android.library")
}

android {
    namespace = "io.github.octoclonius.libreauto.permissions"
}

dependencies {
    api(libs.kotlinx.coroutines.android)
}
