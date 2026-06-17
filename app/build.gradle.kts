import java.io.FileInputStream
import java.util.Properties

plugins {
    // AGP 9 provides built-in Kotlin support; no separate kotlin.android plugin.
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("androidx.baselineprofile")
}

// Release signing credentials come from a local keystore.properties (dev, kept out of VCS) or,
// in CI, from environment variables backed by encrypted GitHub Actions secrets. Release builds
// are signed only when all four values are present; otherwise the build is simply unsigned.
val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) FileInputStream(keystorePropsFile).use { load(it) }
}
// providers.environmentVariable is configuration-cache-correct (unlike a raw System.getenv).
fun signingInput(propKey: String, envKey: String): String? =
    keystoreProps.getProperty(propKey) ?: providers.environmentVariable(envKey).orNull

val signStoreFile = signingInput("storeFile", "KEYSTORE_FILE")
val signStorePassword = signingInput("storePassword", "KEYSTORE_PASSWORD")
val signKeyAlias = signingInput("keyAlias", "KEY_ALIAS")
val signKeyPassword = signingInput("keyPassword", "KEY_PASSWORD")
val hasReleaseSigning = signStoreFile != null && signStorePassword != null &&
    signKeyAlias != null && signKeyPassword != null

// Versioning: CI passes the release version from the git tag via -PappVersionName=X.Y.Z.
// versionCode is derived from semver so it always increases (minor & patch each up to 999).
// Local builds with no override default to 1.0.
val appVersionName = (project.findProperty("appVersionName") as String?)?.removePrefix("v") ?: "1.0"
val appVersionCode = run {
    val parts = appVersionName.split(".")
    require(parts.size in 2..3 && parts.all { it.toIntOrNull() != null }) {
        "appVersionName must be MAJOR.MINOR[.PATCH] with numeric parts (got '$appVersionName')"
    }
    val major = parts[0].toInt()
    val minor = parts[1].toInt()
    val patch = parts.getOrNull(2)?.toInt() ?: 0
    require(major in 0..2099 && minor in 0..999 && patch in 0..999) {
        "version parts out of range — major 0-2099, minor/patch 0-999 (got '$appVersionName')"
    }
    // Monotonic, and stays under Android's 2,100,000,000 versionCode ceiling.
    maxOf(1, major * 1_000_000 + minor * 1_000 + patch)
}

android {
    namespace = "com.jameshunter.twentyfortyeight"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.jameshunter.twentyfortyeight"
        minSdk = 26
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersionName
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
    // Installs the baseline profile at runtime for faster cold start.
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")
    baselineProfile(project(":baselineprofile"))

    testImplementation("junit:junit:4.13.2")
}
