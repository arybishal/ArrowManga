# ArrowPuzzle — Android Game Plan

Date: 2026-12-20
Status: Plan only — build starts after user approval

## 1. Game concept (from user's reference screenshots)

Same style as the screenshots, but with our own name, levels, shapes and design
(no copied levels/assets from another game):

- Board is filled with long bent arrows (polylines on a grid), each ending in an arrow head.
- Player taps an arrow. If the straight path from its head to the edge of the board
  is clear, the whole arrow slides out and disappears.
- If another arrow blocks the path, the arrow shakes, turns red briefly, and the
  player loses 1 heart. 3 hearts per level; 0 hearts = level failed / retry.
- Clear every arrow to finish the level.
- Top bar: back, Level number, settings. Below it: remaining arrow count,
  3 hearts, difficulty label (Easy / Normal / Hard / Expert).
- Bottom: Hint button (highlights one arrow that can move now) and a zoom/grid button.
- Each level's arrows together form a shape: fruit, animal, object or symbol
  (apple, mushroom, crab, leaf, cat, fish, heart, star, etc.).
- Levels start easy and get harder and more complex every level: bigger grid,
  more arrows, longer arrows, more blocking/dependency chains.

## 2. The hard part — level generation (must be solved first)

Hand-making hundreds of these levels is not practical, and random arrows are
usually unsolvable. So the core of the project is a generator + solver:

1. **Shape mask**: each level starts from a grid mask (the fruit/animal/shape outline).
2. **Arrow packing**: the mask cells are partitioned into non-overlapping paths;
   each path becomes one arrow, with the head at one end pointing up/down/left/right.
3. **Solvability by construction**: arrows are placed in reverse removal order.
   An arrow is only placed if its exit path is clear against the arrows placed
   before it (which will be removed after it). This guarantees at least one
   valid removal order exists.
4. **Solver check**: every generated level is auto-solved before it ships.
   A level that cannot be fully cleared is rejected, never shown to the player.
5. **Difficulty score**: measured from arrow count, grid size, average arrow length,
   how many arrows are movable at each step (fewer choices = harder), and the
   longest dependency chain. Levels are sorted/generated to match the target curve.

This generator is the make-or-break piece. Phase 1 proves it on small boards
before any polish is built on top.

## 3. Level progression

| Levels | Difficulty | Grid | Arrows | Shapes |
|---|---|---|---|---|
| 1–5 | Tutorial | 6×6 – 8×8 | 5–10 | Square, heart, star (guided hints) |
| 6–15 | Easy | 8×10 | 10–20 | Apple, leaf, pear, balloon |
| 16–30 | Normal | 10×12 – 12×14 | 20–40 | Mushroom, fish, cat, butterfly |
| 31–50 | Hard | 14×16 | 40–70 | Crab, owl, pineapple, rocket |
| 51–80 | Expert | 16×20 | 70–110 | Elephant, dragon, detailed animals |
| 81+ | Master | 18×24+ | 110–170 | Complex shapes, pinch-zoom needed |

Difficulty also rises inside each band: longer arrows, tighter packing,
fewer free moves at the start.

## 4. Screens and features

### MVP (first playable APK)
- Home screen: Play / Continue, level select, settings
- Level select map: locked/unlocked/completed, stars per level
- Game screen: board (Canvas), tap to move, slide-out animation, blocked shake + red flash,
  hearts, remaining count, difficulty label, hint, restart, pause
- Pinch zoom + pan for large boards; tap accuracy help (nearest arrow within radius)
- Win screen: stars (based on hearts left), Next level; Lose screen: retry
- Progress saved on device (unlocked level, stars, settings) — fully offline, no login
- Sound effects + vibration toggle, dark/light board themes
- 50 levels across Easy → Hard with fruit/animal/shape boards

### Later (after MVP verdict)
- Coins, hint packs, undo, daily challenge, streaks
- More shape packs (100+ levels), seasonal shapes
- Ads (rewarded hint / extra heart) and/or in-app purchases — only if user wants monetization
- Google Play release (AAB, store listing, privacy policy)
- Leaderboard/cloud save only if needed (needs backend + accounts)

## 5. Technology

- **Kotlin + Jetpack Compose**, board drawn on Canvas — native, small APK, smooth
  2D animation; no Unity/game engine needed for this style.
- Min Android 8 (API 26), portrait, offline-first.
- Local storage: DataStore (progress/settings); levels generated at build time
  and shipped as compact JSON, verified by the solver in tests.
- Signing key created before the first APK the user installs, kept private and
  backed up, so every update installs over the old version without data loss
  (same approach as DigitalRoom). GitHub Releases update check can be added
  if the user wants it; Play Store uses its own updates.

## 6. Build phases

1. **Phase 0 — Design mockup**: home, level select, game screen (easy + hard board),
   win/lose. User approves look/font/colors before code. No yellowish/cream colors.
2. **Phase 1 — Core prototype**: board rendering, tap/slide/block logic, hearts,
   hint, zoom; generator + solver proven on small boards; ~10 test levels; debug APK.
3. **Phase 2 — Levels**: shape masks (fruit/animal/object), generator tuned,
   50 verified levels with difficulty curve; level select + progress saving.
4. **Phase 3 — Polish**: animations, sound/vibration, themes, win/lose flow,
   settings, app icon, first signed release APK + test checklist.
5. **Phase 4 — Release path** (user's choice): GitHub release with in-app update,
   and/or Google Play (developer account, AAB, listing, privacy policy, ads if wanted).

Each phase ends with something the user can see/install and approve before the next.

## 7. Testing / acceptance

- Solver test: every shipped level auto-clears 100%.
- Generator test: difficulty score rises with level number.
- Play test checklist: tap accuracy on small arrows, zoom/pan on Expert board,
  hearts/hint/restart, progress survives app restart and update install.
- Performance: smooth slide animation on a mid-range phone, no lag on 150+ arrows.

## 8. Risks and honest limits

- Generator quality decides the game: shapes must still look like the fruit/animal
  after packing, and hard levels must be hard-but-fair. This needs iteration with
  screenshots from the user, like previous projects.
- Very dense boards are hard to tap; zoom + tap-radius help, but Master levels
  should be tested on a real phone before release.
- Do not copy another game's name, levels or art — same mechanics, our own identity,
  to stay safe on Google Play.
- Ads/IAP/Play release need the user's own accounts and policy setup; not in MVP.

## 9. Decisions needed from user

1. Game name (working name: ArrowPuzzle — keep or change?)
2. Release target first: APK for own testing / GitHub, or straight to Google Play?
3. Monetization later: free with ads, paid, or no ads at all?
4. Project folder location on PC (like DigitalRoom's D-drive folder), if wanted.
