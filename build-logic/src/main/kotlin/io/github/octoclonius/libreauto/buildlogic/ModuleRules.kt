package io.github.octoclonius.libreauto.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.artifacts.ProjectDependency
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.SetProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction

private val CORE_DEPENDENCIES =
    mapOf(
        ":core:phone-ui" to setOf(":core:projection", ":shared:phone-designsystem"),
        ":core:projection" to
            setOf(
                ":api:car-api",
                ":core:privileged-api",
                ":core:protocol",
                ":shared:bluetooth",
                ":shared:certificate",
                ":shared:datastore",
                ":shared:images",
                ":shared:teardown",
                ":shared:telecom",
                ":shared:triggers",
            ),
        ":core:privileged" to
            setOf(":api:car-api", ":core:privileged-api", ":shared:bluetooth", ":shared:teardown"),
    )

internal fun moduleRuleViolation(from: String, to: String): String? {
    val isAllowed =
        when {
            to == from -> true
            from.startsWith(":components:") ->
                to == ":api:car-component" || to.startsWith(":shared:")
            from.startsWith(":shared:") -> to.startsWith(":shared:")
            from == ":api:car-component" -> to == ":api:car-api"
            from.startsWith(":api:") -> false
            from == ":core:app" -> to.startsWith(":core:")
            from.startsWith(":core:") -> to in CORE_DEPENDENCIES[from].orEmpty()
            else -> false
        }
    return if (isAllowed) null else "$from may not depend on $to"
}

abstract class CheckModuleRules : DefaultTask() {
    @get:Input abstract val projectPath: Property<String>

    @get:Input abstract val dependencyPaths: SetProperty<String>

    @get:OutputFile abstract val dependencyList: RegularFileProperty

    @TaskAction
    fun check() {
        val dependencies = dependencyPaths.get().sorted()
        val violations = dependencies.mapNotNull { moduleRuleViolation(projectPath.get(), it) }
        if (violations.isNotEmpty()) throw GradleException(violations.joinToString("\n"))
        dependencyList.get().asFile.writeText(dependencies.joinToString("\n"))
    }
}

internal fun Project.configureModuleRules() {
    val projectDependencies = objects.setProperty(String::class.java)
    configurations.configureEach {
        dependencies.withType(ProjectDependency::class.java).configureEach {
            projectDependencies.add(path)
        }
    }
    val checkModuleRules =
        tasks.register("checkModuleRules", CheckModuleRules::class.java) {
            projectPath.set(this@configureModuleRules.path)
            dependencyPaths.set(projectDependencies)
            dependencyList.set(layout.buildDirectory.file("moduleRules/dependencies.txt"))
        }
    tasks.named { it == "check" }.configureEach { dependsOn(checkModuleRules) }
}
