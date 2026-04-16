pluginManagement {
    includeBuild("ime-sdk/build-logic")
    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
    }
}

@Suppress("UnstableApiUsage")
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "fcitx5-android"

include(":app")
include(":ime-sdk:codegen")
include(":ime-sdk:core")
include(":ime-sdk:lib:common")
include(":ime-sdk:lib:fcitx5")
include(":ime-sdk:lib:fcitx5-lua")
include(":ime-sdk:lib:fcitx5-chinese-addons")
include(":ime-sdk:lib:libime")
include(":ime-sdk:lib:plugin-base")
include(":ime-sdk:plugin:anthy")
include(":ime-sdk:plugin:chewing")
include(":ime-sdk:plugin:clipboard-filter")
include(":ime-sdk:plugin:hangul")
include(":ime-sdk:plugin:jyutping")
include(":ime-sdk:plugin:rime")
include(":ime-sdk:plugin:sayura")
include(":ime-sdk:plugin:thai")
include(":ime-sdk:plugin:unikey")
