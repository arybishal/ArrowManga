## ArrowManga v0.3.2 — zoom & tap bug fixes

- Pinch zoom is now clipped strictly inside the board frame: arrows
  and coins can no longer spill over the HUD (level/coins/hearts/
  pause) or the Hint/Restart buttons.
- Zoom limited to 1x–3x around your fingers; panning is clamped to
  the board edges, and a "Reset zoom" button appears while zoomed.
- Fixed taps being eaten by the pan gesture: at normal zoom a drag
  no longer moves the board, and a single tap reliably selects the
  arrow under your finger (also while zoomed/panned).
- Board no longer jumps or shifts when you tap or an arrow slides out.
- Edge coins now sit fully inside the board frame.
- "HINT 100 coin" and "Level 14 • Boss" stay on one line.
- Same 500 levels, ads, coin economy, sounds and progress.
- Update installs over v0.3.1, no uninstall, progress kept.
- Settings now has Music volume and Sound effects volume sliders
  (0–100%, saved across restarts, applied live; 0 = mute).
