# ArrowManga: Shape Puzzle

Clear the board, panel by panel. Manga-ink style: black/white panels, halftone dots, red hearts.

A clear-the-board arrow puzzle game for Android. Every level's bent arrows
together form a shape — a fruit, an animal, an object. Tap an arrow whose
path to the edge of the board is clear and it slides out. Tap a blocked
arrow and you lose one of your 3 hearts. Clear every arrow to win.

Levels start easy and get harder and more complex every level: bigger
boards, more and longer arrows, tighter blocking chains. Every shipped
level is generated and then auto-verified by a solver, so every level is
guaranteed solvable.

## Features

- 50 levels across fruit, animal and shape boards (heart, apple, leaf,
  mushroom, fish, cat, butterfly, crab, owl, pineapple, rocket, …)
- Tap-to-slide arrows with slide-out animation; blocked tap shakes, flashes
  red and costs 1 heart (3 hearts per level)
- Remaining-arrow count, difficulty label, hint (highlights a movable arrow),
  restart, pause
- Pinch zoom + pan for large hard boards
- Level select with locked/unlocked levels and 1–3 stars per level
- Progress, stars and settings saved on the device — fully offline, no login
- Sound and vibration toggles
- In-app update check from GitHub Releases: new version shown with its
  feature list, downloaded and installed in-app (Android asks you to
  confirm). Same package name + same signing key every release, so updates
  install over the old app with no uninstall and no data loss.

## How to play

1. Look at an arrow's head — that is the direction it will slide.
2. If the straight path from the head to the board edge is clear, tap it.
3. If another arrow blocks the path, clear the blocker first — a blocked
   tap costs a heart.
4. Stuck? Tap the hint bulb. Zoom in on big boards with pinch or the grid button.

## Tech

- Kotlin + Jetpack Compose, board drawn on Canvas
- minSdk 26 (Android 8+), portrait, offline-first
- Levels ship as `app/src/main/assets/levels.json`, produced by
  `tools/generator.py` (shape masks → arrow packing → solver verification)
- Package: `com.arybishal.arrowmanga` · Repo: `arybishal/ArrowManga`

## Build

```bash
./gradlew testGithubReleaseUnitTest assembleGithubRelease bundlePlayRelease
# GitHub APK: app/build/outputs/apk/github/release/app-github-release.apk
# Play AAB:   app/build/outputs/bundle/playRelease/app-play-release.aab
```

Requires JDK 17 and Android SDK 35. Put `sdk.dir=...` in `local.properties`
(not committed).

## Flavors

- `github`: GitHub-Releases in-app update check (INTERNET + install permission).
- `play`: Play Store build — fully offline, no internet/install permission,
  no data collected/shared (clean Data Safety), AAB via `bundlePlayRelease`.

## Release / update process

1. Bump `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Build the signed release APK (signing keystore lives in `keystore/`,
   git-ignored — never commit it; a private backup is kept separately).
   Without the keystore the build falls back to debug signing, which will
   NOT update over a release-signed install.
3. Create a GitHub Release tagged `vX.Y.Z` with the feature list as bullet
   points in the notes and `ArrowManga.apk` attached.
4. Installed apps check GitHub Releases on launch, show the feature list,
   and offer in-app download/install.

Never change the package name or signing key — that is what makes
uninstall-free updates work.
