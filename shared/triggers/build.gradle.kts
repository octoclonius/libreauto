plugins {
    id("libreauto.android.library")
}

android {
    namespace = "io.github.octoclonius.libreauto.triggers"
}

dependencies {
    api(libs.kotlinx.coroutines.android)
}
