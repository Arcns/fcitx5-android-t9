plugins {
    id("org.fcitx.fcitx5.android.lib-convention")
    id("org.fcitx.fcitx5.android.native-lib-convention")
    id("org.fcitx.fcitx5.android.build-metadata")
    id("org.fcitx.fcitx5.android.data-descriptor")
    id("org.fcitx.fcitx5.android.fcitx-component")
    alias(libs.plugins.kotlin.parcelize)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

val embeddedRimeProject = project(":ime-sdk:plugin:rime")
val embeddedRimeDebugJniDir = file("$buildDir/generated/embedded-rime-jni/debug")
val embeddedRimeReleaseJniDir = file("$buildDir/generated/embedded-rime-jni/release")

tasks.named<DataDescriptorPlugin.DataDescriptorTask>("generateDataDescriptor") {
    extraInputDirs.from(embeddedRimeProject.file("src/main/assets"))
}

tasks.withType<Test>().configureEach {
    filter {
        excludeTestsMatching("org.fcitx.fcitx5.android.ThemeSerializationTest.version2")
    }
}

android {
    namespace = "org.fcitx.fcitx5.android"

    sourceSets {
        getByName("main").assets.srcDir(embeddedRimeProject.file("src/main/assets"))
        getByName("debug").jniLibs.srcDir(embeddedRimeDebugJniDir)
        getByName("release").jniLibs.srcDir(embeddedRimeReleaseJniDir)
    }

    defaultConfig {
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        @Suppress("UnstableApiUsage")
        externalNativeBuild {
            cmake {
                targets(
                    "native-lib",
                    "copy-fcitx5-modules",
                    "androidfrontend",
                    "androidkeyboard",
                    "androidnotification"
                )
            }
        }
    }

    buildFeatures {
        viewBinding = true
        resValues = true
        prefab = true
        prefabPublishing = false
    }

    buildTypes {
        release {
            consumerProguardFiles("proguard-rules.pro")
            resValue("mipmap", "app_icon", "@mipmap/ic_launcher")
            resValue("mipmap", "app_icon_round", "@mipmap/ic_launcher_round")
            resValue("string", "app_name", "@string/app_name_release")
        }
        debug {
            resValue("mipmap", "app_icon", "@mipmap/ic_launcher_debug")
            resValue("mipmap", "app_icon_round", "@mipmap/ic_launcher_round_debug")
            resValue("string", "app_name", "@string/app_name_debug")
        }
    }

    packaging {
        jniLibs {
            excludes.remove("**/*.so")
        }
    }
}

val syncEmbeddedRimeDebugJni by tasks.registering(Sync::class) {
    dependsOn(":ime-sdk:plugin:rime:mergeDebugNativeLibs")
    from(
        embeddedRimeProject.layout.buildDirectory.dir(
            "intermediates/merged_native_libs/debug/mergeDebugNativeLibs/out/lib"
        )
    )
    into(embeddedRimeDebugJniDir)
}

val syncEmbeddedRimeReleaseJni by tasks.registering(Sync::class) {
    dependsOn(":ime-sdk:plugin:rime:mergeReleaseNativeLibs")
    from(
        embeddedRimeProject.layout.buildDirectory.dir(
            "intermediates/merged_native_libs/release/mergeReleaseNativeLibs/out/lib"
        )
    )
    into(embeddedRimeReleaseJniDir)
}

tasks.matching { it.name == "mergeDebugJniLibFolders" }.configureEach {
    dependsOn(syncEmbeddedRimeDebugJni)
}

tasks.matching { it.name == "mergeReleaseJniLibFolders" }.configureEach {
    dependsOn(syncEmbeddedRimeReleaseJni)
}

fcitxComponent {
    includeLibs = listOf(
        "fcitx5",
        "fcitx5-lua",
        "libime",
        "fcitx5-chinese-addons"
    )
    excludeFiles = buildList {
        addAll(
            listOf("cangjie", "erbi", "qxm", "wanfeng").map {
                "usr/share/fcitx5/inputmethod/$it.conf"
            }
        )
        addAll(
            listOf(
                "usr/share/libime",
                "usr/share/fcitx5/pinyin",
                "usr/share/fcitx5/pinyinhelper",
                "usr/share/fcitx5/table",
                "usr/share/fcitx5/addon/pinyin.conf",
                "usr/share/fcitx5/addon/pinyinhelper.conf",
                "usr/share/fcitx5/addon/table.conf",
                "usr/share/fcitx5/inputmethod/pinyin.conf",
                "usr/share/fcitx5/inputmethod/shuangpin.conf",
                "usr/share/fcitx5/inputmethod/db.conf",
                "usr/share/fcitx5/inputmethod/wbx.conf",
                "usr/share/fcitx5/inputmethod/wbpy.conf",
                "usr/share/fcitx5/inputmethod/zrm.conf"
            )
        )
    }
    installPrebuiltAssets = true
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    ksp(project(":ime-sdk:codegen"))
    implementation(project(":ime-sdk:lib:fcitx5"))
    implementation(project(":ime-sdk:lib:fcitx5-lua"))
    implementation(project(":ime-sdk:lib:libime"))
    implementation(project(":ime-sdk:lib:fcitx5-chinese-addons"))
    implementation(project(":ime-sdk:lib:common"))
    implementation(libs.kotlinx.coroutines)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.autofill)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.coordinatorlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.lifecycle.livedata)
    implementation(libs.androidx.lifecycle.runtime)
    implementation(libs.androidx.lifecycle.common)
    implementation(libs.androidx.lifecycle.service)
    implementation(libs.androidx.navigation.fragment)
    implementation(libs.androidx.navigation.ui)
    implementation(libs.androidx.paging)
    implementation(libs.androidx.preference)
    implementation(libs.androidx.recyclerview)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.room.paging)
    implementation(libs.androidx.startup)
    implementation(libs.androidx.viewpager2)
    implementation(libs.material)
    implementation(libs.arrow.core)
    implementation(libs.arrow.functions)
    implementation(libs.imagecropper)
    implementation(libs.flexbox)
    implementation(libs.dependency)
    implementation(libs.timber)
    implementation(libs.splitties.bitflags)
    implementation(libs.splitties.dimensions)
    implementation(libs.splitties.resources)
    implementation(libs.splitties.views.dsl)
    implementation(libs.splitties.views.dsl.appcompat)
    implementation(libs.splitties.views.dsl.constraintlayout)
    implementation(libs.splitties.views.dsl.coordinatorlayout)
    implementation(libs.splitties.views.dsl.recyclerview)
    implementation(libs.splitties.views.recyclerview)
    implementation(libs.aboutlibraries.core)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.androidx.test.uiautomator)
    androidTestImplementation(libs.androidx.lifecycle.testing)
}

configurations {
    all {
        exclude(group = "androidx.profileinstaller", module = "profileinstaller")
        exclude(group = "com.louiscad.splitties", module = "splitties-appctx")
        exclude(group = "com.louiscad.splitties", module = "splitties-systemservices")
    }
}
