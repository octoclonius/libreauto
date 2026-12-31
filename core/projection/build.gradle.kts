plugins {
    id("libreauto.android.library")
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "io.github.octoclonius.libreauto.projection"
}

dependencies {
    api(project(":api:car-api"))
    implementation(project(":core:privileged-api"))
    implementation(project(":core:protocol"))
    implementation(project(":shared:bluetooth"))
    implementation(project(":shared:certificate"))
    implementation(project(":shared:datastore"))
    implementation(project(":shared:images"))
    implementation(project(":shared:teardown"))
    implementation(project(":shared:telecom"))
    implementation(project(":shared:triggers"))
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.porter.sdk)

    testImplementation(testFixtures(project(":core:protocol")))
    testImplementation(testFixtures(project(":shared:datastore")))
    testImplementation(testFixtures(project(":shared:telecom")))
}
