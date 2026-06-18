# 2048

A tiny, **ad-free, fully offline** [2048](https://en.wikipedia.org/wiki/2048_(video_game)) you can actually enjoy on a commute. No ads, no trackers, no network access at all — about 1 MB, instant to launch. Just the game.

<p>
  <img src="docs/gameplay.png" width="270" alt="Gameplay" />
  &nbsp;&nbsp;
  <img src="docs/stats.png" width="270" alt="Stats" />
</p>

Every 2048 I tried on the store was buried in ads, asked for permissions it didn't need, or made my phone lag. So I built the opposite.

> **Why this repo exists:** it started as a learning project — a clean, end-to-end example of a small modern Android app (Kotlin + Jetpack Compose, a unit-tested game engine, signed releases, CI, a baseline profile). It's also just a nice little game. Use it, [open an issue](https://github.com/magic-hat/2048/issues) with requests or bugs, or fork it and make it your own.

## Download & install

**[⬇️ Get the latest APK](https://github.com/magic-hat/2048/releases/latest)** — download `2048-vX.Y.apk` onto your Android phone.

There's no Play Store listing, on purpose — that keeps it free of store SDKs and review overhead, and you can read every line of what you're installing. Sideloading takes a few taps:

1. Download the APK on your phone.
2. Open it. Android asks whether to allow installs from your browser / file manager — allow it.
3. Tap **Install**. You may see an "unknown developer" warning; that's normal for any sideloaded app.
4. Play.

It requests **zero permissions**, so even if you're cautious about sideloading: it literally cannot touch your network, files, or anything else.

> Heads up: the APK is signed with the project's own key, so it won't install *on top of* a different 2048. If you have another one, uninstall it first.

## What makes it nice

- **No ads. Ever — by construction.** The app declares no `INTERNET` permission, so it physically cannot load an ad, a tracker, or anything from the network.
- **Tiny & fast** — ~1 MB, instant cold start (baseline-profile optimized), ~zero idle battery/RAM.
- **Smooth** — slide & merge animations at your phone's full refresh rate.
- **Remembers everything** — best score saved, and the board **resumes exactly** where you left off (pocket the phone mid-game, pick it right back up).
- **Quality-of-life** — single-level undo, subtle haptics, a "+score" pop, lifetime stats.
- **Dark, minimal, OLED-friendly** — grayscale tiles that brighten as the number grows.

## Privacy

Nothing leaves your device. There's no analytics, no crash reporting, no network code, and no `INTERNET` permission to allow any of it. All state (best score, current game, stats) lives in local app storage and is never uploaded.

## How it's built (for the curious)

Kotlin · Jetpack Compose (Material 3) · single Activity · `compileSdk`/`targetSdk` 36 (Android 16) · `minSdk` 26. Toolchain: AGP 9.2.1, Gradle 9.4.1, Kotlin 2.4.0.

```
app/src/main/java/.../twentyfortyeight/
  game/   pure 2048 logic (engine, state, tiles) — no Android deps, JVM-unit-tested
  ui/     Compose UI, ViewModel, theme, animations, input
  data/   SharedPreferences persistence + lifetime stats
baselineprofile/   generates the startup Baseline Profile
```

The game logic is deliberately separated from the UI so it can be tested on the JVM (no emulator needed). Releases are **R8-minified** and **signed in CI**: every push runs the unit tests and builds a debug APK; every `vX.Y.Z` tag produces a **signed release APK** (with signer-identity and baseline-profile checks) and publishes it to a GitHub Release automatically.

## Build it yourself

Requires Android Studio's bundled JBR 21 (a newer system JDK may be too new for AGP):

```bash
export JAVA_HOME="$(dirname "$(dirname "$(readlink -f "$(command -v studio 2>/dev/null)")")")" # or your Android Studio JBR path
./gradlew :app:assembleDebug        # debug APK
./gradlew :app:testDebugUnitTest    # run the engine + stats unit tests
./gradlew :app:assembleRelease      # signed release (needs a keystore.properties, see below)
```

Release signing is optional and only kicks in if a `keystore.properties` (git-ignored) exists at the repo root, or the equivalent env vars are set in CI:

```properties
storeFile=/absolute/path/to/release.jks
storePassword=********
keyAlias=********
keyPassword=********
```

## Requests & contributing

This is a for-fun project, but requests are welcome — **[open an issue](https://github.com/magic-hat/2048/issues)** with an idea or a bug. PRs are fine too. And since it's MIT-licensed, you're very welcome to **fork it and do your own thing** — that's half the point.

A few things are intentionally *out* of scope to keep it lightweight: online features, accounts, leaderboards, sound, themes/skins, and settings sprawl.

## License

[MIT](LICENSE) — do what you like.
