package io.github.octoclonius.libreauto.buildlogic

import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

class AndroidFrameworkConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            val framework = configurations.create("framework") { isCanBeConsumed = false }
            configurations.named("compileOnly") { extendsFrom(framework) }
            dependencies { "framework"(libs.findLibrary("android-all").get()) }
            extensions.configure<LibraryExtension> { lint.disable += "MissingPermission" }
            tasks.withType<KotlinCompile>().configureEach {
                val others = libraries.from.toList()
                libraries.setFrom(framework)
                libraries.from(others)
            }
        }
    }
}
