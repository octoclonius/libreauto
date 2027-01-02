plugins {
    id("libreauto.android.library")
}

android {
    namespace = "io.github.octoclonius.libreauto.car.component"
}

kotlin { explicitApi() }

dependencies {
    api(libs.androidx.annotation)
    api(libs.androidx.lifecycle.service)

    implementation(project(":api:car-api"))
    implementation(libs.androidx.lifecycle.runtime)
    implementation(libs.androidx.savedstate)
}
