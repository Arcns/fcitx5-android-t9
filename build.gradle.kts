plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.aboutlibraries) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.kotlin.parcelize) apply false
}

tasks.register("clean", Delete::class) {
    delete(rootProject.layout.buildDirectory)
}

gradle.projectsEvaluated {
    project(":ime-sdk:core").tasks.named("mergeDebugJniLibFolders").configure {
        dependsOn(project(":ime-sdk:plugin:rime").tasks.named("copyDebugJniLibsProjectOnly"))
    }
}
