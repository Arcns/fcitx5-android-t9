/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2026 Fcitx5 for Android Contributors
 */
import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.LibraryExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import com.android.build.api.variant.LibraryAndroidComponentsExtension
import com.android.build.gradle.tasks.PackageAndroidArtifact
import kotlinx.serialization.Serializable
import org.gradle.api.DefaultTask
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.register

/**
 * Add task `generateBuildMetadata${Variant}`
 */
@Suppress("unused")
class BuildMetadataPlugin : Plugin<Project> {

    override fun apply(target: Project) {
        target.pluginManager.withPlugin(target.libs.plugins.android.application.get().pluginId) {
            target.extensions.configure<ApplicationExtension> {
                buildFeatures {
                    buildConfig = true
                }
                defaultConfig {
                    buildConfigField("String", "BUILD_VERSION_NAME", "\"${target.buildVersionName}\"")
                    buildConfigField("String", "BUILD_GIT_HASH", "\"${target.buildCommitHash}\"")
                    buildConfigField("long", "BUILD_TIME", target.buildTimestamp)
                    buildConfigField("String", "DATA_DESCRIPTOR_NAME", "\"${DataDescriptorPlugin.FILE_NAME}\"")
                }
            }
            target.extensions.configure<ApplicationAndroidComponentsExtension> {
                onVariants { variant ->
                    val variantName = variant.name.capitalized()
                    target.afterEvaluate {
                        target.tasks.register<BuildMetadataTask>("generateBuildMetadata${variantName}") {
                            val packageTask =
                                target.tasks.getByName("package${variantName}") as PackageAndroidArtifact
                            // create metadata file after package, because it's outputDirectory would
                            // be cleared at some time before package
                            mustRunAfter(packageTask)
                            outputFile.set(packageTask.outputDirectory.file(buildMetadataFileName(target)))
                        }.also {
                            target.tasks.getByName("assemble${variantName}").dependsOn(it)
                        }
                    }
                }
            }
        }
        target.pluginManager.withPlugin(target.libs.plugins.android.library.get().pluginId) {
            target.extensions.configure<LibraryExtension> {
                buildFeatures {
                    buildConfig = true
                }
                defaultConfig {
                    buildConfigField("String", "BUILD_VERSION_NAME", "\"${target.buildVersionName}\"")
                    buildConfigField("String", "BUILD_GIT_HASH", "\"${target.buildCommitHash}\"")
                    buildConfigField("long", "BUILD_TIME", target.buildTimestamp)
                    buildConfigField("String", "DATA_DESCRIPTOR_NAME", "\"${DataDescriptorPlugin.FILE_NAME}\"")
                }
            }
            target.extensions.configure<LibraryAndroidComponentsExtension> {
                onVariants { variant ->
                    val variantName = variant.name.capitalized()
                    target.afterEvaluate {
                        target.tasks.register<BuildMetadataTask>("generateBuildMetadata${variantName}") {
                            outputFile.set(
                                target.layout.buildDirectory.file(
                                    "intermediates/build-metadata/${variant.name}/${buildMetadataFileName(target)}"
                                )
                            )
                        }.also {
                            target.tasks.getByName("assemble${variantName}").dependsOn(it)
                        }
                    }
                }
            }
        }
    }

    private fun buildMetadataFileName(target: Project): String {
        val suffix = if (target.path == ":app") "" else target.path.replace(':', '.')
        return "build-metadata${suffix}.json"
    }

    abstract class BuildMetadataTask : DefaultTask() {
        @Serializable
        data class BuildMetadata(
            val versionName: String,
            val commitHash: String,
            val timestamp: String
        )

        @get:OutputFile
        abstract val outputFile: RegularFileProperty

        @TaskAction
        fun execute() {
            with(project) {
                val metadata = BuildMetadata(buildVersionName, buildCommitHash, buildTimestamp)
                outputFile.get().asFile.writeText(json.encodeToString(metadata))
            }
        }
    }
}
