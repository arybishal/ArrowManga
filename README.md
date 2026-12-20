# ArrowManga: Shape Puzzle

A casual grid puzzle game — slide arrows out of the grid. Tap an arrow:
if its exit path to the edge is clear, it slides out. Blocked tap costs
one of 3 hearts. Clear every arrow to win.

## Features (v0.2.0)

- **500 pre-generated, verified solvable levels** (`assets/levels.bin`)
- Tutorial (1–3), Normal, **Boss** (every cycle pos 4) and **God** (pos 7)
  levels with dense silhouette shape boards (animals, objects, geometric)
- **Direction deflector dots** that redirect exiting arrows
- **Color-paired arrows** that must clear together
- Timed God (>100) and Boss (>200) levels, hearts + star ratings,
  coins, streak, score
- Pinch zoom + pan, hint, restart, pause
- Sage-green earthy palette with dark/light themes, Nunito font
- Sound effects + background music toggles, progress saved on device
- In-app update check from GitHub Releases (github flavor): updates
  install over the old app, no uninstall, no data loss

## Credits / License

ArrowManga v0.2.0 is a Kotlin/Jetpack Compose port of
[gtxPrime/arrow-escape](https://github.com/gtxPrime/arrow-escape)
(Flutter/Flame), including its assets (levels, logo, audio) and game
logic, used under the MIT License. Full credit to the original author —
please visit and star the original repository.

Nunito font © The Nunito Project Authors, SIL Open Font License 1.1.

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
