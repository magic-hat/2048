# 2048

A lightweight, **ad-free, fully offline** [2048](https://en.wikipedia.org/wiki/2048_(video_game)) game for Android — built for a Pixel 10 Pro, optimized for instant launch and minimal resource use. A clean game for a subway commute and nothing else.

## Why this exists
Every 2048 on the Play Store is buried in ads, trackers, and bloat. This one:

- **Has no ads, ever — by construction.** The app declares **no `INTERNET` permission**, so it physically cannot load an ad, tracker, or any network content. No ad SDKs, no analytics, no third-party libraries beyond AndroidX/Compose.
- **Is tiny and fast.** ~0.85 MB release APK (R8 full minification + resource shrinking). Near-zero idle CPU/RAM, smooth at 120 Hz.
- **Is offline & private.** All state lives in local `SharedPreferences`; `allowBackup=false`.

## Features
- Classic 4×4 gameplay, swipe or arrow/WASD keys
- Smooth slide & merge animations
- Saved best score (monotonic — undo never lowers it)
- Single-level undo
- Subtle haptics on merge
- Win ("keep going") and game-over states
- **Resumes exactly** after the app is killed
- Dark, minimal, OLED-friendly grayscale theme (brighter tile = bigger number)

## Tech
Kotlin · Jetpack Compose (Material 3) · single Activity · `compileSdk`/`targetSdk` 36 (Android 16) · `minSdk` 26. Pure, JVM-unit-tested game engine separated from the UI.

## Build
Requires Android Studio's bundled JBR 21 (the system JDK may be too new for AGP):

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew :app:assembleDebug          # debug APK
./gradlew :app:testDebugUnitTest      # engine unit tests
./gradlew :app:assembleRelease        # signed release (needs keystore.properties, see below)
```

Toolchain: AGP 9.2.1, Gradle 9.4.1, Kotlin 2.4.0, Compose BOM 2026.05.01.

### Release signing
Release builds are signed only if a `keystore.properties` exists at the repo root (it is **git-ignored**, along with `*.jks`, so signing secrets never enter version control):

```properties
storeFile=/absolute/path/to/release.jks
storePassword=********
keyAlias=********
keyPassword=********
```

## Project layout
```
app/src/main/java/com/jameshunter/twentyfortyeight/
  game/   pure 2048 logic (engine, state, tiles) — unit-tested
  ui/     Compose UI, ViewModel, theme, animations, input
  data/   SharedPreferences persistence
app/src/test/  JVM unit tests for the engine
```

## License
Personal project.
