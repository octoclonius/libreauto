package io.github.octoclonius.libreauto.buildlogic

import org.gradle.api.GradleException
import org.gradle.api.Project

internal data class AppVersion(val name: String, val code: Int)

private val VERSION_PATTERN = Regex("""(\d+)\.(\d+)\.(\d+)""")
private const val MAX_PART = 999
private const val MAX_MAJOR = 2146

internal fun parseAppVersion(text: String): AppVersion {
    val name = text.trim()
    val match =
        VERSION_PATTERN.matchEntire(name)
            ?: throw GradleException("version.txt must hold MAJOR.MINOR.PATCH, but holds \"$name\"")
    val (major, minor, patch) = match.destructured
    val majorNumber = major.toIntOrNull()
    val minorNumber = minor.toIntOrNull()
    val patchNumber = patch.toIntOrNull()
    if (
        majorNumber == null ||
            minorNumber == null ||
            patchNumber == null ||
            majorNumber > MAX_MAJOR ||
            minorNumber > MAX_PART ||
            patchNumber > MAX_PART
    ) {
        throw GradleException(
            "version.txt holds \"$name\": the major version must be at most $MAX_MAJOR and the " +
                "minor and patch versions at most $MAX_PART"
        )
    }
    return AppVersion(name, majorNumber * 1_000_000 + minorNumber * 1_000 + patchNumber)
}

internal fun Project.appVersion(): AppVersion =
    parseAppVersion(
        providers.fileContents(rootProject.layout.projectDirectory.file("version.txt")).asText.get()
    )
