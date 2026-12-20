plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.atlasflame.tv"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.atlasflame.tv"
        minSdk = 26
        targetSdk = 30
        versionCode = 1
        versionName = "1.0"
    }
}
