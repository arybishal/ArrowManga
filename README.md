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
- **Difficulty ramp from Level 32 (v0.4.0):** Hard (32-60) -> Expert
  (61-120) -> Master (121-250) -> Legend (251-500). Extra blue
  deflector coins (plain coins converted, still +1), padlocked
  arrows that unlock when their key coin is collected, hearts
  3 -> 2 (God 1 from 61), a timer on every level from 32 tightening
  per band, hint cost 100 -> 150 -> 200 and no hint on God levels.
  Every modified level is solver-verified solvable (DifficultyTest);
  levels 1-31 unchanged.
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
  1 hint = 100 coins (150 from Level 121, 200 from 251; no hint
  on God levels from 32). Each coin-badge arrow that exits collects
  +1 coin — those collected coins are the ONLY level earnings
  (completing a level pays no bonus, v0.3.10), banked only on
  first completion (replays bank 0, anti-farming).
- **Arrow coins (v0.4.2):** no scattered board coins (they were
  left behind at level end). Coins ride ON arrows as a gold badge
  and collect +1 when that arrow exits, so every coin is
  collected in any valid order and zero remain at the win.
  Total per level: normal ~10, Boss 12, God 15 max, key coins
  included. Blue arrow discs turn the arrow but are not coins.
- **Early mechanics (v0.4.2):** blue deflectors on every level
  from Level 5 (3 at 5-9, 4 at 10-19, 6 at 20-31, ramp counts
  32+), locked arrows + key coins on every level from Level 10
  (1 at 10-14, 2 at 15-24, 3 at 25-31, ramp counts 32+).
  Levels 1-4 are plain tutorial. Solver-verified solvable.
- **Daily Challenge (v0.4.1):** one deterministic level per day
  on Home (Hard/Expert/Master rotating). First-try win = 100
  coins, later-try win = 50, once per day; board coins also bank.
- Rewarded ad = +100 coins, granted only on the reward callback.
- **AdMob (real IDs since v0.3.1):** Google Mobile Ads SDK integrated.
  App ID `ca-app-pub-7157236073951823~5320617466` (manifest meta-data +
  `AdConfig`), real **interstitial** unit
  `ca-app-pub-7157236073951823/9395593847` shown at the level-complete
  break at most every 4 wins, min 90s apart, never on app open or
  mid-gameplay, BGM pauses during the ad, no-fill is graceful.
- **Rewarded (real unit):** `ca-app-pub-7157236073951823/5322711715`
  — Watch Ad grants +100 coins ONLY on the reward callback; closing
  early / no-fill / offline grants nothing. BGM pauses during ads.
- **app-ads.txt:** host `app-ads.txt` (project root) at the root of the
  developer website listed on the Play listing / AdMob app, so Google
  can verify the publisher: `google.com, pub-7157236073951823, DIRECT,
  f08c47fec0942fa0`.
- New ad units can take up to ~1 hour to start serving.
- Music: Dosi & Aisake - Cruising [NCS Release]
- Sound effects (v0.3.7): owner-supplied clips for valid/invalid
  arrow touch, coin touch, level complete, game over, button click,
  hint, pause/resume and level start.
- Winning streak: +1 per first-completion win, reset on Game Over;
  shown on the home screen (best streak kept).
