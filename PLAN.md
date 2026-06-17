# 2048 for Pixel 10 Pro — Implementation Plan

## Goal
A lightweight, **ad-free, fully offline** 2048 game for a Pixel 10 Pro (Android 16 / API 36).
Optimized for minimal resource use and instant launch — a clean subway-commute game.
Deliverable: a running, playable build (verified on the live emulator) **and** a standalone
signed release APK the user can keep and sideload.

## Confirmed product decisions
- **Scope:** Polished-minimal. Core 4×4 game, smooth slide/merge animations, persisted best
  score, single-level undo, subtle haptics, game-over and 2048-reached states. No settings
  screen, no multiple board sizes, no stats.
- **Look:** Dark-only minimal. Near-black OLED-friendly background; grayscale tiles where
  brightness increases with the number (no warm/orange palette). Monospace bold digits.
- **Install:** Both — USB iteration via ADB during development, plus a signed release APK.

## Hard guarantees (the whole reason for building this)
- **No ads, ever, by construction:** the app declares **zero permissions** — in particular
  **no `INTERNET` permission**. It physically cannot reach the network, load an ad, or send
  telemetry. No ad SDKs, no analytics, no third-party libraries beyond AndroidX/Compose.
- **Minimal footprint:** single Activity, single screen, R8 full-mode minification +
  resource shrinking. Target APK ~1.5–2.5 MB. Near-zero idle CPU/RAM (no loops, no services,
  no wakelocks); work happens only during a move animation. Smooth at the Pixel's 120 Hz.
- **Offline & private:** `allowBackup=false`, no cloud, all state in local SharedPreferences.

## Tech stack (pinned to versions already cached on this machine → fast, known-good)
- **Language:** Kotlin 2.4.0
- **UI:** Jetpack Compose (Material 3), Compose BOM 2026.05.01
- **Build:** Android Gradle Plugin 9.2.1, Gradle 9.2.1 (wrapper)
- **Compose compiler:** Kotlin Compose Compiler Gradle plugin `org.jetbrains.kotlin.plugin.compose` (**mandatory** on Kotlin 2.x — without it the build fails), applied with `org.jetbrains.kotlin.android` at the same Kotlin version
- **SDK:** compileSdk 36, targetSdk 36 (Android 16 = Pixel 10 Pro), minSdk 26
- **Build JDK:** Android Studio's bundled JBR 21 (system JDK 25 is too new for AGP — every
  Gradle invocation runs with `JAVA_HOME` pointed at the JBR)
- **Dependencies (minimal):**
  - `androidx.activity:activity-compose`
  - `androidx.compose:compose-bom` → `ui`, `ui-graphics`, `foundation`, `material3`
  - `androidx.lifecycle:lifecycle-viewmodel-compose` (hold game state across config changes)
  - `androidx.core:core-splashscreen` (instant, themed cold-start)
  - test only: `junit`
  - **No** Room, DataStore, Navigation, Hilt, Coil, networking, or ad/analytics SDKs.
- **Package / appId:** `com.jameshunter.twentyfortyeight`; app label "2048"; locked portrait.

## Architecture
Single-module app. Pure game logic separated from UI so it is unit-testable on the JVM.

```
app/src/main/java/com/jameshunter/twentyfortyeight/
  MainActivity.kt              ComponentActivity; installSplashScreen; enableEdgeToEdge; setContent
  game/
    Direction.kt               enum UP/DOWN/LEFT/RIGHT
    Tile.kt                    data class Tile(id, value, row, col, isNew, isMerged)
    GameState.kt               tiles, score, best, status(Playing/Won/Lost), size=4
    GameEngine.kt              PURE: move(state,dir)->MoveResult, spawn, isGameOver, hasWon
  ui/
    GameViewModel.kt           holds GameState as Compose State; move/undo/newGame; autosave
    GameScreen.kt              header (score/best/undo/new), board, swipe + arrow-key input
    Board.kt                   fixed grid of empty cells + tiles positioned by id
    TileView.kt                one tile: animated offset (slide) + scale (pop/merge bump)
    theme/Theme.kt|Color.kt|Type.kt   dark Material3 theme, grayscale value->color ramp
  data/
    GameStore.kt               SharedPreferences: best score + serialized board (resume)
app/src/test/java/.../GameEngineTest.kt   JVM unit tests for the engine
```

### Game engine (deterministic, testable)
- Board = 4×4. Tiles carry a **stable `id`** so the UI can animate a tile from its old cell
  to its new cell across a move. The monotonic id source (`nextId`) lives **inside `GameState`**
  (and in every undo snapshot) so undo/resume can never reissue an id that collides with a live
  tile and break `key()` identity.
