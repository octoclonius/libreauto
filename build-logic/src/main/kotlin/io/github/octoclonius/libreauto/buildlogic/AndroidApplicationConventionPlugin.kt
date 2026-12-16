package io.github.octoclonius.libreauto.buildlogic

import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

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
                        optimization {
                            enable = true
                            packageScope.set(setOf("androidx.**", "kotlin.**", "kotlinx.**"))
                        }
                    }
                    create(BENCHMARK) {
                        initWith(getByName("release"))
                        signingConfig = signingConfigs.getByName("debug")
                        matchingFallbacks += "release"
                        isProfileable = true
                    }
                }
            }
        }
    }
}
