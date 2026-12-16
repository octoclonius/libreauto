package io.github.octoclonius.libreauto.buildlogic

import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.library")
            extensions.configure<LibraryExtension> {
                configureAndroid(this)
                val consumerRules = layout.projectDirectory.file("consumer-rules.pro").asFile
                if (consumerRules.exists()) {
                    defaultConfig.consumerProguardFiles(consumerRules)
                }
            }
        }
    }
}
