# ArrowManga — LOCKED Design (v0.3.0 manga, 2026-12-20)
User direction: complete anime/manga UI, white bg, NO yellowish/cream/
sage bg ever, readable gaming font. Overrides v0.2.0 sage design.
Mechanics/levels ported from gtxPrime/arrow-escape (MIT, credit in
README + app Credits). Own artwork only, no copyrighted characters.

## Palette
Light: pure white page #FFFFFF (gradient to #EFF4FF), surface white,
ink text #101828, secondary #344054, electric blue primary #1E6BFF,
navy arrows #0A1F5C, bold red accent #E50914, Boss orange, God purple.
Dark: ink navy bg #0B1026/#05070F, surface #151D3D, text white,
secondary #C7D2FE, arrows #DCEBFF, primary #4D8DFF. Never sage/cream.

## Font
Fredoka gaming font everywhere (OFL, bundled medium/semibold/bold):
Medium body, SemiBold/Bold headings+buttons, larger sizes, high
contrast. Never thin/light weights.

## Manga elements
Thick black ink panel borders (2.5-3dp), small corner radius (8-12dp),
hard offset shadows on Play button + icon chips, halftone dot +
speed-line background on every screen, red speech-bubble tagline on
splash, chunky red PLAY NOW button, level nodes as ink-bordered manga
panels (selected red, Boss orange, God purple), coin pill with ink
border, white board with 3dp ink border, dialogs white manga panels.

## Arrow shape — THIN LINE (locked 2026-12-20)
Stroke 0.20 x cell (was 0.34 "dherai moto"), small triangular head
(tip +0.34, base -0.04, half-width 0.21 cell), rounded joins/caps,
navy/black + blue on white board, generous space between lines.
Hint gold halo 2.1x. Blocked red. Tap hit area full-cell unchanged.

## Exit animation + wrong-move sound (locked 2026-12-20)
Clear tap: whole bent arrow slides along exit route (deflector turns)
past board/screen edge until tail fully off, then removed. Duration
75ms/cell, 520-1500ms, accelerating, swoosh at tap, board unclipped.
Win only after last arrow finishes. Blocked tap: loud synthesized
"daaang" buzzer (assets/audio/daaang.wav, own tone) + shake/red +
heart loss + vibration, respects sound toggle.

## Screens / mechanics
Splash -> Menu (coins/streak, timeline panels, PLAY) -> Level select
500 manga panels -> Game (HUD hearts/timer/moves, board, hint/restart)
-> Win/GameOver/Deadlock/Pause dialogs -> Settings (ink navy dark,
sound/music/vibration, progress, update, credits).
500 levels, tutorial/Boss/God, deflector dots, color pairs, timers,
hearts/stars/coins/streak, pinch zoom/pan, in-app GitHub update.

## App icon (locked 2026-12-20, user chose Option 5)
Glossy 3D red arrow character on blue sky with gold stars/coins and white puzzle pieces. Source: `design/icon.png` (512×512). Launcher: adaptive icon (sky-blue background #1EA0F5 + foreground inset for safe zone), legacy + round mipmaps all densities. Same artwork used as in-app logo (splash/menu).
