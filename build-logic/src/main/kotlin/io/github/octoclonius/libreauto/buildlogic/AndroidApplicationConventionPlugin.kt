package io.github.octoclonius.libreauto.buildlogic

import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

private val UNUSED_RELEASE_FILES =
    listOf(
        "kotlin/*.kotlin_builtins",
        "kotlin/**/*.kotlin_builtins",
        "DebugProbesKt.bin",
        "META-INF/androidx.*.version",
    )

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.application")
            extensions.configure<ApplicationExtension> {
                configureAndroid(this)
                defaultConfig.targetSdk = SDK
                val version = appVersion()
                defaultConfig.versionCode = version.code
                defaultConfig.versionName = version.name
                buildTypes {
                    getByName("release") {
                        optimization.enable = true
                    }
                    create(BENCHMARK) {
                        initWith(getByName("release"))
                        signingConfig = signingConfigs.getByName("debug")
                        matchingFallbacks += "release"
                        isProfileable = true
                    }
                }
            }
            extensions.configure<ApplicationAndroidComponentsExtension> {
                onVariants { variant ->
                    if (variant.buildType != "debug") {
                        variant.packaging.resources.excludes.addAll(UNUSED_RELEASE_FILES)
                    }
                }
            }
        }
    }
}
