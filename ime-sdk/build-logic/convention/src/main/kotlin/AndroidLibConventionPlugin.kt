/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2025 Fcitx5 for Android Contributors
 */
import com.android.build.gradle.tasks.ProcessLibraryArtProfileTask
import com.android.build.api.variant.LibraryAndroidComponentsExtension
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType

@Suppress("unused")
class AndroidLibConventionPlugin : AndroidBaseConventionPlugin() {

    override fun apply(target: Project) {
        target.pluginManager.apply(target.libs.plugins.android.library.get().pluginId)

        super.apply(target)

        // disable baseline profile tasks
        target.tasks.withType<ProcessLibraryArtProfileTask> { enabled = false }

        target.extensions.configure<LibraryAndroidComponentsExtension> {
            onVariants { variant ->
                val variantName = variant.name.capitalized()
                target.afterEvaluate {
                    tasks.findByName(DataDescriptorPlugin.TASK)?.also { descriptorTask ->
                        tasks.findByName("merge${variantName}Assets")?.dependsOn(descriptorTask)
                    }
                }
            }
            finalizeDsl {
                target.tasks.findByName(DataDescriptorPlugin.TASK)?.also { descriptorTask ->
                    FcitxComponentPlugin.DEPENDENT_TASKS
                        .mapNotNull { taskName -> target.tasks.findByName(taskName) }
                        .forEach { componentTask -> descriptorTask.dependsOn(componentTask) }
                }
            }
        }
    }

}
