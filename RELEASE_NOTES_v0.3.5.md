## ArrowManga v0.3.5 — board fit + tap fix

- **Board always fits the frame:** cell size now uses the smaller
  of the width/height fits and the board is centered, so the whole
  level — every arrow and coin — is inside the frame at normal
  zoom on every level. Verified for all 500 levels.
- **Nothing spills outside the frame:** zoom/pan is clipped at the
  frame edge inside the canvas, so arrows can never draw over the
  HUD, buttons or screen edge at any zoom. Sliding arrows clip
  cleanly at the frame border.
- **Taps register reliably:** the tap hit area around each arrow
  is larger, so taps between the thin lines on dense boards pick
  the nearest arrow instead of doing nothing.
- Zoom still snaps back to exactly normal size, the "Reset zoom"
  button only shows while zoomed, and zoom resets on every level
  start and restart.
- Same 500 levels, one-tap-one-arrow, coin economy (+1/+10/ad
  +100), winning streak, sounds, smooth slide, ads, fullscreen
  and volume sliders. Update installs over v0.3.4, no uninstall,
  progress kept.
