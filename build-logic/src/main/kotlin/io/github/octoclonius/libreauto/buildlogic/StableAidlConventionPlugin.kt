package io.github.octoclonius.libreauto.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project

class StableAidlConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        target.pluginManager.withPlugin("com.android.base") { target.configureStableAidl() }
    }
}
