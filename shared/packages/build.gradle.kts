plugins {
    id("libreauto.android.library")
}

android {
    namespace = "io.github.octoclonius.libreauto.packages"
}

dependencies {
    api(libs.kotlinx.coroutines.android)
}
