plugins {
    id("libreauto.android.library")
}

android {
    namespace = "io.github.octoclonius.libreauto.car.component"
}

dependencies {
    api(project(":api:car-api"))
    api(libs.androidx.annotation)

    implementation(libs.androidx.lifecycle.runtime)
    implementation(libs.androidx.savedstate)
}
