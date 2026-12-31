pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
        gradlePluginPortal()
    }
}

buildscript {
    dependencyLocking {
        lockAllConfigurations()
        lockMode.set(LockMode.STRICT)
        lockFile.set(settingsDir.resolve("settings-buildscript-gradle.lockfile"))
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
        exclusiveContent {
            forRepository { maven("https://jitpack.io") }
            filter { includeGroup("com.github.d4rken-org.porter-api") }
        }
    }
}

rootProject.name = "LibreAuto"

include(
    ":api:car-api",
    ":api:car-component",
    ":components:certificateprovider",
    ":components:launcher",
    ":components:systemui",
    ":core:app",
    ":core:phone-ui",
    ":core:projection",
    ":core:privileged",
    ":core:privileged-api",
    ":core:protocol",
    ":shared:bluetooth",
    ":shared:car-designsystem",
    ":shared:certificate",
    ":shared:datastore",
    ":shared:images",
    ":shared:phone-designsystem",
    ":shared:teardown",
    ":shared:telecom",
    ":shared:triggers",
)
