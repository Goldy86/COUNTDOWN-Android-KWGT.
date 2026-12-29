plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.countdown.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.countdown.app"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
    }

    val uploadStorePath = System.getenv("COUNTDOWN_UPLOAD_STORE_FILE")
    if (!uploadStorePath.isNullOrBlank()) {
        signingConfigs {
            create("release") {
                storeFile = file(uploadStorePath)
                storePassword = System.getenv("COUNTDOWN_UPLOAD_STORE_PASSWORD")
                keyAlias = System.getenv("COUNTDOWN_UPLOAD_KEY_ALIAS")
                keyPassword = System.getenv("COUNTDOWN_UPLOAD_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            if (!uploadStorePath.isNullOrBlank()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("androidx.webkit:webkit:1.12.1")
    implementation("androidx.activity:activity-ktx:1.10.0")
}
