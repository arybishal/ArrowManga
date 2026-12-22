# ArrowManga: Shape Puzzle

A casual grid puzzle game — slide arrows out of the grid. Tap an arrow:
if its exit path to the edge is clear, it slides out. Blocked tap costs
one of 3 hearts. Clear every arrow to win.

## Features (v0.3.0)

- **500 pre-generated, verified solvable levels** (`assets/levels.bin`)
- Tutorial (1–3), Normal, **Boss** (every cycle pos 4) and **God** (pos 7)
  levels with dense silhouette shape boards (animals, objects, geometric)
- **Direction deflector dots** that redirect exiting arrows
- **One tap, one arrow** — exactly the tapped arrow exits
- Timed God (>100) and Boss (>200) levels, hearts + star ratings,
  coins, streak, score
- Animated slide-out exit past the board edge
- Loud "daaang" alert sound on a wrong/blocked tap
- Thin clean line arrows with small heads (v0.2.1, per player feedback)
- Pinch zoom + pan, hint, restart, pause
- Anime/manga UI: white page, ink panel borders, halftone + speed
  lines, red/blue accents, Fredoka gaming font, ink-navy dark mode
- Sound effects + background music toggles, progress saved on device
- Full-screen immersive mode (system bars hidden, swipe to reveal)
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
- `play`: Play Store build — no self-update/install permission.
  AdMob ads ARE included: listing must say "Contains ads" and Data
  Safety must declare advertising ID / data shared with Google.

## Coins, hints and ads

- 5 free hints for every player (granted once, incl. upgrades), then
  1 hint = 100 coins. Each board coin an arrow touches collects
  +1 coin and completing a level pays a flat +10 coins — banked
  only on first completion (replays bank 0, anti-farming).
- Rewarded ad = +100 coins, granted only on the reward callback.
- **AdMob (real IDs since v0.3.1):** Google Mobile Ads SDK integrated.
  App ID `ca-app-pub-7157236073951823~9173729424` (manifest meta-data +
  `AdConfig`), real **interstitial** unit
  `ca-app-pub-7157236073951823/4430181978` shown at the level-complete
  break at most every 4 wins, min 90s apart, never on app open or
  mid-gameplay, BGM pauses during the ad, no-fill is graceful.
- **Rewarded (real unit):** `ca-app-pub-7157236073951823/3698041468`
  — Watch Ad grants +100 coins ONLY on the reward callback; closing
  early / no-fill / offline grants nothing. BGM pauses during ads.
- **app-ads.txt:** host `app-ads.txt` (project root) at the root of the
  developer website listed on the Play listing / AdMob app, so Google
  can verify the publisher: `google.com, pub-7157236073951823, DIRECT,
  f08c47fec0942fa0`.
- New ad units can take up to ~1 hour to start serving.
- Music: Dosi & Aisake - Cruising [NCS Release]
- Winner jingle: "jingles_STEEL07" from Kenney's 85 Short Music
  Jingles (CC0 1.0), https://opengameart.org/content/85-short-music-jingles
  (also https://kenney.nl/assets/music-jingles), loudness-normalized.
- Game-over sad tone: synthesized in-house (no third-party clip).
- Winning streak: +1 per first-completion win, reset on Game Over;
  shown on the home screen (best streak kept).
- Wrong + coin-collect sounds: freesound_community via Freesound