- `move(state, dir)`:
  1. For each line in the travel direction: compress (slide non-empty toward the wall),
     then merge equal adjacent pairs once per move (left-to-right within the line), then
     compress again. Each surviving tile keeps its id and gets a new target cell; each merged
     pair sends **both** tiles to the same target cell. `move()` returns a
     `MoveResult { slideTiles, settledState, changed }`: `slideTiles` is **every pre-move tile
     at its destination cell** (the two halves of a merge overlap, both still present, original
     values) used to drive the slide; `settledState` is the collapsed board (survivor keeps
     one id with the doubled value and an `isMerged` flag, loser id dropped) **plus** the
     freshly spawned tile (`isNew`). This split is what lets merges *slide together* instead of
     popping in place.
  2. Accumulate score by the sum of merged values.
  3. If anything moved, spawn one new tile (90% "2", 10% "4") in a random empty cell, marked
     `isNew` for the scale-in animation.
  4. Recompute status: `Won` when a 2048 tile first appears (player may continue);
     `Lost` when the board is full and no adjacent equal pair exists in any direction.
  - Returns whether the board changed (no-op moves do nothing — no spawn, no haptic).
- RNG via `kotlin.random.Random`; tests inject a seed for determinism.

### State, undo, persistence
- `GameViewModel` owns the current `GameState`, a single previous snapshot for **undo**, and
  the best score. `move()` pushes the pre-move snapshot, applies the engine result, persists.
- `GameStore` (SharedPreferences): saves best score + a flat serialization of the current
  board (`score|best|status|v0,...,v15`) so the game **resumes exactly** after the app is
  killed (ideal for pocketing the phone mid-commute). Serialization is **manual string
  split/join — no `kotlinx.serialization`/reflection**, so R8 has nothing to strip. On resume,
  tiles are rebuilt with fresh ids and `nextId` set past them; undo history is in-memory only
  and cleared on resume.
- Persistence writes use `SharedPreferences.apply()` (async commit) **wrapped in
  `viewModelScope.launch(Dispatchers.IO)`** so saving never costs a frame. Autosave on every
  settled move and in `onStop`.
- **Best score is monotonic:** `best = max(best, score)` after each move; **undo restores
  `score` but never lowers `best`.**

### Input
- **Swipe:** `pointerInput` with `awaitEachGesture` accumulating drag delta; on pointer-up,
  if past a ~24dp threshold, classify by dominant axis + sign → `Direction` → `move`.
- **Hardware keys:** `Modifier.onKeyEvent` on a focused root maps Arrow / DPAD (and WASD) to
  directions. This makes the **emulator drivable from the keyboard / `adb input keyevent`**,
  which is how the build is verified headlessly. A `FocusRequester` calls `requestFocus()` in a
  `LaunchedEffect(Unit)` on launch — **without focus `onKeyEvent` never fires and the headless
  verification silently no-ops.**

### Animation (smooth, cheap)
- The board is a `Box`; 16 static empty-cell backgrounds are drawn once. Tiles render by
  `key(tile.id)` and animate **offset** to the target cell via `animateDpAsState`
  (~110 ms, FastOutSlowIn).
- **Two-phase move (fixes the merge-pop problem the reviewers flagged):** on a move the
  ViewModel first exposes `slideTiles` (**Phase A**) so both members of a merge *slide onto the
  same cell* still showing their original values; a `LaunchedEffect` waits one slide duration,
  then swaps to `settledState` (**Phase B**) — the survivor shows the doubled value with a brief
  1→1.12→1 **bump**, the loser id is gone, and the spawned tile **pops** 0→1. Surviving tiles
  keep their ids across both phases, so they glide rather than jump.
- **Input is debounced while a move animates** (new directions ignored until Phase B settles)
  to avoid id/animation races from rapid swipes. Per-tile animation (not whole-board
  recomposition) keeps it jank-free; nothing animates while idle.

### Theme (dark minimal, grayscale)
- Background `#0F0F10`, board `#1A1A1C`, empty cell `#232326`.
- `value -> color`: grayscale ramp by log2(value), 2 (`#2C2C30`) … 2048 (`#EDEDF2`) … bright
  white beyond. Digit color flips from light to near-black once tiles get bright (≈ value≥128)
  to keep contrast. `FontFamily.Monospace`, bold; font size steps down for 3–4 digit numbers.
- Edge-to-edge with inset-aware padding; themed splash background to match (no white flash).

### Won/Lost states, back gesture, accessibility (added in review)
- **Won:** the first time a 2048 tile appears, a lightweight overlay banner offers **Keep going**
  (dismiss + continue) and **New game**. Continuing sets a flag so it doesn't reappear.
- **Lost:** board full with no possible merge → overlay with final score + **New game**.
- **Back gesture (predictive back, API 36):** a `BackHandler` is active **only while an overlay
  is shown**, where Back dismisses it (= Keep going). Back is **not** remapped to Undo — Undo has
  its own button, and hijacking system Back would trap the user in the app. With no overlay, Back
  performs the normal predictive-back exit.
- **Accessibility:** tiles carry semantics/`contentDescription` (value), and the score / undo /
  new-game controls are labeled, so the game is usable with TalkBack.

