import java.io.FileInputStream
import java.util.Properties

plugins {
    // AGP 9 provides built-in Kotlin support; no separate kotlin.android plugin.
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Release signing credentials come from a local keystore.properties (dev, kept out of VCS) or,
// in CI, from environment variables backed by encrypted GitHub Actions secrets. Release builds
// are signed only when all four values are present; otherwise the build is simply unsigned.
val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) FileInputStream(keystorePropsFile).use { load(it) }
}
fun signingInput(propKey: String, envKey: String): String? =
    keystoreProps.getProperty(propKey) ?: System.getenv(envKey)

val signStoreFile = signingInput("storeFile", "KEYSTORE_FILE")
val signStorePassword = signingInput("storePassword", "KEYSTORE_PASSWORD")
val signKeyAlias = signingInput("keyAlias", "KEY_ALIAS")
val signKeyPassword = signingInput("keyPassword", "KEY_PASSWORD")
val hasReleaseSigning = signStoreFile != null && signStorePassword != null &&
    signKeyAlias != null && signKeyPassword != null

android {
    namespace = "com.jameshunter.twentyfortyeight"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.jameshunter.twentyfortyeight"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    if (hasReleaseSigning) {
        signingConfigs {
            create("release") {
                storeFile = file(signStoreFile!!)
                storePassword = signStorePassword
                keyAlias = signKeyAlias
                keyPassword = signKeyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        // Kotlin's jvmTarget auto-derives from this under AGP 9 built-in Kotlin.
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.05.01")
    implementation(composeBom)

    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")

    testImplementation("junit:junit:4.13.2")
}
