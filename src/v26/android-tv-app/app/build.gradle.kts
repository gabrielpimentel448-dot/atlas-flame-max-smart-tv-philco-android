plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.atlasflame.tv"
    compileSdk = 35

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    defaultConfig {
        applicationId = "com.atlasflame.tv"
        minSdk = 26
        targetSdk = 30
        versionCode = 2
        versionName = "1.1"
    }
}

kotlin {
    jvmToolchain(17)
}
