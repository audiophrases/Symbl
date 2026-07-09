plugins {
    id("com.android.application")
}

android {
    namespace = "com.symbl.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.symbl.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 2
        versionName = "0.2"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    // camera letter-hunt OCR (on-device) + FileProvider for full-res captures
    implementation("com.google.mlkit:text-recognition:16.0.1")
    implementation("androidx.core:core:1.15.0")
}
