package io.github.octoclonius.libreauto.buildlogic

import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project

class AndroidTestFixturesConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        target.extensions.getByType(LibraryExtension::class.java).testFixtures.enable = true
    }
}
