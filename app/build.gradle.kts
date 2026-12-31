plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.sozlarorbit.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.sozlarorbit.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 30
        versionName = "2.20.6"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
