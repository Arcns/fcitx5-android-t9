plugins {
    id("org.fcitx.fcitx5.android.app-convention")
    id("org.fcitx.fcitx5.android.plugin-app-convention")
    id("org.fcitx.fcitx5.android.native-app-convention")
    id("org.fcitx.fcitx5.android.build-metadata")
    id("org.fcitx.fcitx5.android.data-descriptor")
    id("org.fcitx.fcitx5.android.fcitx-component")
}

val pluginHostApplicationId = providers.gradleProperty("fcitxPluginHostAppId")
    .orElse("org.fcitx.fcitx5.android")
    .get()

android {
    namespace = "org.fcitx.fcitx5.android.plugin.jyutping"

    defaultConfig {
        applicationId = "$pluginHostApplicationId.plugin.jyutping"

        @Suppress("UnstableApiUsage")
        externalNativeBuild {
            cmake {
                targets(
                    "jyutping",
                    "libime_jyutpingdict"
                )
            }
        }
    }

    buildFeatures {
        resValues = true
    }

    buildTypes {
        release {
            resValue("string", "app_name", "@string/app_name_release")
            proguardFile("proguard-rules.pro")
        }
        debug {
            resValue("string", "app_name", "@string/app_name_debug")
        }
    }

    packaging {
        jniLibs {
            excludes += setOf(
                "**/libc++_shared.so",
                "**/libFcitx5*",
                "**/libIMECore.so",
                "**/libpunctuation.so"
            )
        }
    }
}

fcitxComponent {
    modifyFiles = mapOf(
        "usr/share/fcitx5/addon/jyutping.conf" to {
            it.writeText(
                it.readText().replace(
                    "Library=libjyutping",
                    "Library=libIMEJyutping;libjyutping"
                )
            )
        }
    )
    installPrebuiltAssets = true
}

dependencies {
    implementation(project(":ime-sdk:lib:fcitx5"))
    implementation(project(":ime-sdk:lib:libime"))
    implementation(project(":ime-sdk:lib:fcitx5-chinese-addons"))
    implementation(project(":ime-sdk:lib:plugin-base"))
}
