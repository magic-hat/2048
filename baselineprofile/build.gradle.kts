plugins {
    // AGP 9 built-in Kotlin compiles the generator below; no kotlin.android plugin needed.
    id("com.android.test")
    id("androidx.baselineprofile")
}

android {
    namespace = "com.jameshunter.twentyfortyeight.baselineprofile"
    compileSdk = 36

    defaultConfig {
        minSdk = 28 // Macrobenchmark/baseline-profile generation requires API 28+
        targetSdk = 36
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    targetProjectPath = ":app"

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// Generate the profile on the connected device/emulator (no Gradle Managed Device needed).
baselineProfile {
    useConnectedDevices = true
}

dependencies {
    implementation("androidx.test.ext:junit:1.3.0")
    implementation("androidx.test.uiautomator:uiautomator:2.3.0")
    implementation("androidx.benchmark:benchmark-macro-junit4:1.5.0-alpha06")
}
