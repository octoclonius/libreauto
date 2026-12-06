plugins {
    id("libreauto.android.application")
    id("libreauto.aboutlibraries")
}

android {
    namespace = "io.github.octoclonius.libreauto"

    defaultConfig {
        applicationId = "io.github.octoclonius.libreauto"
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
        create("benchmark") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
            isProfileable = true
        }
    }
}

dependencies {
    implementation(project(":core:car-ui"))
    implementation(project(":core:phone-ui"))
    implementation(project(":core:privileged"))
    implementation(project(":core:projection"))
}
