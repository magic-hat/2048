// Root build file.
// AGP 9 has built-in Kotlin support, so the `org.jetbrains.kotlin.android` plugin is gone.
// We bump the built-in Kotlin up to 2.4.0 (cached on this machine) so it matches the Compose
// compiler plugin version below — the Compose compiler must match the Kotlin compiler version.
buildscript {
    repositories {
        google()
        mavenCentral()
    }
    dependencies {
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.0")
    }
}

plugins {
    id("com.android.application") version "9.2.1" apply false
    id("com.android.test") version "9.2.1" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.0" apply false
    // 1.5.0-alpha06 is the line that supports AGP 9.1+ (1.4.1 rejects the AGP 9.2 app module).
    id("androidx.baselineprofile") version "1.5.0-alpha06" apply false
}
