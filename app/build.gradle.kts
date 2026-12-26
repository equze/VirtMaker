plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val buildNumber = providers.gradleProperty("buildNumber")
    .orNull
    ?.toIntOrNull()
    ?.coerceAtLeast(1) ?: 1

val persistentStorePath = System.getenv("ANDROID_KEYSTORE_PATH")
    ?: "${System.getProperty("user.home")}/.android/debug.keystore"
val persistentStorePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD") ?: "android"
val persistentKeyAlias = System.getenv("ANDROID_KEY_ALIAS") ?: "androiddebugkey"
val persistentKeyPassword = System.getenv("ANDROID_KEY_PASSWORD") ?: "android"

android {
    signingConfigs {
        create("persistent") {
            storeFile = file(persistentStorePath)
            storePassword = persistentStorePassword
            keyAlias = persistentKeyAlias
            keyPassword = persistentKeyPassword
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("persistent")
        }
        getByName("release") {
            signingConfig = signingConfigs.getByName("persistent")
            isMinifyEnabled = false
        }
    }

    namespace = "com.fatmatilda.virtmaker"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.fatmatilda.virtmaker"
        minSdk = 26
        targetSdk = 36
        versionCode = buildNumber
        versionName = "0.1.$buildNumber"

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    // Compose 1.11.4 remains compatible with compileSdk 36 and AGP 8.13.x.
    val composeBom = platform("androidx.compose:compose-bom:2026.06.01")
    implementation(composeBom)

    implementation("androidx.activity:activity-compose:1.12.4")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    implementation("androidx.core:core-ktx:1.17.0")
}
