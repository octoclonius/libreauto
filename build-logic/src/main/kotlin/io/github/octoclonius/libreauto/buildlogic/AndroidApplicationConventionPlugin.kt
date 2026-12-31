package io.github.octoclonius.libreauto.buildlogic

import app.cash.licensee.LicenseeExtension
import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidApplicationConventionPlugin : Plugin<Project> {

    companion object {
        private val UNUSED_RELEASE_FILES =
            listOf(
                "kotlin/*.kotlin_builtins",
                "kotlin/**/*.kotlin_builtins",
                "DebugProbesKt.bin",
                "META-INF/androidx.*.version",
            )
    }

    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.application")
            pluginManager.apply("app.cash.licensee")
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
                }
                sourceSets.named("main") {
                    assets.directories += rootProject.file("config/assets").path
                }
            }
            extensions.configure<LicenseeExtension> { allow("Apache-2.0") }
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
