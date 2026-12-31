plugins {
    id("libreauto.android.library")
    id("libreauto.android.compose")
}

android {
    namespace = "io.github.octoclonius.libreauto.car.designsystem"
}

dependencies {
    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.compose.material3)
    implementation(project(":shared:images"))
    implementation(libs.androidx.graphics.shapes)
}
