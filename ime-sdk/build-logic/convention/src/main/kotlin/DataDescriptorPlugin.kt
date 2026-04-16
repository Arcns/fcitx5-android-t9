/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2025 Fcitx5 for Android Contributors
 */
import kotlinx.serialization.Serializable
import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileVisitDetails
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.logging.LogLevel
import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.tasks.Delete
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.kotlin.dsl.create
import org.gradle.kotlin.dsl.register
import org.jetbrains.kotlin.com.google.common.hash.Hashing
import org.jetbrains.kotlin.com.google.common.io.ByteSource
import java.io.File
import java.nio.charset.Charset
import javax.inject.Inject

abstract class DataDescriptorPluginExtension @Inject constructor(objects: ObjectFactory) {
    /**
     * paths relative to asset dir to be excluded
     */
    val excludes: ListProperty<String> = objects.listProperty(String::class.java)

    /**
     * symlinks to create after copying files
     * target -> source
     */
    val symlinks: MapProperty<String, String> =
        objects.mapProperty(String::class.java, String::class.java)

    /**
     * Additional asset directories whose contents should be merged into the descriptor.
     */
    val extraAssetDirs: ConfigurableFileCollection = objects.fileCollection()
}

/**
 * Add task generateDataDescriptor
 */
class DataDescriptorPlugin : Plugin<Project> {

    companion object {
        const val TASK = "generateDataDescriptor"
        const val CLEAN_TASK = "cleanDataDescriptor"
        const val FILE_NAME = "descriptor.json"
    }

    override fun apply(target: Project) {
        val extension = target.extensions.create<DataDescriptorPluginExtension>(TASK)
        extension.excludes.convention(listOf())
        extension.symlinks.convention(mapOf())
        target.tasks.register<DataDescriptorTask>(TASK) {
            inputDir.set(target.assetsDir)
            outputFile.set(target.assetsDir.resolve(FILE_NAME))
            excludes.set(extension.excludes)
            symlinks.set(extension.symlinks)
            extraInputDirs.from(extension.extraAssetDirs)
        }
        target.tasks.register<Delete>(CLEAN_TASK) {
            delete(target.assetsDir.resolve(FILE_NAME))
        }.also {
            target.cleanTask.dependsOn(it)
        }
    }

    abstract class DataDescriptorTask : DefaultTask() {
        @Serializable
        data class DataDescriptor(
            val sha256: String,
            val files: Map<String, String>,
            val symlinks: Map<String, String> = mapOf()
        )

        @get:InputDirectory
        @get:PathSensitive(PathSensitivity.NAME_ONLY)
        abstract val inputDir: DirectoryProperty

        @get:InputFiles
        @get:PathSensitive(PathSensitivity.NAME_ONLY)
        abstract val extraInputDirs: ConfigurableFileCollection

        @get:Input
        abstract val excludes: ListProperty<String>

        @get:Input
        abstract val symlinks: MapProperty<String, String>

        @get:OutputFile
        abstract val outputFile: RegularFileProperty

        private val file by lazy { outputFile.get().asFile }

        private fun serialize(files: Map<String, String>, symlinks: Map<String, String>) {
            if (symlinks.keys.intersect(files.keys).isNotEmpty())
                throw IllegalArgumentException("Symlink target cannot be path in files")
            val descriptor = DataDescriptor(
                Hashing.sha256()
                    .hashString(
                        (files + symlinks).entries.joinToString { it.key + it.value },
                        Charset.defaultCharset()
                    ).toString(),
                files,
                symlinks
            )
            file.writeText(json.encodeToString(descriptor))
        }

        private fun deserialize(): Map<String, String> =
            json.decodeFromString<DataDescriptor>(file.readText()).files

        companion object {
            fun sha256(file: File): String =
                ByteSource.wrap(file.readBytes()).hash(Hashing.sha256()).toString()
        }

        private fun collectFromRoot(root: File, map: MutableMap<String, String>) {
            if (!root.exists()) return
            root.walkTopDown().forEach { current ->
                if (current == root) return@forEach
                if (current.name == file.name) return@forEach
                val key = current.relativeTo(root).path.replace(File.separatorChar, '/')
                if (key in excludes.get()) return@forEach
                logger.log(LogLevel.DEBUG, "scan[$root]: $key")
                if (current.isDirectory) {
                    map.putIfAbsent(key, "")
                } else {
                    map[key] = sha256(current)
                    var parent = current.parentFile
                    while (parent != null && parent != root) {
                        val parentKey = parent.relativeTo(root).path.replace(File.separatorChar, '/')
                        map.putIfAbsent(parentKey, "")
                        parent = parent.parentFile
                    }
                }
            }
        }

        @TaskAction
        fun execute() {
            val map = mutableMapOf<String, String>()
            extraInputDirs.files.sortedBy { it.absolutePath }.forEach { root ->
                collectFromRoot(root, map)
            }
            collectFromRoot(inputDir.get().asFile, map)
            serialize(map.toSortedMap(), symlinks.get())
        }
    }
}
