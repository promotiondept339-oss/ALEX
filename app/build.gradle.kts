plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.alex.assistant"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.alex.assistant"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "0.3.0"
    }

    flavorDimensions += "edition"
    productFlavors {
        create("alex") {
            dimension = "edition"
        }
        create("hopeDashboard") {
            dimension = "edition"
            applicationId = "com.hopestudio.dashboard"
            versionCode = 1
            versionName = "1.0.0"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("androidx.activity:activity:1.10.1")
    implementation("net.alphatab:alphaTab:1.6.1")
}