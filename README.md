# ArrowManga: Shape Puzzle

A casual grid puzzle game — slide arrows out of the grid. Tap an arrow:
if its exit path to the edge is clear, it slides out. Blocked tap costs
one of 3 hearts. Clear every arrow to win.

## Features (v0.3.0)

- **500 pre-generated, verified solvable levels** (`assets/levels.bin`)
- Tutorial (1–3), Normal, **Boss** (every cycle pos 4) and **God** (pos 7)
  levels with dense silhouette shape boards (animals, objects, geometric)
- **Direction deflector dots** that redirect exiting arrows
- **Color-paired arrows** that must clear together
- Timed God (>100) and Boss (>200) levels, hearts + star ratings,
  coins, streak, score
- Animated slide-out exit past the board edge
- Loud "daaang" alert sound on a wrong/blocked tap
- Thin clean line arrows with small heads (v0.2.1, per player feedback)
- Pinch zoom + pan, hint, restart, pause
- Anime/manga UI: white page, ink panel borders, halftone + speed
  lines, red/blue accents, Fredoka gaming font, ink-navy dark mode
- Sound effects + background music toggles, progress saved on device
- In-app update check from GitHub Releases (github flavor): updates
  install over the old app, no uninstall, no data loss

## Credits / License

ArrowManga is a Kotlin/Jetpack Compose port of
[gtxPrime/arrow-escape](https://github.com/gtxPrime/arrow-escape)
(Flutter/Flame), including its assets (levels, logo, audio) and game
logic, used under the MIT License. Full credit to the original author —
please visit and star the original repository.

Fredoka font © The Fredoka Project Authors, SIL Open Font License 1.1.

## Tech

- Kotlin + Jetpack Compose, board drawn on Canvas
- minSdk 26, targetSdk 35, portrait
- Package: `com.arybishal.arrowmanga` · Repo: `arybishal/ArrowManga`

## Build

```bash
./gradlew testGithubReleaseUnitTest assembleGithubRelease bundlePlayRelease
```

Requires JDK 17 and Android SDK 35 (`sdk.dir` in `local.properties`).
Signing keystore lives in `keystore/` (git-ignored, never commit it).
Never change package name or signing key — that keeps updates
uninstall-free.

## Flavors

- `github`: GitHub-Releases in-app update check.
- `play`: Play Store build — fully offline, no self-update, no ads,
  no data collected.

## Coins, hints and ads

- 5 free hints for every player (granted once, incl. upgrades), then
  1 hint = 100 coins. Clearing levels earns coins (100-250+ per level).
- Rewarded ad = +50 coins, granted only on the reward callback.
- **AdMob placeholder:** `AdConfig` in `Ads.kt` currently holds
  Google's official TEST app/unit IDs and the build ships a labelled
  test-ad stub (AdMob SDK not in the offline toolchain). Replace both
  IDs with real AdMob IDs and wire the Play Services Ads SDK before
  Play/production — test IDs earn nothing. Adding real ads changes
  Play Data Safety ("Contains ads", ad identifiers) for the play flavor.
- Music: Dosi & Aisake - Cruising [NCS Release]
- Wrong sound: freesound_community via Freesound
