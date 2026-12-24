package io.github.octoclonius.libreauto.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

class AndroidFrameworkConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            val framework = configurations.create("framework") { isCanBeConsumed = false }
            configurations.named("compileOnly") { extendsFrom(framework) }
            tasks.withType<KotlinCompile>().configureEach {
                val others = libraries.from.toList()
                libraries.setFrom(framework)
                libraries.from(others)
            }
        }
    }
}