## Build, signing, and tooling specifics
- **Wrapper bootstrap:** no `gradle` on PATH, but Gradle 9.2.1 is cached under
  `~/.gradle/wrapper/dists/`. Use that cached `gradle` binary once to generate the wrapper
  (`gradlew`, `gradle-wrapper.jar`, properties pinned to 9.2.1). Thereafter build only via
  `./gradlew` with `JAVA_HOME=<Android Studio JBR 21>`.
- `local.properties` → `sdk.dir=/Users/james/Library/Android/sdk` (gitignored).
- **Release signing:** generate an RSA keystore with `keytool` (JBR), store it outside VCS;
  `keystore.properties` (gitignored) holds path + passwords; `app/build.gradle.kts` wires the
  `release` signingConfig from it.
- **Release buildType:** `isMinifyEnabled=true`, `isShrinkResources=true`, default
  Compose-safe ProGuard rules. Output: `app/build/outputs/apk/release/app-release.apk`.

## Verification (definition of done — prove it plays)
1. `./gradlew :app:testDebugUnitTest` — engine unit tests pass (compress/merge/score,
   no-op move, game-over detection, win detection, deterministic spawn with seed).
2. `./gradlew :app:assembleDebug` — compiles clean.
3. `./gradlew :app:installDebug` onto the running emulator (`emulator-5554`); `adb am start`.
4. Headless play check: capture a screenshot, drive moves with `adb shell input keyevent`
   (arrow keys), screenshot again to confirm tiles slide/merge, score increments, undo works,
   and a new game resets. Attach before/after screenshots.
5. `./gradlew :app:assembleRelease`; `apksigner verify` the APK; report final size.
6. Deliver the signed APK path. Provide Pixel 10 Pro USB-debugging steps; on connect, install
   with `adb -s <pixel-serial> install -r app-release.apk`.

## Risks & mitigations
- **Toolchain drift (AGP/Gradle/Kotlin/Compose):** pinned to the exact versions already in
  this machine's Gradle cache (AGP 9.2.1 / Gradle 9.2.1 / Kotlin 2.4.0 / Compose BOM
  2026.05.01) → mostly offline, known to coexist. Iterate on any build error.
- **System JDK 25 breaks Gradle:** force `JAVA_HOME` to the bundled JBR 21 on every invocation.
- **Compose minify stripping needed classes:** keep default Compose/Kotlin ProGuard rules;
  smoke-test the *release* APK on the emulator, not just debug.
- **Animation jank:** per-tile `Animatable`/`animateDpAsState` keyed by stable id; board state
  hoisted in the ViewModel; no whole-board recomposition per frame.
- **API 36 edge-to-edge enforcement / predictive back:** handle window insets explicitly;
  no custom back handling needed.
- **Haptics without permission:** use `View.performHapticFeedback` / Compose haptics (no
  `VIBRATE` permission required), preserving the zero-permission guarantee. Haptics are
  best-effort — the system may attenuate or skip them under Battery Saver or if system touch
  feedback is off; acceptable for a non-essential cue.
- **Compose compiler plugin omission (would fail the very first build):** explicitly applied —
  see Tech stack. Tracked because it is the single most common Kotlin-2.x Compose build error.

## Claudex review round 1 — disposition (reviewers: Claude + Gemini)
All 12 findings accepted and folded into the plan above, except one modified:
- **[ACCEPTED] Compose compiler plugin** (Claude F1, build-blocking) → added to Tech stack.
- **[ACCEPTED] Merge animation collapse** (Claude F2 / Gemini F1, high) → two-phase slide→settle
  with `MoveResult.slideTiles`/`settledState`.
- **[ACCEPTED] R8 stripping serialization** (Gemini F2, high) → manual string split/join, no
  reflection libs; release smoke-test gate retained.
- **[ACCEPTED] Tile id counter in state** (Claude F3) → `nextId` in `GameState` + snapshots.
- **[ACCEPTED] Key focus for adb verification** (Claude F4) → `FocusRequester.requestFocus()` on launch.
- **[ACCEPTED] Toolchain compat unverified** (Claude F5) → pinned to machine-cached versions;
  verified by actually building, iteration budgeted.
- **[ACCEPTED] R8 keep rules for Compose** (Claude F6) → smoke-test release APK, add keeps if needed.
- **[ACCEPTED] Best score monotonic on undo** (Claude F7) → `best=max(best,score)`, undo never lowers it.
- **[MODIFIED] Predictive-back → Undo** (Gemini F3) → `BackHandler` dismisses overlays only; Back is
  **not** remapped to Undo (would trap the user). Undo stays a button.
- **[ACCEPTED] SharedPreferences off main thread** (Gemini F4) → `apply()` on `Dispatchers.IO`.
- **[ACCEPTED] Haptic throttling caveat** (Gemini F5) → documented as best-effort.
- **[ACCEPTED] Won "keep playing" overlay + tile accessibility** (both "Missing") → added section.

## Out of scope (deliberately, to stay lightweight)
Online features, accounts, leaderboards, themes/skins, multiple board sizes, settings screen,
sound, widgets, tablet/landscape layouts, Play Store publishing.
