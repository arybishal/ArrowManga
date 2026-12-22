## ArrowManga v0.3.4 — one tap one arrow + board fixes

- **One tap, one arrow:** tapping an arrow now exits exactly that
  arrow. Previously color-paired arrows exited together, and a clear
  arrow could be marked invalid (shake + heart loss) because its
  unseen partner was blocked. All 500 levels verified solvable
  one-arrow-at-a-time.
- **Tap accuracy:** hit-testing now measures distance to the arrow's
  drawn line, so the arrow you touch is the one selected on dense
  God boards. Tapping an arrow that is already sliding out no longer
  penalizes a neighbor behind it.
- **Bigger board:** the frame now fits the level's shape instead of
  the whole grid — God/Boss boards fill the frame width with no big
  empty bands, arrows are larger and easier to tap.
- **Zoom snap:** pinching back out settles exactly at normal size
  with a smooth snap; the "Reset zoom" button no longer stays stuck
  on screen.
- **HUD fix:** the level subtitle ("Legend • 67 arrows left") no
  longer runs under the coin balance and gets cut off.
- Same 500 levels, coin economy (+1/+10/ad +100), winning streak,
  sounds, smooth slide, ads, fullscreen and volume sliders. Update
  installs over v0.3.3, no uninstall, progress kept.
