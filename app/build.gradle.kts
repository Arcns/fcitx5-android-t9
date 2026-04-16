plugins {
    id("org.fcitx.fcitx5.android.app-convention")
}

android {
    namespace = "org.fcitx.fcitx5.android.demo"

    defaultConfig {
        applicationId = "org.fcitx.fcitx5.android"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures { viewBinding = true }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
        }
    }

}

dependencies {
    implementation(project(":ime-sdk:core"))
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.uiautomator)
}
