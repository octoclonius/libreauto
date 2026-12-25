package io.github.octoclonius.libreauto.buildlogic

import com.diffplug.gradle.spotless.SpotlessExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class SpotlessConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.diffplug.spotless")
            val ktfmt = libs.findVersion("ktfmt").get().requiredVersion
            extensions.configure<SpotlessExtension> {
                kotlin {
                    target("**/src/**/*.kt")
                    targetExclude("**/build/**", "**/.gradle/**")
                    ktfmt(ktfmt).kotlinlangStyle()
                }
                kotlinGradle {
                    target("**/*.gradle.kts")
                    targetExclude("**/build/**", "**/.gradle/**")
                    ktfmt(ktfmt).kotlinlangStyle()
                }
            }
        }
    }
}
