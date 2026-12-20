# ArrowManga — LOCKED Design (v0.2.0 port, 2026-12-20)
Port of gtxPrime/arrow-escape (MIT, credit in README + app Credits).
User rejected earlier prototypes; this design overrides them.

## Palette (sage-green earthy)
Light: bg #F2EFEA, surface #FFFFFF, surfaceLight #A8B5A2,
primary #5E6B56, primaryLight #829079, primaryDark/text #3C4636,
textSecondary #5E6B56, textMuted #829079, arrows #3C4636.
Dark: bg #1E231C, surface #2A3027, surfaceLight #3D473A,
primary #829079, text #ECF0EB, arrows #ECF0EB.
Color-pair groups: 12 maximally-distant colors (see MainActivity).
Coin gold #F1C40F. Hearts sage in light theme (original design).

## Font
Nunito everywhere (Regular/Bold/ExtraBold/Black weights), rounded bold.

## Screens
Splash (logo) → Main menu (coins, streak, title, 500-level timeline,
big Play, level-select/settings icons, maze background) → Level select
grid (locks/stars/Boss-God badges) → Game (HUD hearts/timer, board,
hint/restart/pause, pinch zoom) → Win / Game over / Deadlock / Pause
dialogs → Settings (theme/sound/music/vibration, credits, update).

## Mechanics
500 levels in assets/levels.bin; tutorial 1-3, Boss cycle pos4, God pos7;
deflector dots, color-paired arrows, timed God>100/Boss>200, 3 lives,
stars by lives lost, score 100+50/life+200 Boss/500 God, coins/streak.
Assets: levels.bin, images/logo.png, audio underwater/swoosh/click.
