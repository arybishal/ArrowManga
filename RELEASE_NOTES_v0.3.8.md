## ArrowManga v0.3.8 — slide ends at the frame edge, count updates instantly

- **🐍 No more invisible slide:** an exiting arrow now finishes its
  slide as soon as its tail passes the board frame edge. Before, it
  kept travelling to the grid edge after vanishing from the frame
  (about half a second on Level 22), so removal, the arrows-left
  count and level-complete lagged behind what you saw.
- **🔢 Arrows-left updates the moment you tap** a clear arrow, in
  step with Moves (it used to wait until the slide fully ended).
- Short exits keep the same salalala flow speed instead of slowing
  down. Same 500 levels, sounds, coin economy, streak, cards, ads
  and fullscreen. Update installs over v0.3.7, no uninstall,
  progress kept.
