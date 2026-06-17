# 2048 v1.1 — Feel pack, lifetime stats, baseline profile

Three additions to the working v1.0 app. Constraints unchanged: stay lightweight, offline,
zero `INTERNET` permission, dark-minimal. No new runtime third-party deps except a tiny one
for baseline profiles (`profileinstaller`).

## A. Feel pack (small polish)

### A1. New-game confirmation
- The header **New game** button shows a Material3 `AlertDialog` ("Start a new game? Current
  game will be lost.") **only when a game is in progress** (`gameState.score > 0`). Fresh board
  (score 0) starts immediately, no prompt.
- The **overlay** New-game buttons (win/lose) do NOT confirm — the game is already over / it's an
  explicit choice there.
- State: `showNewGameDialog` in `GameScreen`.

### A2. No-op move nudge (shake)
- Distinguish a *valid but blocked* move from a *no-change* move. Replace the `MoveOutcome` enum
  used by the ViewModel with richer feedback:
  ```
  enum class MoveOutcome { IGNORED, NO_CHANGE, MOVED, MERGED }   // IGNORED = animating / not playing
  data class MoveFeedback(val outcome: MoveOutcome, val gain: Int = 0, val direction: Direction? = null)
  ```
  `GameViewModel.move(dir): MoveFeedback`. (Engine unchanged — the ViewModel already knows whether
  it short-circuited.)
- On `NO_CHANGE`, `GameScreen` runs a quick shake on the board: an `Animatable<Float>` animated
  `0 → +d → -d → 0` (~250 ms) applied via `graphicsLayer` `translationX` (L/R moves) or
  `translationY` (U/D moves). Plus a `REJECT` haptic on API ≥ 30 (no-op below).

### A3. Score "+N" pop
- On `MERGED`, the merged points float up and fade near the SCORE chip.
- `GameScreen` holds `scorePop: Pair<value, nonce>`; on a merge it sets `gain to nonce+1`. A small
  overlay `Text("+$gain")` keyed on `nonce` animates `alpha 1→0` and `offsetY 0→-24.dp` over ~600 ms
  (nonce lets the same value re-trigger).

### A4. Higher-tile colors (4096+)
- Grayscale tops out near-white at 2048, so higher tiles can't get brighter. Extend `tileColor()`
  with a restrained **cool tint** that deepens for 4096 → 65536 (dark text), so end-game tiles are
  distinguishable while staying calm. (Open to claudex/aesthetic feedback; easy to tweak constants.)
  - 4096 `#CDD7EA`, 8192 `#AEC0E4`, 16384 `#8FA8DE`, 32768 `#6F90D8`, 65536+ `#5078D0`.
- `tileTextColor()` already flips to dark for bright tiles; these are bright → dark text. Good.

### A5. Subtle slide haptic
- `MOVED` (slide without merge) → light `CLOCK_TICK`. `MERGED` keeps `CLOCK_TICK` (plus the visual
  pop differentiates it). Risk noted: per-move haptics can feel busy on a long session — kept
  subtle; trivially removable. (Flag for review.)

## B. Lifetime stats

### Data & counting (precise, no ambiguous "games played")
Persisted in `SharedPreferences` via `GameStore`:
- `highestTile` — max tile value ever reached (across all games)
- `gamesWon` — times a game reached 2048
- `gamesLost` — times a game reached game-over
- `totalMoves` — successful moves (slides + merges)
- (best score already persisted; shown here too)

Updated in `GameViewModel` from each settled move:
- per successful move: `totalMoves++`, `highestTile = max(highestTile, maxTile(settledState))`
- transition `PLAYING → WON`: `gamesWon++`
- transition `PLAYING → LOST`: `gamesLost++`

Transitions are detected against the pre-move status (always `PLAYING`, since moves are blocked
otherwise) → each win/loss counts exactly once, with no cross-resume double counting (resume never
calls `move`). No per-game "counted" flag needed.

Persistence: a `Stats` data class with manual string serialization (`a|b|c|d`), saved on the same
`Dispatchers.IO` coroutine as the board.

### UI
- A third control button **Stats** (row becomes Undo · New game · Stats).
- Opens a Material3 `ModalBottomSheet` listing the five values in a simple two-column layout
  (monospace, dark theme). Read-only.

## C. Baseline Profile (faster cold start; learning exercise)

A Baseline Profile ships AOT-compilation hints so hot paths (startup, first interactions) are
precompiled, improving cold start and early-frame jank. Marginal here (app is already fast) but a
worthwhile end-to-end exercise.

### Module & wiring (all versions cached on this machine)
- New module **`:baselineprofile`** (`com.android.test` + `androidx.baselineprofile` 1.4.1):
  - `targetProjectPath = ":app"`, `minSdk = 28` (macrobenchmark requirement), `targetSdk/compileSdk 36`,
    `testInstrumentationRunner = androidx.test.runner.AndroidJUnitRunner`.
  - `baselineProfile { useConnectedDevices = true }` (generate on the running emulator).
  - deps: `androidx.benchmark:benchmark-macro-junit4:1.4.1`, `androidx.test.ext:junit:1.3.0`,
    `androidx.test.uiautomator:uiautomator:2.3.0`.
- App module: apply `androidx.baselineprofile`; add `androidx.profileinstaller:profileinstaller:1.4.1`
  (installs the profile at runtime) and `baselineProfile(project(":baselineprofile"))`.
- `settings.gradle.kts`: `include(":baselineprofile")`. Root: declare the `androidx.baselineprofile`
  plugin `apply false` (version 1.4.1).

### Generator test
`BaselineProfileGenerator` using `BaselineProfileRule.collect(packageName = …)`: `startActivityAndWait()`,
then drive ~6 moves with `device.pressDPadDown()/Left()/…` and short waits, exercising the board.

### Generate & consume
- `./gradlew :app:generateBaselineProfile` runs the generator on `emulator-5554`, producing
  `app/src/release/generated/baselineProfiles/baseline-prof.txt`, automatically consumed by the
  release build (and verified present in the release APK's `assets/dexopt/`).

## Files touched
- `app/.../ui/theme/Color.kt` (A4)
- `app/.../ui/GameViewModel.kt` (A2/A3/A5 feedback, B stats)
- `app/.../ui/GameScreen.kt` (A1 dialog, A2 shake, A3 pop, A5 haptic, B stats button + sheet)
- `app/.../data/GameStore.kt` (B persistence)
- `app/.../game/GameState.kt` or a `Stats.kt` (B model; small helper for max tile)
- `app/build.gradle.kts`, `settings.gradle.kts`, root `build.gradle.kts`, new `baselineprofile/` module (C)
- New unit tests for stats counting (engine-level helpers where possible)

## Verification
1. `./gradlew :app:testDebugUnitTest` (existing + new stats-helper tests).
2. `:app:assembleDebug`; install on emulator; verify via screenshots: new-game confirm, shake on a
   no-op move, "+N" pop on merge, higher-tile colors (drive to 4096 is impractical — unit-check the
   color mapping instead), Stats sheet with live values, slide haptic (can't see — logic only).
3. `:app:generateBaselineProfile` on the emulator; confirm `baseline-prof.txt` generated and present
   in the release APK.
4. `:app:assembleRelease`; confirm still signed (cert SHA-256 unchanged) and size still small.

## Risks
- **Baseline profile generation** is the most fragile part (needs the emulator, builds a special
  non-minified release variant, very new AGP 9 toolchain). Mitigate: pinned cached 1.4.1 tooling;
  iterate on errors; it's additive (release still builds without it).
- **Per-move haptics** (A5) may feel busy — kept subtle, easily removed.
- **Higher-tile tint** (A4) departs slightly from pure grayscale — minimal and tweakable.
- `ModalBottomSheet`/three-button row spacing on narrow screens — shorten labels if cramped.

## Claudex review round 1 — disposition (Claude + Gemini)
- **[ACCEPTED] Baseline profile vs AGP 9** (Claude F1): official notes — benchmark **1.4.0+ supports AGP 9.0+**
  (the AGP 9.1+ caveat in 1.5.0-alpha is about macrobench *measurement*/ArtMetric, not profile
  *generation*). Pin **1.4.1** (stable, cached); fall back to cached **1.5.0-alpha06** only if AGP 9.2
  generation misbehaves. Verify by actually running generation.
- **[ACCEPTED] Kotlin in `com.android.test`** (Claude F2): write the generator in Kotlin and rely on AGP 9
  built-in Kotlin; if the module fails to compile Kotlin, fall back to a Java generator (no Kotlin needed
  for a `BaselineProfileRule` test) — decided at build time.
- **[ACCEPTED] Generation-variant signing** (Claude F3): generation builds a release-derived
  `nonMinifiedRelease`; locally `keystore.properties` is present so it signs with the release key (installs
  fine over the existing release app). Fallback: give the generated variant `signingConfig = debug` if an
  install/signing error appears.
- **[ACCEPTED/VERIFIED] gamesWon double-count** (Claude F4): the engine already suppresses re-win after
  `keepPlaying()` (`wonNow = !keptPlaying && …`), covered by the existing `keptPlayingSuppressesWin` test, so
  the PLAYING→WON transition fires once per game. No change needed; add a comment.
- **[ACCEPTED] ModalBottomSheet opt-in + state** (Claude F5 / Gemini F4): add
  `@OptIn(ExperimentalMaterial3Api::class)`, use `rememberModalBottomSheetState` with `onDismissRequest`.
- **[ACCEPTED] New-game confirm gate** (Claude F6): gate on `gameState.score > 0 || canUndo` (catches
  slide-only progress), not score alone.
- **[ACCEPTED] Stats I/O frequency** (Gemini F1): stats are written in the **same single
  `SharedPreferences.apply()`** as the board save that already happens once per settled move — **zero extra
  writes** vs v1.0. (`GameStore.save(state, stats)` does both keys in one editor.)
- **[ACCEPTED] Stats serialization versioning** (Gemini F2): prefix the stats string with a schema version
  (`1|highestTile|gamesWon|gamesLost|totalMoves`). Board string left unchanged so an in-progress v1.0 game
  still resumes after upgrade (parse stays tolerant via `runCatching`).
- **[ACCEPTED] Undo/stats policy** (Gemini F3): lifetime stats are **monotonic** — `undo()` does not touch
  them; `totalMoves` counts every successful move including post-2048 "keep playing" moves.
- **[ACCEPTED] GameStore stats API** (Claude missing): add `loadStats(): Stats` and fold stats into
  `save(state, stats)`.
- **[DECLINED] rememberSaveable for pop nonce** (Gemini F5): the Activity handles config changes
  (`configChanges=…`, portrait-locked) so Compose state isn't dropped on rotation, and the pop is transient —
  plain `remember` is sufficient.
- **[NOTED] Baseline profiles inert on API 26–27** (Claude missing): harmless given minSdk 26; profiles take
  effect on API 28+ (our Pixel and emulator are far newer).

## Out of scope
Settings screen, board-size options, themes, sound, cloud — still deliberately excluded.
