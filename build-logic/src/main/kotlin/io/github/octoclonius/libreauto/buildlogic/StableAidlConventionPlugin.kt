package io.github.octoclonius.libreauto.buildlogic

import com.android.build.api.variant.AndroidComponentsExtension
import java.io.ByteArrayOutputStream
import java.io.File
import javax.inject.Inject
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileSystemOperations
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations

internal fun latestAidlApiVersion(names: Collection<String>): Int? =
    names.mapNotNull { it.toIntOrNull() }.maxOrNull()

abstract class AidlApiTask : DefaultTask() {
    @get:Internal abstract val executable: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val framework: RegularFileProperty

    @get:Input abstract val aidlVersion: Property<String>

    @get:Inject abstract val execOperations: ExecOperations

    @get:Inject abstract val fileSystemOperations: FileSystemOperations

    protected fun aidl(mode: String, vararg arguments: String): String? {
        val command =
            listOf(executable.get().asFile.path, mode, "-p${framework.get().asFile.path}") +
                arguments
        val output = ByteArrayOutputStream()
        val result = execOperations.exec {
            commandLine(command)
            standardOutput = output
            errorOutput = output
            isIgnoreExitValue = true
        }
        return if (result.exitValue == 0) null else output.toString()
    }

    protected fun latestFrozen(frozen: File): File? =
        latestAidlApiVersion(frozen.list().orEmpty().toList())?.let { File(frozen, "$it") }
}

@CacheableTask
abstract class DumpAidlApi : AidlApiTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sources: DirectoryProperty

    @get:OutputDirectory abstract val api: DirectoryProperty

    @TaskAction
    fun dump() {
        fileSystemOperations.delete { delete(api) }
        val files = sources.asFileTree.matching { include("**/*.aidl") }.files.map { it.path }
        val failure =
            aidl(
                "--dumpapi",
                "--structured",
                "--out=${api.get().asFile.path}",
                "-I${sources.get().asFile.path}",
                *files.sorted().toTypedArray(),
            )
        if (failure != null) throw GradleException("Couldn't dump the AIDL API:\n$failure")
    }
}

abstract class CheckAidlApi : AidlApiTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val current: DirectoryProperty

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val frozen: DirectoryProperty

    @get:OutputFile abstract val report: RegularFileProperty

    @TaskAction
    fun check() {
        val latest =
            latestFrozen(frozen.get().asFile)
                ?: throw GradleException("No frozen AIDL API in ${frozen.get().asFile}")
        val failure = aidl("--checkapi=compatible", latest.path, current.get().asFile.path)
        if (failure != null) {
            throw GradleException("The AIDL API breaks frozen version ${latest.name}:\n$failure")
        }
        report.get().asFile.writeText("Compatible with version ${latest.name}\n")
    }
}

abstract class FreezeAidlApi : AidlApiTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val current: DirectoryProperty

    @get:Internal abstract val frozen: DirectoryProperty

    @TaskAction
    fun freeze() {
        val frozenDir = frozen.get().asFile
        val currentDir = current.get().asFile
        val latest = latestFrozen(frozenDir)
        if (latest != null) {
            val failure = aidl("--checkapi=compatible", latest.path, currentDir.path)
            if (failure != null) {
                throw GradleException(
                    "The AIDL API breaks frozen version ${latest.name}:\n$failure"
                )
            }
            if (aidl("--checkapi=equal", latest.path, currentDir.path) == null) {
                throw GradleException("The AIDL API is unchanged since version ${latest.name}")
            }
        }
        val next = (latest?.name?.toInt() ?: 0) + 1
        fileSystemOperations.copy {
            from(currentDir)
            into(File(frozenDir, "$next"))
        }
        logger.lifecycle("Froze the AIDL API as version $next")
    }
}

class StableAidlConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        target.pluginManager.withPlugin("com.android.base") { target.configureStableAidl() }
    }
}

private fun Project.configureStableAidl() {
    val aidl = extensions.getByType(AndroidComponentsExtension::class.java).sdkComponents.aidl
    val frozen = layout.projectDirectory.dir("aidl_api")
    fun AidlApiTask.useSdkAidl() {
        executable.set(aidl.flatMap { it.executable })
        framework.set(aidl.flatMap { it.framework })
        aidlVersion.set(aidl.flatMap { it.version })
    }
    val dumpAidlApi =
        tasks.register("dumpAidlApi", DumpAidlApi::class.java) {
            useSdkAidl()
            sources.set(layout.projectDirectory.dir("src/main/aidl"))
            api.set(layout.buildDirectory.dir("aidlApi/current"))
        }
    val checkAidlApi =
        tasks.register("checkAidlApi", CheckAidlApi::class.java) {
            useSdkAidl()
            current.set(dumpAidlApi.flatMap { it.api })
            this.frozen.set(frozen)
            report.set(layout.buildDirectory.file("aidlApi/check.txt"))
        }
    tasks.register("freezeAidlApi", FreezeAidlApi::class.java) {
        useSdkAidl()
        current.set(dumpAidlApi.flatMap { it.api })
        this.frozen.set(frozen)
    }
    tasks.named { it == "check" }.configureEach { dependsOn(checkAidlApi) }
}
